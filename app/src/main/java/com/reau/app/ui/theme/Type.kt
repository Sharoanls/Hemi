package com.reau.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.reau.app.R

// The fonts live in res/font, inside the APK
// (REau downloads nothing): static instances of Google Fonts' variable files, all OFL 1.1 (licenses/fonts/).
// big_shoulders_700/900.ttf (the titles and the dial) · geist_400/500/600/700.ttf (everything read) · jetbrains_mono_400/500.ttf (the log)
val Display = FontFamily(Font(R.font.big_shoulders_700, FontWeight.Bold), Font(R.font.big_shoulders_900, FontWeight.Black))
val Body = FontFamily(
    Font(R.font.geist_400, FontWeight.Normal),
    Font(R.font.geist_500, FontWeight.Medium),
    Font(R.font.geist_600, FontWeight.SemiBold),
    Font(R.font.geist_700, FontWeight.Bold),
)
val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono_400, FontWeight.Normal), Font(R.font.jetbrains_mono_500, FontWeight.Medium))

val REauTypography = Typography(
    // "REau"
    displaySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 34.sp),
    // headline
    headlineLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 38.sp, lineHeight = 38.sp),
    // bridge card
    headlineMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 35.sp),
    // screen title
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 30.sp),
    // sheet, dialog
    titleLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 25.sp, lineHeight = 28.sp),
    // shortcut
    titleMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp),
    // row title
    titleSmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    // supporting line
    bodySmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    // buttons
    labelLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    // SECTION LABEL (capitals)
    labelMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 16.sp, letterSpacing = 0.02.em),
    // the NA HORA chip
    labelSmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.02.em),
)

/** REau's own: the log, the technical line, the counters' values. 12 sp is the floor of every text of the app. */
val REauMono = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp)

/** [REauMono] on a tighter line, for the technical lines under a title. */
val REauMonoCompact = REauMono.copy(lineHeight = 16.sp)
val REauCounterValue = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium, fontSize = 18.sp)
