package com.project250.Minimalist_launcher.data

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("minimalist_launcher_prefs", Context.MODE_PRIVATE)

    companion object {
        const val THEME_DARK = 0
        const val THEME_LIGHT = 1
        const val THEME_WALLPAPER_LIGHT_TEXT = 2
        const val THEME_WALLPAPER_DARK_TEXT = 3

        const val ALIGN_LEFT = 0
        const val ALIGN_CENTER = 1
        const val ALIGN_RIGHT = 2

        const val SIZE_SMALL = 0
        const val SIZE_MEDIUM = 1
        const val SIZE_LARGE = 2

        private const val KEY_HOME_APPS_NUM = "home_apps_num"
        private const val KEY_HOME_APP_PREFIX = "home_app_slot_"
        private const val KEY_APP_THEME = "app_theme"
        private const val KEY_TEXT_SIZE = "text_size"
        private const val KEY_HOME_ALIGN = "home_align"
        private const val KEY_SHOW_DATE_TIME = "show_date_time"
        private const val KEY_SHOW_STATUS_BAR = "show_status_bar"
        private const val KEY_AUTO_KEYBOARD = "auto_keyboard"
        private const val KEY_AUTO_OPEN_APP = "auto_open_app"
        private const val KEY_DOUBLE_TAP_LOCK = "double_tap_lock"
        private const val KEY_HIDDEN_APPS = "hidden_apps"
        private const val KEY_RENAME_PREFIX = "rename_app_"
        private const val KEY_SWIPE_LEFT_PKG = "swipe_left_pkg"
        private const val KEY_SWIPE_LEFT_NAME = "swipe_left_name"
        private const val KEY_SWIPE_RIGHT_PKG = "swipe_right_pkg"
        private const val KEY_SWIPE_RIGHT_NAME = "swipe_right_name"
        private const val KEY_FIRST_OPEN = "first_open"
    }

    var isFirstOpen: Boolean
        get() = prefs.getBoolean(KEY_FIRST_OPEN, true)
        set(value) = prefs.edit().putBoolean(KEY_FIRST_OPEN, value).apply()

    var homeAppsNum: Int
        get() = prefs.getInt(KEY_HOME_APPS_NUM, 4).coerceIn(1, 8)
        set(value) = prefs.edit().putInt(KEY_HOME_APPS_NUM, value.coerceIn(1, 8)).apply()

    var appTheme: Int
        get() = prefs.getInt(KEY_APP_THEME, THEME_DARK)
        set(value) = prefs.edit().putInt(KEY_APP_THEME, value).apply()

    var textSize: Int
        get() = prefs.getInt(KEY_TEXT_SIZE, SIZE_MEDIUM)
        set(value) = prefs.edit().putInt(KEY_TEXT_SIZE, value).apply()

    var homeAlignment: Int
        get() = prefs.getInt(KEY_HOME_ALIGN, ALIGN_LEFT)
        set(value) = prefs.edit().putInt(KEY_HOME_ALIGN, value).apply()

    var showDateTime: Boolean
        get() = prefs.getBoolean(KEY_SHOW_DATE_TIME, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_DATE_TIME, value).apply()

    var showStatusBar: Boolean
        get() = prefs.getBoolean(KEY_SHOW_STATUS_BAR, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_STATUS_BAR, value).apply()

    var autoShowKeyboard: Boolean
        get() = prefs.getBoolean(KEY_AUTO_KEYBOARD, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_KEYBOARD, value).apply()

    var autoOpenSingleApp: Boolean
        get() = prefs.getBoolean(KEY_AUTO_OPEN_APP, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_OPEN_APP, value).apply()

    var doubleTapToLock: Boolean
        get() = prefs.getBoolean(KEY_DOUBLE_TAP_LOCK, true)
        set(value) = prefs.edit().putBoolean(KEY_DOUBLE_TAP_LOCK, value).apply()

    var hiddenApps: MutableSet<String>
        get() = prefs.getStringSet(KEY_HIDDEN_APPS, emptySet())?.toMutableSet() ?: mutableSetOf()
        set(value) = prefs.edit().putStringSet(KEY_HIDDEN_APPS, value).apply()

    fun getHomeAppPackage(slot: Int): String =
        prefs.getString("${KEY_HOME_APP_PREFIX}${slot}_pkg", "") ?: ""

    fun getHomeAppActivity(slot: Int): String =
        prefs.getString("${KEY_HOME_APP_PREFIX}${slot}_act", "") ?: ""

    fun getHomeAppName(slot: Int): String =
        prefs.getString("${KEY_HOME_APP_PREFIX}${slot}_name", "") ?: ""

    fun setHomeApp(slot: Int, packageName: String, activityName: String, appName: String) {
        prefs.edit()
            .putString("${KEY_HOME_APP_PREFIX}${slot}_pkg", packageName)
            .putString("${KEY_HOME_APP_PREFIX}${slot}_act", activityName)
            .putString("${KEY_HOME_APP_PREFIX}${slot}_name", appName)
            .apply()
    }

    fun clearHomeApp(slot: Int) {
        setHomeApp(slot, "", "", "")
    }

    fun getCustomAppName(packageName: String): String? =
        prefs.getString("$KEY_RENAME_PREFIX$packageName", null)?.takeIf { it.isNotBlank() }

    fun setCustomAppName(packageName: String, newName: String?) {
        if (newName.isNullOrBlank()) {
            prefs.edit().remove("$KEY_RENAME_PREFIX$packageName").apply()
        } else {
            prefs.edit().putString("$KEY_RENAME_PREFIX$packageName", newName.trim()).apply()
        }
    }

    var swipeLeftPackage: String
        get() = prefs.getString(KEY_SWIPE_LEFT_PKG, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SWIPE_LEFT_PKG, value).apply()

    var swipeLeftName: String
        get() = prefs.getString(KEY_SWIPE_LEFT_NAME, "Camera") ?: "Camera"
        set(value) = prefs.edit().putString(KEY_SWIPE_LEFT_NAME, value).apply()

    var swipeRightPackage: String
        get() = prefs.getString(KEY_SWIPE_RIGHT_PKG, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SWIPE_RIGHT_PKG, value).apply()

    var swipeRightName: String
        get() = prefs.getString(KEY_SWIPE_RIGHT_NAME, "Phone") ?: "Phone"
        set(value) = prefs.edit().putString(KEY_SWIPE_RIGHT_NAME, value).apply()
}
