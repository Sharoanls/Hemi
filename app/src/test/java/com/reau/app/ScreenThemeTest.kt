package com.reau.app

import com.reau.app.settings.MapTheme
import com.reau.app.settings.REauSettings
import org.junit.Assert.assertEquals
import org.junit.Test

/** Hemi's own screens are dark glass at any hour; only the rider's own "Light" turns them to paper. */
class ScreenThemeTest {
    @Test
    fun `only the light theme chosen by the rider makes the screens light`() {
        val dark = MapTheme.entries.associateWith { screensDark(REauSettings(mapTheme = it)) }
        assertEquals(mapOf(MapTheme.AUTO to true, MapTheme.DAY to false, MapTheme.NIGHT to true), dark)
    }
}
