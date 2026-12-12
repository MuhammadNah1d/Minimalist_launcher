package com.project250.Minimalist_launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast

class AppRepository(private val context: Context, private val prefs: Prefs) {

    private val launcherApps =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager =
        context.getSystemService(Context.USER_SERVICE) as UserManager

    fun getInstalledApps(includeHidden: Boolean = false): List<AppModel> {
        val myUser = Process.myUserHandle()
        val hiddenSet = prefs.hiddenApps
        val ownPackage = context.packageName
        val result = mutableListOf<AppModel>()

        for (profile in userManager.userProfiles) {
            val isWork = profile != myUser
            val activities = try {
                launcherApps.getActivityList(null, profile)
            } catch (_: Exception) {
                emptyList()
            }
            for (info in activities) {
                val pkg = info.applicationInfo.packageName
                if (pkg == ownPackage) continue
                if (!includeHidden && hiddenSet.contains(pkg)) continue

                val baseLabel = info.label?.toString() ?: pkg
                val displayLabel = prefs.getCustomAppName(pkg) ?: baseLabel
                val labelWithBadge = if (isWork) "$displayLabel (Work)" else displayLabel

                result.add(
                    AppModel(
                        appLabel = labelWithBadge,
                        packageName = pkg,
                        activityClassName = info.componentName.className,
                        user = profile,
                        isWorkProfile = isWork
                    )
                )
            }
        }
        result.sort()
        return result
    }

    fun getHiddenApps(): List<AppModel> {
        val hiddenSet = prefs.hiddenApps
        if (hiddenSet.isEmpty()) return emptyList()
        return getInstalledApps(includeHidden = true).filter { hiddenSet.contains(it.packageName) }
    }

    fun launchApp(app: AppModel) {
        try {
            val component = ComponentName(app.packageName, app.activityClassName)
            launcherApps.startMainActivity(component, app.user ?: Process.myUserHandle(), null, null)
        } catch (_: Exception) {
            launchByPackage(app.packageName)
        }
    }

    fun launchApp(packageName: String, activityName: String) {
        if (packageName.isBlank()) return
        if (activityName.isNotBlank()) {
            try {
                val component = ComponentName(packageName, activityName)
                launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
                return
            } catch (_: Exception) {
                // Fallback to package launch
            }
        }
        launchByPackage(packageName)
    }

    fun launchByPackage(packageName: String) {
        if (packageName.isBlank()) return
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open app", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "App not installed", Toast.LENGTH_SHORT).show()
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open app info", Toast.LENGTH_SHORT).show()
        }
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to uninstall app", Toast.LENGTH_SHORT).show()
        }
    }

    fun openClockApp() {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // Ignore if no clock app handles it
        }
    }

    fun openCalendarApp() {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW).apply {
                data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallback)
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    fun openDefaultCamera() {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No camera app found", Toast.LENGTH_SHORT).show()
        }
    }

    fun openDefaultDialer() {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No phone app found", Toast.LENGTH_SHORT).show()
        }
    }
}
