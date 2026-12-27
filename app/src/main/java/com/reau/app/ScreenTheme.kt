package com.reau.app

import com.reau.app.settings.MapTheme
import com.reau.app.settings.REauSettings
import com.reau.app.settings.SettingsStore
import kotlin.concurrent.thread

/** The place for the sun, learned while REau is on the screen (off the main thread). */
internal fun learnSunPlace(context: android.content.Context, thenWeather: Boolean = false, then: () -> Unit = {}) {
    val settings = SettingsStore.open(context).load()
    thread(name = "sun-place") {
        com.reau.app.service.PhonePlace.learn(context, settings.useLocation)
        then()
        // Each time REau is opened it fetches the weather by itself (only with "Clima no
        // painel" on; the keeper itself does nothing otherwise), once the place is learned.
        if (thenWeather && settings.weatherWanted) {
            kotlinx.coroutines.runBlocking {
                runCatching {
                    com.reau.app.weather.WeatherKeeper.refreshIfStale(context, maxAgeMs = com.reau.app.weather.WeatherKeeper.OPEN_GAP_MS)
                }
            }
        }
    }
}

/**
 * Whether Hemi's own screens are dark glass, as the rider's "Tema" says: always, unless the rider picked "Light" (paper, for reading in hard sun).
 * "By the sun" is the signal for Android Auto and its apps (service/DayNight.kt): Hemi's screens do not turn white with the day, because the garage,
 * one tap away, is dark at any hour.
 */
internal fun screensDark(settings: REauSettings): Boolean = settings.mapTheme != MapTheme.DAY
