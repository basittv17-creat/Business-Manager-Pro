package com.awasigogera.business

import android.content.res.Configuration
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE)
class PaletteTest {
    private fun configuration(nightMode:Int)=Configuration().apply {
        uiMode=(uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
    }
    @Test fun lightModeUsesSoftGreenOfficePalette() {
        AppPalette.update(configuration(Configuration.UI_MODE_NIGHT_NO))
        assertFalse(AppPalette.isDark)
        assertEquals(Color.parseColor("#F4F8F3"),AppPalette.page)
        assertEquals(Color.parseColor("#FFFFFF"),AppPalette.card)
        assertEquals(Color.parseColor("#1B3A2A"),AppPalette.ink)
        assertEquals(Color.parseColor("#D9EBDD"),AppPalette.primary)
        assertEquals(Color.parseColor("#2F7D4A"),AppPalette.accent)
    }
    @Test fun darkModeFollowsAndroidSystemNightSetting() {
        AppPalette.update(configuration(Configuration.UI_MODE_NIGHT_YES))
        assertTrue(AppPalette.isDark)
        assertEquals(Color.parseColor("#111B15"),AppPalette.page)
        assertEquals(Color.parseColor("#1B2A20"),AppPalette.card)
        assertEquals(Color.parseColor("#E6F0E8"),AppPalette.ink)
        assertEquals(Color.parseColor("#2B5E3D"),AppPalette.primary)
        assertEquals(Color.parseColor("#8DD9A8"),AppPalette.accent)
    }
}
