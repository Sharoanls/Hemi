package com.reau.app.hemi

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.reau.app.R
import com.reau.app.video.DashGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** The colours and the fonts of what Hemi draws by hand (the dash's waiting face and the main screen's dial). */
object HanleInk {
    const val LIME = 0xFFFF6B00.toInt()
    const val INK = 0xFFF7F3EE.toInt()
    const val MUTE = 0xFFB3AAA1.toInt()
    const val AMBER = 0xFFFFC53D.toInt()

    @Volatile var black: Typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        private set

    @Volatile var text: Typeface = Typeface.DEFAULT_BOLD
        private set

    /** The app's own fonts, for a canvas; until they are here (or if they fail) the phone's stand in. */
    fun load(context: Context) {
        ResourcesCompat.getFont(context, R.font.big_shoulders_900)?.let { black = it }
        ResourcesCompat.getFont(context, R.font.geist_600)?.let { text = it }
    }
}

/** First light over Hanle: stars, two ridges and the sun still behind them. One picture, always the same stars, drawn once for a size. */
object HanleSky {
    /** A star that twinkles, in shares of the picture's size. */
    data class Star(val x: Float, val y: Float, val r: Float, val phase: Float)

    private const val SEED = 450
    private const val FAINT = 120
    private const val BRIGHT = 26

    /** The stars drawn over the picture at each frame, to twinkle; the faint ones are in the picture itself. */
    val bright: List<Star> = Random(SEED).let { r -> List(BRIGHT) { Star(r.nextFloat(), r.nextFloat() * 0.48f, 0.8f + r.nextFloat() * 1.3f, r.nextFloat()) } }

    private val FAR = floatArrayOf(0f, .80f, .10f, .72f, .20f, .77f, .33f, .60f, .42f, .69f, .52f, .63f, .63f, .74f, .76f, .62f, .87f, .73f, 1f, .66f)
    private val NEAR = floatArrayOf(0f, .93f, .14f, .84f, .27f, .90f, .41f, .78f, .55f, .89f, .70f, .81f, .84f, .91f, 1f, .83f)

    @Volatile private var kept: Bitmap? = null

    /** [picture], kept from one ask to the next: made beforehand ([HemiLink.start]), so the dash's first frame never waits for it. */
    fun kept(w: Int, h: Int): Bitmap = kept?.takeIf { it.width == w && it.height == h } ?: picture(w, h).also { kept = it }

    /** The night at [w]x[h] pixels, opaque. */
    fun picture(w: Int, h: Int): Bitmap {
        val bitmap = createBitmap(w, h)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xFF000000.toInt(), 0xFF0A0300.toInt(), 0xFF3A1400.toInt(), 0xFFB34A00.toInt(), 0xFFFF8A2B.toInt()), floatArrayOf(0f, .36f, .56f, .70f, .84f), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        // The sun is not up yet: only the place it will come from is brighter.
        paint.shader = RadialGradient(w * .47f, h * .76f, w * .42f, intArrayOf(0xB3FFC27A.toInt(), 0x00FF6B00), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        val unit = min(w, h) / 300f
        val r = Random(SEED + 1)
        repeat(FAINT) {
            paint.color = Color.argb(40 + r.nextInt(110), 255, 240, 224)
            canvas.drawCircle(r.nextFloat() * w, r.nextFloat() * h * .5f, (0.4f + r.nextFloat() * .6f) * unit, paint)
        }
        ridge(canvas, FAR, w, h, 0xFF2A0F02.toInt(), 0x66FFB066)
        ridge(canvas, NEAR, w, h, 0xFF000000.toInt(), 0x33FF6B00)
        return bitmap
    }

    private fun ridge(canvas: Canvas, points: FloatArray, w: Int, h: Int, fill: Int, edge: Int) {
        val line = Path()
        for (i in points.indices step 2) if (i == 0) line.moveTo(points[0] * w, points[1] * h) else line.lineTo(points[i] * w, points[i + 1] * h)
        val body = Path(line).apply {
            lineTo(w.toFloat(), h.toFloat())
            lineTo(0f, h.toFloat())
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill }
        canvas.drawPath(body, paint)
        paint.color = edge
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = min(w, h) / 260f
        paint.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(line, paint)
    }

    /** The twinkle of [star] at [ms], from 0.15 to 1. */
    fun glow(star: Star, ms: Long): Float = .575f + .425f * sin(2 * PI * (ms / 2600.0 + star.phase)).toFloat()
}

/**
 * What the bike's dash shows while Android Auto has not sent its first picture: the night over the ridges, a dial that sweeps once and then looks around, the
 * next ride and the range. REau sends black there. It is drawn on the frames that were going out anyway (the compositor's repeats, four a second), so neither
 * the pace nor the dash's protocol changes, and it goes for good with Android Auto's first picture.
 */
class HanleFace(private val w: Int, private val h: Int) {
    private val sky = HanleSky.kept(w, h)
    private val bitmap = createBitmap(w, h)
    private val canvas = Canvas(bitmap)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // The dash's glass is a circle; the picture is its top 300 rows of 526, whatever the area's exact size.
    private val cx = DashGlass.CENTER_X.toFloat()
    private val cy = DashGlass.CENTER_Y.toFloat()
    private val ring = RectF(cx - RING, cy - RING, cx + RING, cy + RING)

    /** The face [ms] after it came on; the bitmap is one, written over at each call. */
    fun draw(ms: Long): Bitmap {
        canvas.drawBitmap(sky, 0f, 0f, null)
        paint.style = Paint.Style.FILL
        for (star in HanleSky.bright) {
            paint.color = Color.argb((HanleSky.glow(star, ms) * 255).toInt(), 255, 244, 232)
            canvas.drawCircle(star.x * w, star.y * h, star.r, paint)
        }
        dial(ms)
        words(ms)
        return bitmap
    }

    private fun dial(ms: Long) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 9f
        paint.color = 0xFF241F1B.toInt()
        canvas.drawArc(ring, FROM, SWEEP, false, paint)
        paint.color = HanleInk.LIME
        val (at, length) = sweep(ms)
        canvas.drawArc(ring, FROM + SWEEP * at, SWEEP * length, false, paint)
        paint.strokeWidth = 2.5f
        for (i in 0..TICKS) {
            val a = (FROM + SWEEP * i / TICKS) * PI / 180
            val inner = if (i % 5 == 0) RING - 24f else RING - 18f
            paint.color = if (i.toFloat() / TICKS in at..(at + length)) HanleInk.LIME else 0xFF574E46.toInt()
            canvas.drawLine(cx + inner * cos(a).toFloat(), cy + inner * sin(a).toFloat(), cx + (RING - 12f) * cos(a).toFloat(), cy + (RING - 12f) * sin(a).toFloat(), paint)
        }
    }

    private fun words(ms: Long) {
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = HanleInk.black
        val shown = (ms / WORDS_MS.toFloat()).coerceIn(0f, 1f)
        paint.textSize = 118f
        paint.color = HanleInk.INK
        paint.alpha = (255 * shown).toInt()
        canvas.drawText("HEMI", cx, 158f, paint)
        paint.typeface = HanleInk.text
        paint.textSize = 25f
        paint.color = HanleInk.INK
        paint.alpha = (255 * shown).toInt()
        val next = nextName
        canvas.drawText(fit(if (next.isEmpty()) "Himalayan 450" else "$next  ·  $nextKm km"), cx, 194f, paint)
        val range = rangeKm ?: return
        paint.color = if (lowFuel) HanleInk.AMBER else HanleInk.LIME
        paint.alpha = (255 * shown).toInt()
        canvas.drawText("Range $range km", cx, 226f, paint)
    }

    /** A name too long for the glass loses its end. */
    private fun fit(text: String): String {
        if (paint.measureText(text) <= TEXT_W) return text
        var end = text.length
        while (end > 1 && paint.measureText(text, 0, end) > TEXT_W - 20f) end--
        return text.take(end).trimEnd() + "…"
    }

    companion object {
        private const val RING = 244f
        private const val FROM = 186f
        private const val SWEEP = 168f
        private const val TICKS = 40
        private const val TEXT_W = 400f
        private const val WORDS_MS = 700L

        /** The needle's one run over the dial as the face comes on, and what it does after: a short arc that goes and comes back. */
        const val RUN_MS = 1500L
        private const val LOOK_MS = 5200L
        private const val LOOK_ARC = .16f

        /** The rider's switch on the main screen. */
        @Volatile var enabled = true

        // What it says, given by HemiLink; read at each frame.
        @Volatile var nextName = ""
        @Volatile var nextKm = 0
        @Volatile var rangeKm: Int? = null
        @Volatile var lowFuel = false

        /** Where the lit arc begins and how long it is, in shares of the dial, [ms] after the face came on. */
        fun sweep(ms: Long): Pair<Float, Float> {
            if (ms < RUN_MS) {
                val t = ms.toFloat() / RUN_MS
                return 0f to sin(t * PI).toFloat().coerceAtLeast(0.001f)
            }
            val t = ((ms - RUN_MS) % LOOK_MS).toFloat() / LOOK_MS
            val at = (.5 - .5 * cos(2 * PI * t)).toFloat()
            return at * (1 - LOOK_ARC) to LOOK_ARC
        }
    }
}
