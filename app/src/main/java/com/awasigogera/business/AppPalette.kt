package com.awasigogera.business

import android.content.res.Configuration
import android.graphics.Color

/** Central green office palette; Android recreates the Activity when system uiMode changes. */
internal object AppPalette {
    private var darkMode = false
    fun update(configuration: Configuration) {
        darkMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
    val isDark: Boolean get() = darkMode
    val ink: Int get() = Color.parseColor(if (darkMode) "#E6F0E8" else "#1B3A2A")
    val page: Int get() = Color.parseColor(if (darkMode) "#111B15" else "#F4F8F3")
    val card: Int get() = Color.parseColor(if (darkMode) "#1B2A20" else "#FFFFFF")
    val primary: Int get() = Color.parseColor(if (darkMode) "#2B5E3D" else "#D9EBDD")
    val border: Int get() = Color.parseColor(if (darkMode) "#405848" else "#C7D9C9")
    val soft: Int get() = Color.parseColor(if (darkMode) "#203429" else "#E7F0E8")
    val accent: Int get() = Color.parseColor(if (darkMode) "#8DD9A8" else "#2F7D4A")
    val alert: Int get() = Color.parseColor(if (darkMode) "#FFB4AB" else "#B3261E")
    val success: Int get() = Color.parseColor(if (darkMode) "#8DD9A8" else "#1B6B45")
    val due: Int get() = Color.parseColor(if (darkMode) "#FFB4AB" else "#A33B28")
    val statusBar: Int get() = Color.parseColor(if (darkMode) "#0D1711" else "#205A3A")
}
