package com.project250.Minimalist_launcher.data

import android.os.UserHandle

data class AppModel(
    val appLabel: String,
    val packageName: String,
    val activityClassName: String,
    val user: UserHandle? = null,
    val isWorkProfile: Boolean = false
) : Comparable<AppModel> {
    override fun compareTo(other: AppModel): Int =
        appLabel.lowercase().compareTo(other.appLabel.lowercase())
}
