package com.reau.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Hemi's palette, "First light": the true black of Hanle's night and the orange that comes up behind the ridges. One accent, warm greys, nothing else. The names are REau's (Ouro was its gold,
// Carvao its charcoal, Marfim its ivory): kept, so that a change of REau's screens can still be brought in; only the values are Hemi's.

// The 5 brand colours
val Ouro = Color(0xFFFF6B00)       // main action, active states
val OuroSuave = Color(0xFFB3AAA1)  // borders
val SuaveClaro = Color(0xFFCDC3B9) // supporting text (dark): lighter than the borders, because its cards are glass over a sunrise
val Carvao = Color(0xFF131110)     // surface (dark) · chrome (light)
val Grafite = Color(0xFF000000)    // background (dark) · text (light)
val Marfim = Color(0xFFF7F3EE)     // text (dark) · background (light)
// The 4 status colours of the dark theme (the light one has darker tones of its own, below)
val StatusErro = Color(0xFFFF4D5E)
val StatusSucesso = Color(0xFFFF9A4D)
val StatusAtencao = Color(0xFFFFC53D)
val StatusInfo = Color(0xFFC9BFB5)
// The error colour as TEXT (an experimental row's letters, "Delete", "Forget"): StatusErro reads at 3.9:1 on Carvão and 3.5:1 on Marfim,
// under the 4.5:1 small text needs. A lighter red on the dark theme and a darker one on the light theme; the status icons keep StatusErro.
val ErroTextoNoEscuro = Color(0xFFFF7C88)
val ErroTextoNoClaro = Color(0xFFB3261E)
// The other states as TEXT in the dark theme (a card's title, "Granted", "Servidor ligado"): the brand's green (4.0:1 on Carvão), orange
// (4.3:1) and blue (4.2:1) are under the 4.5:1 small text needs. Lighter ones for the letters; the icons and borders keep the brand's,
// which read at 3:1 or more on every ground. In the light theme the letters are Grafite (the icon carries the colour).
val SucessoTextoNoEscuro = Color(0xFFFFB378)
val AtencaoTextoNoEscuro = Color(0xFFFFD166)
val InfoTextoNoEscuro = Color(0xFFD9CFC5)
// The rain pill of the Clima screen: its amount and its fill, warm like the rest, reading at 4.5:1 or more on the pill and on the card, with the
// pill stepping 1.1:1 or more from the card (StatusContrastTest). In the dark theme the amount is InfoTextoNoEscuro.
val ChuvaTextoNoClaro = Color(0xFF7A3A08)
val ChuvaFundoNoEscuro = Color(0xFF241D17)
val ChuvaFundoNoClaro = Color(0xFFF1E3D6)

// The light theme's cards, and its status icons (the dark theme's are too pale for 3:1 on a light ground).
val Papel = Color(0xFFFFFFFF)
val ErroNoClaro = Color(0xFFD23A2E)
val SucessoNoClaro = Color(0xFFB84A00)
val AtencaoNoClaro = Color(0xFFB05E00)
val InfoNoClaro = Color(0xFF6B5F54)

// Blends worked out beforehand (Material 3 wants solid colours)
private val OuroSobreGrafite12 = Color(0xFF1F0D00)  // Ouro 12% over Grafite
private val OuroSobreMarfim12 = Color(0xFFF9E3D0)   // Ouro 12% over Marfim
private val OuroSuaveSobreGrafite22 = Color(0xFF2B2622)
private val Grafite62SobreMarfim = Color(0xFF655C54) // supporting text in the light theme

val REauDark = darkColorScheme(
    primary = Ouro, onPrimary = Grafite,
    primaryContainer = OuroSobreGrafite12, onPrimaryContainer = Ouro,
    secondary = OuroSuave, onSecondary = Grafite,
    background = Grafite, onBackground = Marfim,
    surface = Grafite, onSurface = Marfim,
    surfaceVariant = Carvao, onSurfaceVariant = SuaveClaro,
    surfaceContainerLowest = Grafite, surfaceContainerLow = Carvao,
    surfaceContainer = Carvao, surfaceContainerHigh = Carvao, surfaceContainerHighest = Carvao,
    outline = OuroSuave, outlineVariant = OuroSuaveSobreGrafite22,
    error = ErroTextoNoEscuro, onError = Grafite,
    inverseSurface = Marfim, inverseOnSurface = Grafite, inversePrimary = Ouro,
)

val REauLight = lightColorScheme(
    primary = Ouro, onPrimary = Grafite,            // in the light theme Ouro is only a fill: never text
    primaryContainer = OuroSobreMarfim12, onPrimaryContainer = Grafite,
    secondary = OuroSuave, onSecondary = Grafite,
    background = Marfim, onBackground = Grafite,
    surface = Marfim, onSurface = Grafite,
    surfaceVariant = Marfim, onSurfaceVariant = Grafite62SobreMarfim,
    surfaceContainerLowest = Papel, surfaceContainerLow = Papel,
    surfaceContainer = Papel, surfaceContainerHigh = Papel,
    surfaceContainerHighest = Carvao,               // chrome: the top bar, the tabs' track
    outline = OuroSuave, outlineVariant = OuroSuave,
    error = ErroTextoNoClaro, onError = Marfim,
    inverseSurface = Carvao, inverseOnSurface = Marfim, inversePrimary = Ouro,
)

@Immutable
data class REauStatusColors(
    val success: Color = StatusSucesso,
    val warning: Color = StatusAtencao,
    val info: Color = StatusInfo,
    val error: Color = StatusErro,
    /** The "off" state's colour (icon and border). */
    val idle: Color,
    /** Chrome: the top bar in the light theme, the tabs' track. */
    val chrome: Color = Carvao,
    val onChrome: Color = Marfim,
    /** The states as text (see [com.reau.app.ui.components.textColor]): 4.5:1 on every ground of the theme. */
    val successText: Color = SucessoTextoNoEscuro,
    val warningText: Color = AtencaoTextoNoEscuro,
    val infoText: Color = InfoTextoNoEscuro,
    val errorText: Color = ErroTextoNoEscuro,
    /** The rain pill's amount ("4,2 mm"): blue in both themes, 4.5:1 on the pill and on the card. */
    val rainText: Color = InfoTextoNoEscuro,
    /** The rain pill's fill: a step from the card, solid. */
    val rainChip: Color = ChuvaFundoNoEscuro,
)

val REauStatusDark = REauStatusColors(idle = OuroSuave)
val REauStatusLight = REauStatusColors(
    success = SucessoNoClaro, warning = AtencaoNoClaro, info = InfoNoClaro, error = ErroNoClaro,
    idle = Grafite62SobreMarfim, successText = Grafite, warningText = Grafite, infoText = Grafite, errorText = Grafite,
    rainText = ChuvaTextoNoClaro, rainChip = ChuvaFundoNoClaro,
)

val LocalREauStatus = staticCompositionLocalOf { REauStatusDark }
