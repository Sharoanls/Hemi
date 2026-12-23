package com.reau.app.hemi

/** A stretch of time the bike's dash was connected: from [startMs] to the last time it was seen, [lastMs] (wall clock). */
data class RideSpan(val startMs: Long, val lastMs: Long)

/**
 * The rides as the dash's connection tells them. A dash that comes back within [JOIN_MS] is the same ride (a fuel stop, a tunnel, a restart of the app);
 * the garage offers the long enough ones to be logged. No Android in it: tested on the JVM.
 */
object RideSpans {
    const val JOIN_MS = 30 * 60_000L
    const val KEEP = 10

    /** [spans] after the dash was seen ready at [nowMs]: the last one goes on, or a new one begins. */
    fun seen(spans: List<RideSpan>, nowMs: Long): List<RideSpan> {
        val last = spans.lastOrNull()
        // A clock that went back (a change of time zone does not do it, a correction may) starts a new one instead of making a negative ride.
        val same = last != null && nowMs >= last.lastMs && nowMs - last.lastMs <= JOIN_MS
        val next = if (same) spans.dropLast(1) + last!!.copy(lastMs = nowMs) else spans + RideSpan(nowMs, nowMs)
        return next.takeLast(KEEP)
    }
}

/** What the bike's dash last said and where the link stands, as the garage reads it. */
data class DashFacts(
    val link: String = "off",
    val androidAuto: String = "off",
    val rangeKm: Int? = null,
    val rangeAtMs: Long = 0L,
    val lowFuel: Boolean? = null,
)

/** When [DashFacts] are worth writing to the file and telling the widgets: the dash speaks every few seconds, the garage does not need that. */
object DashFactsPace {
    const val SAVE_EVERY_MS = 60_000L
    const val TELL_KM = 5

    fun save(before: DashFacts?, now: DashFacts, sinceSaveMs: Long): Boolean =
        before == null || before.link != now.link || before.androidAuto != now.androidAuto || before.lowFuel != now.lowFuel ||
            before.rangeKm == null != (now.rangeKm == null) || (sinceSaveMs >= SAVE_EVERY_MS && (now.link == "ready" || before != now))

    /** The widgets are drawn again when the bike connects or leaves, when the low-fuel light changes, and each [TELL_KM] of range. */
    fun tell(before: DashFacts?, now: DashFacts): Boolean {
        if (before == null) return now.rangeKm != null
        if ((before.link == "ready") != (now.link == "ready") || before.lowFuel != now.lowFuel) return true
        val was = before.rangeKm ?: return now.rangeKm != null
        val km = now.rangeKm ?: return false
        return kotlin.math.abs(was - km) >= TELL_KM
    }
}
