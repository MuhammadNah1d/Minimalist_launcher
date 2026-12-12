package com.project250.Minimalist_launcher.ui

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.project250.Minimalist_launcher.R
import com.project250.Minimalist_launcher.data.AppRepository
import com.project250.Minimalist_launcher.data.Prefs
import com.project250.Minimalist_launcher.databinding.ActivitySettingsBinding
import com.project250.Minimalist_launcher.service.LockScreenAccessibilityService
import com.project250.Minimalist_launcher.util.SystemHelper

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: Prefs
    private lateinit var repo: AppRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = Prefs(this)
        repo = AppRepository(this, prefs)

        binding.btnBack.setOnClickListener { finish() }

        setupPickers()
        setupSwitches()
        refreshValues()
        applyTheme()
    }

    private fun setupPickers() {
        binding.rowTheme.setOnClickListener {
            val themes = arrayOf(
                "Dark (Solid Black)",
                "Light (Solid White)",
                "Wallpaper (Light Text)",
                "Wallpaper (Dark Text)"
            )
            MaterialAlertDialogBuilder(this)
                .setTitle("Theme")
                .setSingleChoiceItems(themes, prefs.appTheme) { dialog, which ->
                    prefs.appTheme = which
                    applyTheme()
                    refreshValues()
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowHomeAppsNum.setOnClickListener {
            val counts = Array(8) { "${it + 1} apps" }
            MaterialAlertDialogBuilder(this)
                .setTitle("Home apps count")
                .setSingleChoiceItems(counts, prefs.homeAppsNum - 1) { dialog, which ->
                    prefs.homeAppsNum = which + 1
                    refreshValues()
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowTextSize.setOnClickListener {
            val sizes = arrayOf("Small", "Medium", "Large")
            MaterialAlertDialogBuilder(this)
                .setTitle("Text size")
                .setSingleChoiceItems(sizes, prefs.textSize) { dialog, which ->
                    prefs.textSize = which
                    refreshValues()
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowAlignment.setOnClickListener {
            val alignments = arrayOf("Left", "Center", "Right")
            MaterialAlertDialogBuilder(this)
                .setTitle("Alignment")
                .setSingleChoiceItems(alignments, prefs.homeAlignment) { dialog, which ->
                    prefs.homeAlignment = which
                    refreshValues()
                    dialog.dismiss()
                }
                .show()
        }

        binding.rowSwipeLeft.setOnClickListener {
            showSwipeAppPicker(isLeft = true)
        }

        binding.rowSwipeRight.setOnClickListener {
            showSwipeAppPicker(isLeft = false)
        }

        binding.rowHiddenApps.setOnClickListener {
            showHiddenAppsDialog()
        }

        binding.rowDefaultLauncher.setOnClickListener {
            SystemHelper.openHomeSettings(this)
        }
    }

    private fun setupSwitches() {
        binding.switchDateTime.isChecked = prefs.showDateTime
        binding.switchDateTime.setOnCheckedChangeListener { _, checked ->
            prefs.showDateTime = checked
        }

        binding.switchStatusBar.isChecked = prefs.showStatusBar
        binding.switchStatusBar.setOnCheckedChangeListener { _, checked ->
            prefs.showStatusBar = checked
        }

        binding.switchAutoKeyboard.isChecked = prefs.autoShowKeyboard
        binding.switchAutoKeyboard.setOnCheckedChangeListener { _, checked ->
            prefs.autoShowKeyboard = checked
        }

        binding.switchAutoOpen.isChecked = prefs.autoOpenSingleApp
        binding.switchAutoOpen.setOnCheckedChangeListener { _, checked ->
            prefs.autoOpenSingleApp = checked
        }

        binding.switchDoubleTapLock.isChecked = prefs.doubleTapToLock
        binding.switchDoubleTapLock.setOnCheckedChangeListener { _, checked ->
            prefs.doubleTapToLock = checked
            if (checked && !LockScreenAccessibilityService.isEnabled()) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Accessibility Service Required")
                    .setMessage(
                        "Enable \"Minimalist Launcher Double-Tap Lock\" in Accessibility Settings to lock the screen with a double-tap."
                    )
                    .setPositiveButton("Open Settings") { _, _ ->
                        SystemHelper.openAccessibilitySettings(this)
                    }
                    .setNegativeButton("Later", null)
                    .show()
            }
        }
    }

    private fun showSwipeAppPicker(isLeft: Boolean) {
        val apps = repo.getInstalledApps(includeHidden = false)
        val labels = Array(apps.size + 1) { idx ->
            if (idx == 0) {
                if (isLeft) "Default (Camera)" else "Default (Phone)"
            } else {
                apps[idx - 1].appLabel
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (isLeft) "Swipe Left App" else "Swipe Right App")
            .setItems(labels) { _, which ->
                if (which == 0) {
                    if (isLeft) {
                        prefs.swipeLeftPackage = ""
                        prefs.swipeLeftName = "Camera"
                    } else {
                        prefs.swipeRightPackage = ""
                        prefs.swipeRightName = "Phone"
                    }
                } else {
                    val chosen = apps[which - 1]
                    if (isLeft) {
                        prefs.swipeLeftPackage = chosen.packageName
                        prefs.swipeLeftName = chosen.appLabel
                    } else {
                        prefs.swipeRightPackage = chosen.packageName
                        prefs.swipeRightName = chosen.appLabel
                    }
                }
                refreshValues()
            }
            .show()
    }

    private fun showHiddenAppsDialog() {
        val hidden = repo.getHiddenApps()
        if (hidden.isEmpty()) {
            Toast.makeText(this, R.string.no_hidden_apps, Toast.LENGTH_SHORT).show()
            return
        }
        val names = hidden.map { it.appLabel }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle("Hidden apps (tap to unhide)")
            .setItems(names) { _, which ->
                val app = hidden[which]
                val set = prefs.hiddenApps
                set.remove(app.packageName)
                prefs.hiddenApps = set
                refreshValues()
                Toast.makeText(this, "${app.appLabel} unhidden", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun refreshValues() {
        binding.tvThemeValue.text = when (prefs.appTheme) {
            Prefs.THEME_LIGHT -> "Light (Solid White)"
            Prefs.THEME_WALLPAPER_LIGHT_TEXT -> "Wallpaper (Light Text)"
            Prefs.THEME_WALLPAPER_DARK_TEXT -> "Wallpaper (Dark Text)"
            else -> "Dark (Solid Black)"
        }
        binding.tvHomeAppsValue.text = "${prefs.homeAppsNum} apps"
        binding.tvTextSizeValue.text = when (prefs.textSize) {
            Prefs.SIZE_SMALL -> "Small"
            Prefs.SIZE_LARGE -> "Large"
            else -> "Medium"
        }
        binding.tvAlignmentValue.text = when (prefs.homeAlignment) {
            Prefs.ALIGN_CENTER -> "Center"
            Prefs.ALIGN_RIGHT -> "Right"
            else -> "Left"
        }
        binding.tvSwipeLeftValue.text = prefs.swipeLeftName
        binding.tvSwipeRightValue.text = prefs.swipeRightName
        val hiddenCount = prefs.hiddenApps.size
        binding.tvHiddenAppsValue.text =
            if (hiddenCount == 0) getString(R.string.no_hidden_apps) else "$hiddenCount hidden"
    }

    private fun applyTheme() {
        val isLightBg = prefs.appTheme == Prefs.THEME_LIGHT ||
            prefs.appTheme == Prefs.THEME_WALLPAPER_DARK_TEXT
        val bg = if (isLightBg) Color.WHITE else Color.BLACK
        val fg = if (isLightBg) Color.BLACK else Color.WHITE

        binding.settingsRoot.setBackgroundColor(bg)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        SystemHelper.setSystemBarAppearance(window, isLightBg)

        val textViews = listOf(
            binding.btnBack,
            binding.tvSettingsHeader,
            binding.secAppearance,
            binding.tvThemeLabel,
            binding.tvThemeValue,
            binding.tvHomeAppsLabel,
            binding.tvHomeAppsValue,
            binding.tvTextSizeLabel,
            binding.tvTextSizeValue,
            binding.tvAlignmentLabel,
            binding.tvAlignmentValue,
            binding.switchDateTime,
            binding.switchStatusBar,
            binding.secGestures,
            binding.switchAutoKeyboard,
            binding.switchAutoOpen,
            binding.switchDoubleTapLock,
            binding.tvSwipeLeftLabel,
            binding.tvSwipeLeftValue,
            binding.tvSwipeRightLabel,
            binding.tvSwipeRightValue,
            binding.secSystem,
            binding.tvHiddenAppsLabel,
            binding.tvHiddenAppsValue,
            binding.tvDefaultLauncherLabel,
            binding.tvDefaultLauncherSub
        )
        textViews.forEach { it.setTextColor(fg) }
    }
}
