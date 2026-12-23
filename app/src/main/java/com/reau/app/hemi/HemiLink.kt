package com.reau.app.hemi

import android.content.Context
import android.content.Intent
import android.util.AtomicFile
import androidx.core.content.edit
import com.reau.app.aa.AaLinkState
import com.reau.app.dash.DashConfig
import com.reau.app.dash.DashReadings
import com.reau.app.dash.DashReport
import com.reau.app.data.RideDiagnostics
import com.reau.app.service.DashLink
import com.reau.app.service.Phase
import com.reau.app.service.Projection
import com.reau.app.service.ProjectionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

/**
 * What joins the two halves of Hemi. The projection's process writes `hemi/dash.json` (the range, the low-fuel light, where the link stands and the
 * rides the dash was connected for) and tells the garage's process with a broadcast; the garage writes `hemi/garage.json` (the next ride, the average, the
 * dream ladder), which the main screen and the dash's waiting face read. It only listens to what REau already knows: nothing is asked of the dash, and
 * a failure here is one line in the log, never a projection that stops.
 */
object HemiLink {
    /** The garage's side, as the main screen and the waiting face show it. */
    data class Garage(
        val avgKmpl: Double? = null,
        val tankL: Double = 17.0,
        val fuelLeftL: Double? = null,
        val nextId: String = "",
        val nextName: String = "",
        val nextKm: Int = 0,
        val nextUrl: String = "",
        val nextImage: String = "",
        val ladderName: String = "",
        val ladderPct: Int = 0,
        /** The rider wants every ride with the dash recorded. */
        val autoRecord: Boolean = true,
    ) {
        /** The garage's own guess of the range, from the last fill-up and the average. */
        val estimatedRangeKm: Int? get() = if (avgKmpl == null || fuelLeftL == null) null else (avgKmpl * fuelLeftL).roundToInt()
        val fullRangeKm: Int? get() = avgKmpl?.let { (it * tankL).toInt() }?.takeIf { it > 0 }
    }

    private const val DIR = "hemi"
    private const val DASH_FILE = "dash.json"
    private const val GARAGE_FILE = "garage.json"
    private const val PREFS = "hemi"
    private const val KEY_FACE = "face_on_dash"
    private const val SYNC_RECEIVER = "com.himalayan450.garage.DashSync"
    private const val RIDE_SERVICE = "com.himalayan450.garage.RideService"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val garageState = MutableStateFlow(Garage())
    val garage: StateFlow<Garage> get() = garageState

    private var spans = emptyList<RideSpan>()
    private var saved: DashFacts? = null
    private var told: DashFacts? = null
    private var savedAtMs = 0L
    private var wasOn: Boolean? = null

    /** Called once, by the projection's process as it starts. */
    fun start(context: Context) {
        val app = context.applicationContext
        HanleFace.enabled = faceOn(app)
        scope.launch {
            runCatching { HanleInk.load(app) }.onFailure { RideDiagnostics.log("hemi", "the fonts of the waiting face did not load: $it") }
            runCatching { DashConfig.VIDEO_FRAME.let { HanleSky.kept(it.width, it.height) } }
            runCatching { readSpans(app) }
            refresh(app)
            combine(DashReadings.all, ProjectionService.projection) { readings, projection -> factsOf(readings, projection) }
                .collect { facts -> runCatching { took(app, facts) }.onFailure { RideDiagnostics.log("hemi", "the garage was not told: $it") } }
        }
    }

    /** Reads what the garage wrote last; the main screen asks at each return to it. */
    fun refreshGarage(context: Context) {
        val app = context.applicationContext
        scope.launch { refresh(app) }
    }

    fun faceOn(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_FACE, true)

    fun setFaceOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_FACE, on) }
        HanleFace.enabled = on
    }

    private fun factsOf(readings: Map<String, com.reau.app.dash.DashReading>, p: Projection): DashFacts {
        val range = readings["0C07"]
        return DashFacts(
            link = linkWord(p),
            androidAuto = if (p.phase == Phase.STOPPED) "off" else if (p.androidAuto == AaLinkState.ACTIVE) "ready" else "connecting",
            rangeKm = DashReport.rangeKm(range?.hex),
            rangeAtMs = range?.atMs ?: 0L,
            lowFuel = DashReport.lowFuel(readings["0C05"]?.hex),
        )
    }

    private fun linkWord(p: Projection): String = when {
        p.phase == Phase.STOPPED -> "off"
        p.dash == DashLink.READY -> "ready"
        p.dash == DashLink.TAKEN || p.dash == DashLink.NAME_NEEDED -> "problem"
        p.dash == DashLink.OFF -> "off"
        else -> "connecting"
    }

    private fun took(app: Context, facts: DashFacts) {
        HanleFace.rangeKm = facts.rangeKm
        HanleFace.lowFuel = facts.lowFuel == true
        recordWith(app, facts)
        val now = System.currentTimeMillis()
        // The last moment of a ride is the one the link leaves "ready" at, so a leaving link is seen once more.
        if (facts.link == "ready" || saved?.link == "ready") spans = RideSpans.seen(spans, now)
        if (!DashFactsPace.save(saved, facts, now - savedAtMs)) return
        write(app, facts)
        saved = facts
        savedAtMs = now
        if (!DashFactsPace.tell(told, facts)) return
        told = facts
        app.sendBroadcast(Intent().setClassName(app.packageName, SYNC_RECEIVER))
    }

    /** The ride's recording starts as the projection is turned on, while the app is in front, and ends with it. */
    private fun recordWith(app: Context, facts: DashFacts) {
        val on = facts.androidAuto != "off"
        if (on == wasOn) return
        val first = wasOn == null
        wasOn = on
        if (on && garageState.value.autoRecord && app.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            val start = Intent("com.himalayan450.garage.RIDE_START").setClassName(app.packageName, RIDE_SERVICE).putExtra("auto", true)
            // Android refuses it from the background: the ride is then only timed, as before.
            runCatching { app.startForegroundService(start) }.onFailure { RideDiagnostics.log("hemi", "the ride is not recorded: ${it.javaClass.simpleName}") }
        } else if (!on && !first) {
            app.sendBroadcast(Intent().setClassName(app.packageName, SYNC_RECEIVER).putExtra("off", true))
        }
    }

    private fun write(app: Context, facts: DashFacts) {
        val rides = JSONArray()
        for (span in spans) rides.put(JSONObject().put("start", span.startMs).put("last", span.lastMs))
        val json = JSONObject().put("v", 1).put("ts", System.currentTimeMillis()).put("link", facts.link).put("aa", facts.androidAuto)
            .put("rangeKm", facts.rangeKm ?: JSONObject.NULL).put("rangeAt", facts.rangeAtMs).put("lowFuel", facts.lowFuel ?: JSONObject.NULL)
            .put("rides", rides)
        val file = AtomicFile(file(app, DASH_FILE))
        val out = file.startWrite()
        try {
            out.write(json.toString().toByteArray())
            file.finishWrite(out)
        } catch (e: java.io.IOException) {
            file.failWrite(out)
            throw e
        }
    }

    private fun readSpans(app: Context) {
        val rides = readJson(app, DASH_FILE)?.optJSONArray("rides") ?: return
        spans = (0 until rides.length()).mapNotNull { rides.optJSONObject(it) }.map { RideSpan(it.optLong("start"), it.optLong("last")) }
            .filter { it.startMs > 0 && it.lastMs >= it.startMs }
    }

    private fun refresh(app: Context) {
        val read = runCatching { readJson(app, GARAGE_FILE)?.let(::garageOf) }.getOrNull() ?: return
        garageState.value = read
        HanleFace.nextName = read.nextName
        HanleFace.nextKm = read.nextKm
    }

    private fun garageOf(o: JSONObject): Garage {
        val next = o.optJSONObject("next")
        val ladder = o.optJSONObject("ladder")
        return Garage(
            avgKmpl = o.optDouble("avg").takeIf { it > 0 },
            tankL = o.optDouble("tank", 17.0),
            fuelLeftL = o.optDouble("fuelLeft").takeIf { it >= 0 },
            nextId = next?.optString("id").orEmpty(),
            nextName = next?.optString("name").orEmpty(),
            nextKm = next?.optInt("km") ?: 0,
            // Only a web address is ever opened from here.
            nextUrl = next?.optString("url").orEmpty().takeIf { it.startsWith("https://") }.orEmpty(),
            nextImage = next?.optString("img").orEmpty().takeIf { IMAGE.matches(it) }.orEmpty(),
            ladderName = ladder?.optString("n").orEmpty(),
            ladderPct = (ladder?.optInt("pct") ?: 0).coerceIn(0, 100),
            autoRecord = o.optBoolean("autoRec", true),
        )
    }

    private fun readJson(app: Context, name: String): JSONObject? {
        val file = file(app, name)
        return if (file.isFile) JSONObject(String(AtomicFile(file).readFully())) else null
    }

    private fun file(app: Context, name: String): File = File(File(app.filesDir, DIR).apply { mkdirs() }, name)

    private val IMAGE = Regex("img/[a-z0-9_]+\\.webp")
}
