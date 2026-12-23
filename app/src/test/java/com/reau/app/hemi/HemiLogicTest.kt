package com.reau.app.hemi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What joins the dash and the garage: which stretches of connection are one ride, and when the garage's file and the widgets are worth a write. */
class HemiLogicTest {
    private val min = 60_000L

    @Test
    fun `a dash seen again within half an hour is the same ride, later it is another`() {
        var spans = RideSpans.seen(emptyList(), 1_000)
        spans = RideSpans.seen(spans, 1_000 + 20 * min)
        spans = RideSpans.seen(spans, 1_000 + 50 * min)
        assertEquals(listOf(RideSpan(1_000, 1_000 + 50 * min)), spans)
        spans = RideSpans.seen(spans, 1_000 + 81 * min)
        assertEquals(2, spans.size)
        assertEquals(RideSpan(1_000 + 81 * min, 1_000 + 81 * min), spans.last())
    }

    @Test
    fun `a clock that went back never makes a ride that ends before it began`() {
        val spans = RideSpans.seen(listOf(RideSpan(100 * min, 120 * min)), 90 * min)
        assertTrue(spans.all { it.lastMs >= it.startMs })
        assertEquals(2, spans.size)
    }

    @Test
    fun `only the last rides are kept`() {
        var spans = emptyList<RideSpan>()
        for (i in 0 until 25) spans = RideSpans.seen(spans, i * 60 * min)
        assertEquals(RideSpans.KEEP, spans.size)
        assertEquals(24 * 60 * min, spans.last().startMs)
    }

    @Test
    fun `the file is written at once when the link or the low fuel light changes, and once a minute while connected`() {
        val ready = DashFacts(link = "ready", rangeKm = 200)
        assertTrue(DashFactsPace.save(null, ready, 0))
        assertFalse(DashFactsPace.save(ready, ready.copy(rangeKm = 199), 5_000))
        assertTrue(DashFactsPace.save(ready, ready.copy(rangeKm = 199), 60_000))
        assertTrue(DashFactsPace.save(ready, ready.copy(lowFuel = true), 5_000))
        assertTrue(DashFactsPace.save(ready, ready.copy(link = "off"), 5_000))
        // Off and with nothing new there is nothing to write, however long it has been.
        val off = ready.copy(link = "off")
        assertFalse(DashFactsPace.save(off, off, 10 * 60_000))
    }

    @Test
    fun `the widgets are told of each five kilometres, not of every reading`() {
        val at200 = DashFacts(link = "ready", rangeKm = 200)
        assertFalse(DashFactsPace.tell(at200, at200.copy(rangeKm = 197)))
        assertTrue(DashFactsPace.tell(at200, at200.copy(rangeKm = 195)))
        assertTrue(DashFactsPace.tell(at200, at200.copy(rangeKm = 460)))
        assertTrue(DashFactsPace.tell(at200, at200.copy(link = "off")))
        assertFalse(DashFactsPace.tell(null, DashFacts()))
    }

    @Test
    fun `the waiting face's lit arc never leaves the dial, and runs up and back once first`() {
        for (ms in 0L..30_000L step 37) {
            val (at, length) = HanleFace.sweep(ms)
            assertTrue("$ms: $at", at >= 0f && length > 0f && at + length <= 1.0001f)
        }
        assertTrue(HanleFace.sweep(HanleFace.RUN_MS / 2).second > .99f)
        assertTrue(HanleFace.sweep(HanleFace.RUN_MS - 5).second < .05f)
    }

    @Test
    fun `the garage's guess of the range needs both the fuel left and the average`() {
        assertEquals(null, HemiLink.Garage(avgKmpl = 28.0).estimatedRangeKm)
        assertEquals(280, HemiLink.Garage(avgKmpl = 28.0, fuelLeftL = 10.0).estimatedRangeKm)
        assertEquals(476, HemiLink.Garage(avgKmpl = 28.0).fullRangeKm)
    }
}
