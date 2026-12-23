package com.reau.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Hemi's palette, "Hanle": the gloss black of the bike, the lime of the garage, and the night sky of Hanle. The names are REau's (Ouro was its gold,
// Carvao its charcoal, Marfim its ivory): kept, so that a change of REau's screens can still be brought in; only the values are Hemi's.

// The 5 brand colours
val Ouro = Color(0xFFD6F36B)       // main action, active states
val OuroSuave = Color(0xFFA3A8B0)  // borders, supporting text
val Carvao = Color(0xFF16181C)     // surface (dark) · chrome (light)
val Grafite = Color(0xFF0B0C0E)    // background (dark) · text (light)
val Marfim = Color(0xFFEEF0F2)     // text (dark) · background (light)
// The 4 status colours of the dark theme (the light one has darker tones of its own, below)
val StatusErro = Color(0xFFFF5D50)
val StatusSucesso = Color(0xFF57C98A)
val StatusAtencao = Color(0xFFF5A524)
val StatusInfo = Color(0xFF6FA8FF)
// The error colour as TEXT (an experimental row's letters, "Delete", "Forget"): StatusErro reads at 3.9:1 on Carvão and 3.5:1 on Marfim,
// under the 4.5:1 small text needs. A lighter red on the dark theme and a darker one on the light theme; the status icons keep StatusErro.
val ErroTextoNoEscuro = Color(0xFFFF7A6E)
val ErroTextoNoClaro = Color(0xFFB3261E)
// The other states as TEXT in the dark theme (a card's title, "Granted", "Servidor ligado"): the brand's green (4.0:1 on Carvão), orange
// (4.3:1) and blue (4.2:1) are under the 4.5:1 small text needs. Lighter ones for the letters; the icons and borders keep the brand's,
// which read at 3:1 or more on every ground. In the light theme the letters are Grafite (the icon carries the colour).
val SucessoTextoNoEscuro = Color(0xFF74D69F)
val AtencaoTextoNoEscuro = Color(0xFFF8B84E)
val InfoTextoNoEscuro = Color(0xFF8AB8FF)
// The rain pill of the Clima screen: the amount in a deep blue in the light theme (5.2:1 on Marfim; the dark theme writes it in
// InfoTextoNoEscuro), on a pill of its own: the rain blue of the icons (0xFF1E88E5) at 14% over Carvao in the dark theme and at 12% over
// Marfim in the light one (each is the most the text still reads at 4.5:1 on, and the pill still steps 1.1:1 or more from the card).
val ChuvaTextoNoClaro = Color(0xFF1A5FA8)
val ChuvaFundoNoEscuro = Color(0xFF1F2C3D)
val ChuvaFundoNoClaro = Color(0xFFD3E0EE)

// The light theme's cards, and its status icons (the dark theme's are too pale for 3:1 on a light ground).
val Papel = Color(0xFFFFFFFF)
val ErroNoClaro = Color(0xFFD23A2E)
val SucessoNoClaro = Color(0xFF1E8751)
val AtencaoNoClaro = Color(0xFFB05E00)
val InfoNoClaro = Color(0xFF2F6FD0)

// Blends worked out beforehand (Material 3 wants solid colours)
private val OuroSobreGrafite12 = Color(0xFF232819)  // Ouro 12% over Grafite
private val OuroSobreMarfim12 = Color(0xFFEBF0E2)   // Ouro 12% over Marfim
private val OuroSuaveSobreGrafite22 = Color(0xFF2B2E34)
private val Grafite62SobreMarfim = Color(0xFF5A5F68) // supporting text in the light theme

val REauDark = darkColorScheme(
    primary = Ouro, onPrimary = Grafite,
    primaryContainer = OuroSobreGrafite12, onPrimaryContainer = Ouro,
    secondary = OuroSuave, onSecondary = Grafite,
    background = Grafite, onBackground = Marfim,
    surface = Grafite, onSurface = Marfim,
    surfaceVariant = Carvao, onSurfaceVariant = OuroSuave,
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
    /** The rain pill's fill: a faint blue, a step from the card (the border is the rain blue of the icons), solid. */
    val rainChip: Color = ChuvaFundoNoEscuro,
)

val REauStatusDark = REauStatusColors(idle = OuroSuave)
val REauStatusLight = REauStatusColors(
    success = SucessoNoClaro, warning = AtencaoNoClaro, info = InfoNoClaro, error = ErroNoClaro,
    idle = Grafite62SobreMarfim, successText = Grafite, warningText = Grafite, infoText = Grafite, errorText = Grafite,
    rainText = ChuvaTextoNoClaro, rainChip = ChuvaFundoNoClaro,
)

val LocalREauStatus = staticCompositionLocalOf { REauStatusDark }
