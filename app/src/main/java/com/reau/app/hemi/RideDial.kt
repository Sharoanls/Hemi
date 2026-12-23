package com.reau.app.hemi

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reau.app.ui.components.StatusKind
import com.reau.app.ui.components.rememberAnimationsOn
import com.reau.app.ui.theme.Display
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What the dial says in its middle: a [big] word or number and the [small] line under it, in amber with [warn]. [fuel] is how full the ticks are, 0 to 1 (null: not known). */
data class DialFace(val big: String, val small: String, val fuel: Float? = null, val warn: Boolean = false)

private val Lime = Color(HanleInk.LIME)
private val Amber = Color(HanleInk.AMBER)
private val Red = Color(0xFFFF4D5E)
private val Track = Color(0xFF241F1B)

/**
 * The main screen's dial, the size and the shape of the bike's own round dash. The left half of its rim is Android Auto and the right half the bike: each is dark while
 * off, has a light running up it while it connects, fills with orange when it is ready and glows red when it needs the rider; both full, they close at the top. The ticks
 * inside are the fuel. Night over Hanle in the glass, always dark, as the dash is. With Android's "remove animations" everything stands still in its place.
 */
@Composable
fun RideDial(androidAuto: StatusKind, dash: StatusKind, on: Boolean, face: DialFace, description: String, modifier: Modifier = Modifier) {
    val moving = rememberAnimationsOn()
    val left by animateFloatAsState(if (androidAuto == StatusKind.OK) 1f else 0f, tween(if (moving) FILL_MS else 0, easing = FastOutSlowInEasing), label = "aa")
    val right by animateFloatAsState(if (dash == StatusKind.OK) 1f else 0f, tween(if (moving) FILL_MS else 0, easing = FastOutSlowInEasing), label = "dash")
    val needle = needleSweep(on, moving)
    val busy = listOf(androidAuto, dash).any { it == StatusKind.CONNECTING || it == StatusKind.ERROR }
    val clock = if (moving) dialClock(busy) else null
    Box(modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f).testTag("ride_dial").semantics { contentDescription = "$description: ${face.big} ${face.small}" }, contentAlignment = Alignment.Center) {
        Glass(clock)
        // Everything that moves is read inside the draw step: a frame of the animation redraws these lines and recomposes nothing.
        Canvas(Modifier.fillMaxSize()) {
            val ms = clock?.value ?: 0f
            rim(LEFT_FROM, SIDE, androidAuto, left, ms)
            rim(RIGHT_FROM, -SIDE, dash, right, ms)
            if (left > .98f && right > .98f) drawCircle(Lime, RIM_W.dp.toPx() * .5f, polar(270f, rimRadius()))
            ticks(face, needle.value)
        }
        Column(Modifier.offset(y = (-12).dp).padding(horizontal = 46.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                face.big, color = Color(HanleInk.INK), fontFamily = Display, fontWeight = androidx.compose.ui.text.font.FontWeight.Black, maxLines = 1,
                fontSize = 92.sp, lineHeight = 88.sp, modifier = Modifier.testTag("dial_big"),
            )
            Text(
                face.small, color = if (face.warn) Amber else Color(0xFFD6CDC4), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                modifier = Modifier.testTag("dial_small"),
            )
        }
    }
}

/**
 * The dial's time in ms, going round every [CLOCK_MS]. Every frame while something runs on the rim ([busy]); with only the stars left to twinkle a few times a second is
 * all they need, and the screen standing on a table costs next to nothing.
 */
@Composable
private fun dialClock(busy: Boolean): State<Float> {
    val now = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(busy) {
        while (true) {
            withFrameMillis { now.floatValue = (it % CLOCK_MS).toFloat() }
            if (!busy) delay(TWINKLE_MS)
        }
    }
    return now
}

/** The needle's one run up and back over the ticks each time the projection is turned on, as a dash does with the key; still (0) otherwise. */
@Composable
private fun needleSweep(on: Boolean, moving: Boolean): State<Float> {
    val run = remember { Animatable(0f) }
    var wasOn by rememberSaveable { mutableStateOf(on) }
    LaunchedEffect(on) {
        val turnedOn = on && !wasOn
        wasOn = on
        if (!turnedOn || !moving) return@LaunchedEffect
        run.animateTo(1f, tween(NEEDLE_UP_MS, easing = FastOutSlowInEasing))
        run.animateTo(0f, tween(NEEDLE_DOWN_MS, easing = FastOutSlowInEasing))
    }
    return run.asState()
}

/** The night inside the rim: the sky drawn once for the size, the bright stars twinkling over it. */
@Composable
private fun Glass(clock: State<Float>?) {
    Box(
        Modifier.fillMaxSize().padding(GLASS_IN.dp).drawWithCache {
            val side = size.minDimension.toInt().coerceAtLeast(1)
            val sky = HanleSky.picture(side, side).asImageBitmap()
            val round = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset.Zero, size)) }
            val shade = Brush.radialGradient(0f to Color(0x99000000), .6f to Color(0x40000000), 1f to Color(0xB3000000))
            onDrawBehind {
                clipPath(round) {
                    drawImage(sky)
                    val ms = (clock?.value ?: 0f).toLong()
                    for (star in HanleSky.bright) drawCircle(Color(0xFFFFF4E8), star.r * 1.1.dp.toPx() * .7f, Offset(star.x * size.width, star.y * size.height), alpha = HanleSky.glow(star, ms))
                    drawRect(shade)
                }
            }
        },
    )
}

private fun DrawScope.rimRadius() = size.minDimension / 2 - RIM_W.dp.toPx()

private fun DrawScope.polar(degrees: Float, radius: Float): Offset {
    val a = degrees * PI / 180
    return Offset(center.x + radius * cos(a).toFloat(), center.y + radius * sin(a).toFloat())
}

/** One half of the rim, from its foot at [from] over [sweep] degrees: the track, then what [kind] puts on it ([full], 0 to 1, as it fills). */
private fun DrawScope.rim(from: Float, sweep: Float, kind: StatusKind, full: Float, ms: Float) {
    val r = rimRadius()
    val at = Offset(center.x - r, center.y - r)
    val box = Size(r * 2, r * 2)
    val stroke = Stroke(RIM_W.dp.toPx(), cap = StrokeCap.Round)
    drawArc(Track, from, sweep, false, at, box, style = stroke)
    if (full > 0f) drawArc(Lime, from, sweep * full, false, at, box, style = stroke)
    when (kind) {
        StatusKind.CONNECTING -> {
            val head = ms % RUNNER_MS / RUNNER_MS
            for (i in 0 until TAIL) {
                val p = head - i * TAIL_STEP
                if (p in 0f..1f) drawArc(Amber, from + sweep * p, sweep * .012f, false, at, box, alpha = 1f - i.toFloat() / TAIL, style = stroke)
            }
        }
        StatusKind.ERROR -> drawArc(Red, from, sweep, false, at, box, alpha = .62f + .38f * cos(2 * PI * ms / PULSE_MS).toFloat(), style = stroke)
        StatusKind.OK, StatusKind.IDLE -> Unit
    }
}

/** The ticks inside the rim, lit to the fuel (amber when it is low) or, while it runs, to the needle. */
private fun DrawScope.ticks(face: DialFace, needle: Float) {
    val outer = rimRadius() - 13.dp.toPx()
    val lit = if (needle > 0.01f) needle else face.fuel ?: 0f
    val ink = if (face.warn && needle <= 0.01f) Amber else Lime
    for (i in 0..TICKS) {
        val share = i.toFloat() / TICKS
        val long = i % 5 == 0
        val degrees = TICKS_FROM + TICKS_SWEEP * share
        drawLine(
            if (share <= lit && lit > 0f) ink else Color(0xFF574E46), polar(degrees, outer), polar(degrees, outer - (if (long) 11 else 6).dp.toPx()),
            strokeWidth = (if (long) 2.4f else 1.5f).dp.toPx(), cap = StrokeCap.Round,
        )
    }
}

private const val RIM_W = 7
private const val GLASS_IN = 13
private const val LEFT_FROM = 98f
private const val RIGHT_FROM = 82f
private const val SIDE = 167f
private const val TICKS = 50
private const val TICKS_FROM = 135f
private const val TICKS_SWEEP = 270f
private const val TAIL = 14
private const val TAIL_STEP = .018f
private const val FILL_MS = 1100
private const val NEEDLE_UP_MS = 720
private const val NEEDLE_DOWN_MS = 900

// Every period divides the clock's, so nothing jumps when it starts again.
private const val CLOCK_MS = 15_600
private const val TWINKLE_MS = 160L
private const val RUNNER_MS = 1_560f
private const val PULSE_MS = 2_600f
