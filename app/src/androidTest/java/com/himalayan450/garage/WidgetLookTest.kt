package com.himalayan450.garage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import com.reau.app.R
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/** The three home-screen widgets, inflated from their RemoteViews as a launcher does, with the bike's own range in them; each is kept as a PNG to be looked at. */
class WidgetLookTest {
    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun data() {
        val next = JSONObject().put("id", "nandi").put("name", "Nandi Hills").put("km", 57).put("lat", 13.37).put("lon", 77.68).put("url", "https://www.google.com/maps").put("img", "img/nandi.webp")
        val sum = JSONObject().put("v", 1).put("tank", 17).put("avg", 29.4).put("fuelLeft", 9.0).put("odo", 4231).put("price", 103.1).put("cpk", 3.52).put("trend", 1)
            .put("lastFill", JSONObject().put("l", 12.4).put("odo", 4100)).put("month", JSONObject().put("km", 214).put("spend", 1278).put("rides", 3).put("lab", WidgetData.monthLabel()))
            .put("lastRide", WidgetData.isoToday()).put("ladder", JSONObject().put("n", "Sportster S").put("pct", 34).put("ms", "3,769 km to go for the Sportster S rung"))
            .put("skills", JSONArray().put(JSONObject().put("id", "slow").put("n", "Walking-pace clutch control"))).put("next", next).put("dests", JSONArray().put(next))
        WidgetData.saveSum(context, sum)
        context.getSharedPreferences(WidgetData.P, Context.MODE_PRIVATE).edit().putLong("fill_ts", 0).commit()
        dash(System.currentTimeMillis() - 9 * 60_000L, low = false)
    }

    private fun dash(at: Long, low: Boolean) {
        File(context.filesDir, "hemi").mkdirs()
        File(context.filesDir, "hemi/dash.json").writeText(JSONObject().put("v", 1).put("link", "off").put("rangeKm", 312).put("rangeAt", at).put("lowFuel", low).toString())
    }

    private fun draw(views: RemoteViews, w: Int, h: Int, name: String): View {
        lateinit var out: View
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val d = context.resources.displayMetrics.density
            val box = FrameLayout(context)
            out = views.apply(context, box)
            box.addView(out, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            box.measure(View.MeasureSpec.makeMeasureSpec((w * d).toInt(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((h * d).toInt(), View.MeasureSpec.EXACTLY))
            box.layout(0, 0, box.measuredWidth, box.measuredHeight)
            val bitmap = Bitmap.createBitmap(box.width, box.height, Bitmap.Config.ARGB_8888)
            box.draw(Canvas(bitmap))
            File(context.filesDir, "face").apply { mkdirs() }.resolve("$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        return out
    }

    @Test
    fun theSmallWidgetShowsTheBikesOwnRange() {
        val view = draw(WidgetRender.small(context), 165, 165, "w_small")
        assertEquals("312", view.findViewById<TextView>(R.id.big).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.sub).text.toString(), "From the bike" in view.findViewById<TextView>(R.id.sub).text)
    }

    @Test
    fun anOldReadingOfTheBikeGivesWayToTheGaragesOwnGuess() {
        dash(System.currentTimeMillis() - 30 * 3_600_000L, low = false)
        val view = draw(WidgetRender.small(context), 165, 165, "w_small_old")
        assertEquals("265", view.findViewById<TextView>(R.id.big).text.toString())
    }

    @Test
    fun theMediumWidgetInflatesAndShowsItsNumbers() {
        val view = draw(WidgetRender.medium(context), 345, 165, "w_medium")
        assertEquals("29.4", view.findViewById<TextView>(R.id.kmpl).text.toString())
    }

    @Test
    fun theLargeWidgetInflatesWithItsPhotoAndNextRide() {
        val view = draw(WidgetRender.large(context, android.appwidget.AppWidgetManager.getInstance(context), 1), 345, 380, "w_large")
        assertEquals("Nandi Hills", view.findViewById<TextView>(R.id.photoName).text.toString())
        assertTrue(view.findViewById<android.widget.ImageView>(R.id.photo).drawable != null)
    }
}
