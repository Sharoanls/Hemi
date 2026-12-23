package com.himalayan450.garage;

/**
 * Puts a sensor's readings on the phone's clock. A busy phone hands them over in bursts, many at the same moment; what counts is when each was measured. Phones do
 * not agree on what their sensors count from, so the distance between the two clocks is learnt: the smallest one seen is the one with the least waiting in it.
 */
final class SensorClock {
    private static final long DRIFT_MS = 5000;
    private long gap;
    private boolean known;

    /** When a reading stamped [stampNs] was measured, in the same clock as [nowMs]. */
    long at(long stampNs, long nowMs) {
        long g = nowMs - stampNs / 1_000_000;
        if (!known || g < gap || g > gap + DRIFT_MS) gap = g;
        known = true;
        return stampNs / 1_000_000 + gap;
    }
}
