package com.project250.Minimalist_launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Color
import android.os.Bundle
import android.os.UserHandle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.project250.Minimalist_launcher.R
import com.project250.Minimalist_launcher.data.AppModel
import com.project250.Minimalist_launcher.data.AppRepository
import com.project250.Minimalist_launcher.data.Prefs
import com.project250.Minimalist_launcher.databinding.ActivityMainBinding
import com.project250.Minimalist_launcher.service.LockScreenAccessibilityService
import com.project250.Minimalist_launcher.util.OnSwipeTouchListener
import com.project250.Minimalist_launcher.util.SystemHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: Prefs
    private lateinit var repo: AppRepository
    private lateinit var adapter: AppDrawerAdapter
    private lateinit var launcherApps: LauncherApps

    private var allApps: List<AppModel> = emptyList()
    private var isDrawerOpen = false
    private var pendingSlotIndex: Int? = null

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = loadApps()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = loadApps()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = loadApps()
        override fun onPackagesAvailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) = loadApps()

        override fun onPackagesUnavailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) = loadApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = Prefs(this)
        repo = AppRepository(this, prefs)
        launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        launcherApps.registerCallback(packageCallback)

        setupDrawer()
        setupHomeGestures()
        setupBackHandler()
        setupClockClicks()

        if (prefs.isFirstOpen) {
            binding.tvHomeHint.isVisible = true
            prefs.isFirstOpen = false
        }

        loadApps()
    }

    override fun onResume() {
        super.onResume()
        applyThemeAndLayout()
        populateHomeApps()
        loadApps()
        if (isDrawerOpen && pendingSlotIndex == null) {
            closeAppDrawer(animate = false)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            launcherApps.unregisterCallback(packageCallback)
        } catch (_: Exception) {
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && isDrawerOpen) {
            closeAppDrawer(animate = true)
        }
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isDrawerOpen) {
                    closeAppDrawer(animate = true)
                }
            }
        })
    }

    private fun setupClockClicks() {
        binding.tvClock.setOnClickListener { repo.openClockApp() }
        binding.tvDate.setOnClickListener { repo.openCalendarApp() }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupHomeGestures() {
        val swipeListener = object : OnSwipeTouchListener(this) {
            override fun onSwipeUp() {
                openAppDrawer(slotToPick = null)
            }

            override fun onSwipeDown() {
                SystemHelper.expandNotificationDrawer(this@MainActivity)
            }

            override fun onSwipeLeft() {
                val pkg = prefs.swipeLeftPackage
                if (pkg.isNotBlank()) {
                    repo.launchByPackage(pkg)
                } else {
                    repo.openDefaultCamera()
                }
            }

            override fun onSwipeRight() {
                val pkg = prefs.swipeRightPackage
                if (pkg.isNotBlank()) {
                    repo.launchByPackage(pkg)
                } else {
                    repo.openDefaultDialer()
                }
            }

            override fun onDoubleTap() {
                if (!prefs.doubleTapToLock) return
                if (!LockScreenAccessibilityService.lockScreen()) {
                    MaterialAlertDialogBuilder(this@MainActivity)
                        .setTitle("Enable Double-Tap to Lock")
                        .setMessage(
                            "To lock your screen with a double-tap, enable \"Minimalist Launcher Double-Tap Lock\" in Android Accessibility Settings."
                        )
                        .setPositiveButton("Open Settings") { _, _ ->
                            SystemHelper.openAccessibilitySettings(this@MainActivity)
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }

            override fun onLongClick() {
                openSettings()
            }
        }

        binding.layoutHome.setOnTouchListener(swipeListener)
        binding.homeAppsContainer.setOnTouchListener(swipeListener)
    }

    private fun setupDrawer() {
        adapter = AppDrawerAdapter(
            onAppClick = { app ->
                val slot = pendingSlotIndex
                if (slot != null) {
                    prefs.setHomeApp(slot, app.packageName, app.activityClassName, app.appLabel)
                    pendingSlotIndex = null
                    closeAppDrawer(animate = true)
                    populateHomeApps()
                } else {
                    SystemHelper.hideKeyboard(binding.etSearch)
                    repo.launchApp(app)
                }
            },
            onAppLongClick = { app ->
                if (pendingSlotIndex == null) {
                    showAppOptionsDialog(app)
                }
            }
        )

        binding.rvApps.layoutManager = LinearLayoutManager(this)
        binding.rvApps.adapter = adapter

        // Swipe down at the top of the drawer closes it
        binding.rvApps.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 10) {
                    SystemHelper.hideKeyboard(binding.etSearch)
                }
            }
        })

        binding.btnSettings.setOnClickListener {
            openSettings()
        }

        binding.btnClearSearch.setOnClickListener {
            binding.etSearch.text?.clear()
        }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim() ?: ""
                binding.btnClearSearch.isVisible = query.isNotEmpty()
                filterApps(query)
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadApps() {
        lifecycleScope.launch {
            val apps = withContext(Dispatchers.IO) {
                repo.getInstalledApps(includeHidden = false)
            }
            allApps = apps
            val query = binding.etSearch.text?.toString()?.trim() ?: ""
            filterApps(query)
        }
    }

    private fun filterApps(query: String) {
        val filtered = if (query.isEmpty()) {
            allApps
        } else {
            val lower = query.lowercase()
            allApps.filter { it.appLabel.lowercase().contains(lower) }
        }
        adapter.submitList(filtered)
        binding.tvEmptyApps.isVisible = filtered.isEmpty()

        if (pendingSlotIndex == null &&
            prefs.autoOpenSingleApp &&
            query.isNotEmpty() &&
            filtered.size == 1
        ) {
            SystemHelper.hideKeyboard(binding.etSearch)
            repo.launchApp(filtered.first())
            binding.etSearch.text?.clear()
        }
    }

    private fun openAppDrawer(slotToPick: Int?) {
        pendingSlotIndex = slotToPick
        isDrawerOpen = true
        binding.tvHomeHint.isVisible = false
        binding.etSearch.text?.clear()
        binding.etSearch.hint = if (slotToPick != null) {
            "Select app for slot ${slotToPick + 1}…"
        } else {
            getString(R.string.search_apps_hint)
        }

        binding.layoutAppDrawer.alpha = 0f
        binding.layoutAppDrawer.isVisible = true
        binding.layoutAppDrawer.animate().alpha(1f).setDuration(150).start()
        binding.layoutHome.animate().alpha(0f).setDuration(150).withEndAction {
            binding.layoutHome.isVisible = false
        }.start()

        binding.rvApps.scrollToPosition(0)
        if (prefs.autoShowKeyboard || slotToPick != null) {
            SystemHelper.showKeyboard(binding.etSearch)
        }
    }

    private fun closeAppDrawer(animate: Boolean) {
        isDrawerOpen = false
        pendingSlotIndex = null
        SystemHelper.hideKeyboard(binding.etSearch)
        binding.etSearch.text?.clear()

        if (!animate) {
            binding.layoutAppDrawer.isVisible = false
            binding.layoutHome.isVisible = true
            binding.layoutHome.alpha = 1f
            return
        }

        binding.layoutHome.alpha = 0f
        binding.layoutHome.isVisible = true
        binding.layoutHome.animate().alpha(1f).setDuration(150).start()
        binding.layoutAppDrawer.animate().alpha(0f).setDuration(150).withEndAction {
            binding.layoutAppDrawer.isVisible = false
        }.start()
    }

    private fun populateHomeApps() {
        val container = binding.homeAppsContainer
        container.removeAllViews()

        val count = prefs.homeAppsNum
        val textColor = getPrimaryTextColor()
        val textSizeSp = getHomeAppTextSizeSp()
        val gravity = getAlignmentGravity()

        for (i in 0 until count) {
            val pkg = prefs.getHomeAppPackage(i)
            val act = prefs.getHomeAppActivity(i)
            val storedName = prefs.getHomeAppName(i)
            val displayName = if (pkg.isNotBlank()) {
                prefs.getCustomAppName(pkg) ?: storedName.ifBlank { pkg }
            } else {
                getString(R.string.tap_to_select_app)
            }

            val tv = TextView(this).apply {
                text = displayName
                setTextColor(textColor)
                if (pkg.isBlank()) alpha = 0.45f
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
                this.gravity = gravity or Gravity.CENTER_VERTICAL
                setPadding(8, 20, 8, 20)
                setBackgroundResource(resolveSelectableItemBackground())
                maxLines = 1

                setOnClickListener {
                    if (pkg.isNotBlank()) {
                        repo.launchApp(pkg, act)
                    } else {
                        openAppDrawer(slotToPick = i)
                    }
                }
                setOnLongClickListener {
                    openAppDrawer(slotToPick = i)
                    true
                }
            }

            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            container.addView(tv, params)
        }
    }

    private fun applyThemeAndLayout() {
        val theme = prefs.appTheme
        val bgColor = when (theme) {
            Prefs.THEME_DARK -> Color.BLACK
            Prefs.THEME_LIGHT -> Color.WHITE
            else -> Color.TRANSPARENT
        }
        val drawerBgColor = when (theme) {
            Prefs.THEME_LIGHT, Prefs.THEME_WALLPAPER_DARK_TEXT -> 0xF2FFFFFF.toInt()
            else -> 0xE6000000.toInt()
        }
        val isLightText = theme == Prefs.THEME_DARK || theme == Prefs.THEME_WALLPAPER_LIGHT_TEXT
        val primaryTextColor = if (isLightText) Color.WHITE else Color.BLACK
        val secondaryTextColor = if (isLightText) 0x99FFFFFF.toInt() else 0x99000000.toInt()

        binding.rootContainer.setBackgroundColor(bgColor)
        binding.layoutAppDrawer.setBackgroundColor(drawerBgColor)

        SystemHelper.setStatusBarVisible(window, prefs.showStatusBar)
        SystemHelper.setSystemBarAppearance(window, !isLightText)

        // Clock & date
        binding.layoutClockDate.isVisible = prefs.showDateTime
        val alignGravity = getAlignmentGravity()
        binding.layoutClockDate.gravity = alignGravity
        binding.tvClock.setTextColor(primaryTextColor)
        binding.tvDate.setTextColor(secondaryTextColor)
        binding.tvHomeHint.setTextColor(secondaryTextColor)

        // Drawer styling
        binding.etSearch.setTextColor(primaryTextColor)
        binding.etSearch.setHintTextColor(secondaryTextColor)
        binding.btnClearSearch.setTextColor(primaryTextColor)
        binding.btnSettings.setTextColor(primaryTextColor)
        binding.drawerDivider.setBackgroundColor(primaryTextColor)
        binding.tvEmptyApps.setTextColor(secondaryTextColor)

        adapter.textColor = primaryTextColor
        adapter.textSizeSp = getDrawerTextSizeSp()
        adapter.textGravity = alignGravity
    }

    private fun getPrimaryTextColor(): Int =
        if (prefs.appTheme == Prefs.THEME_DARK || prefs.appTheme == Prefs.THEME_WALLPAPER_LIGHT_TEXT) {
            Color.WHITE
        } else {
            Color.BLACK
        }

    private fun getAlignmentGravity(): Int = when (prefs.homeAlignment) {
        Prefs.ALIGN_CENTER -> Gravity.CENTER_HORIZONTAL
        Prefs.ALIGN_RIGHT -> Gravity.END
        else -> Gravity.START
    }

    private fun getHomeAppTextSizeSp(): Float = when (prefs.textSize) {
        Prefs.SIZE_SMALL -> 22f
        Prefs.SIZE_LARGE -> 32f
        else -> 26f
    }

    private fun getDrawerTextSizeSp(): Float = when (prefs.textSize) {
        Prefs.SIZE_SMALL -> 18f
        Prefs.SIZE_LARGE -> 26f
        else -> 22f
    }

    private fun resolveSelectableItemBackground(): Int {
        val outValue = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
        return outValue.resourceId
    }

    private fun showAppOptionsDialog(app: AppModel) {
        val options = arrayOf("Pin to Home", "Rename", "Hide", "App Info", "Uninstall")
        MaterialAlertDialogBuilder(this)
            .setTitle(app.appLabel)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showPinToSlotDialog(app)
                    1 -> showRenameDialog(app)
                    2 -> {
                        val hidden = prefs.hiddenApps
                        hidden.add(app.packageName)
                        prefs.hiddenApps = hidden
                        loadApps()
                        Toast.makeText(this, "${app.appLabel} hidden", Toast.LENGTH_SHORT).show()
                    }
                    3 -> repo.openAppInfo(app.packageName)
                    4 -> repo.uninstallApp(app.packageName)
                }
            }
            .show()
    }

    private fun showPinToSlotDialog(app: AppModel) {
        val count = prefs.homeAppsNum
        val slotLabels = Array(count) { i ->
            val existing = prefs.getHomeAppName(i)
            if (existing.isBlank()) "Slot ${i + 1} (Empty)" else "Slot ${i + 1}: $existing"
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Pin ${app.appLabel} to…")
            .setItems(slotLabels) { _, slot ->
                prefs.setHomeApp(slot, app.packageName, app.activityClassName, app.appLabel)
                populateHomeApps()
                Toast.makeText(this, "Pinned to slot ${slot + 1}", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showRenameDialog(app: AppModel) {
        val input = EditText(this).apply {
            setText(prefs.getCustomAppName(app.packageName) ?: app.appLabel)
            setSelection(text.length)
            setPadding(48, 32, 48, 32)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Rename ${app.appLabel}")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                prefs.setCustomAppName(app.packageName, input.text.toString())
                loadApps()
                populateHomeApps()
            }
            .setNeutralButton("Reset") { _, _ ->
                prefs.setCustomAppName(app.packageName, null)
                loadApps()
                populateHomeApps()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }
}
