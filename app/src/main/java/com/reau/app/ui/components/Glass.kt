package com.reau.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.reau.app.R
import com.reau.app.ui.theme.LocalREauDark

// Hemi's glass, the same as the garage's: a soft sunrise stands still behind every screen and the cards are clear dark panes over it, lit along the
// top edge. Nothing is blurred while it is drawn (the picture is soft already), so it costs a scrolling list nothing. The light theme keeps its paper.

/** How much of the sunrise is held back, so that the supporting text reads on a card over its brightest part. */
private const val DAWN_SHADE = 0.28f

/** The ground of every screen: the sunrise in the dark theme, the plain background in the light one. */
@Composable
fun GlassGround(content: @Composable () -> Unit) {
    val dark = LocalREauDark.current
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(colors.background)) {
        if (dark) {
            Image(painterResource(R.drawable.dawn), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = DAWN_SHADE)))
        }
        Surface(Modifier.fillMaxSize(), color = if (dark) Color.Transparent else colors.background, contentColor = colors.onBackground, content = content)
    }
}

/** What fills a card: clear glass, a little lighter where the light falls on it, with a breath of orange at the foot. */
@Composable
fun cardFill(): Brush = if (LocalREauDark.current) PANE else SolidColor(MaterialTheme.colorScheme.surfaceContainer)

/** A card's edge: bright at the top and fading down in the dark theme, the light theme's usual [hairline]. */
@Composable
fun cardEdge(): Brush = if (LocalREauDark.current) EDGE else SolidColor(hairline(0f))

/** What a sheet or a dialog is made of. It opens over a dimmed screen that it cannot blur, so it lets very little through. */
@Composable
fun sheetFill(): Color = if (LocalREauDark.current) Color(0xF71C130D) else MaterialTheme.colorScheme.surfaceContainer

private val PANE = Brush.linearGradient(0f to Color(0x24FFF6EC), .4f to Color(0x12FFF0E2), 1f to Color(0x16FFAA6E))
private val EDGE = Brush.verticalGradient(0f to Color(0x57FFFAF4), .3f to Color(0x26FFEEDE), 1f to Color(0x1AFFEEDE))

/** Lit from above: the orange of the main actions, in both themes. */
val EmberFill: Brush = Brush.verticalGradient(0f to Color(0xFFFF9440), .46f to Color(0xFFFF6B00), 1f to Color(0xFFF56200))
