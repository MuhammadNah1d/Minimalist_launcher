package com.project250.Minimalist_launcher

import com.project250.Minimalist_launcher.data.AppModel
import org.junit.Assert.assertEquals
import org.junit.Test

class AppModelTest {
    @Test
    fun appModelSortsCaseInsensitively() {
        val apps = listOf(
            AppModel("youtube", "com.google.android.youtube", "Main"),
            AppModel("Browser", "com.browser", "Main"),
            AppModel("alarm", "com.alarm", "Main")
        ).sorted()

        assertEquals(listOf("alarm", "Browser", "youtube"), apps.map { it.appLabel })
    }
}
