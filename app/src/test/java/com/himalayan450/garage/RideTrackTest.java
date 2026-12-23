package com.himalayan450.garage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Test;

public class RideTrackTest {
    private static final double M = 1 / 111195.0;

    /** Rides north at a steady speed with a fix each second. */
    private static long north(RideTrack r, long t, double[] la, double ms, int seconds) {
        for (int i = 0; i < seconds; i++) {
            t += 1000;
            la[0] += ms * M;
            r.add(t, la[0], 77.6, 900, 5, ms);
        }
        return t;
    }

    @Test
    public void aSteadyHourIsMeasuredWithinHalfAPercent() {
        RideTrack r = new RideTrack(0);
        double[] la = {13};
        north(r, 0, la, 20, 3600);
        assertEquals(72000, r.metres, 360);
        assertEquals(72, r.topKmh, .5);
        assertEquals(3599000, r.movingMs, 2000);
        assertEquals(0, r.heading, 1);
    }

    @Test
    public void standingStillGathersNothing() {
        RideTrack r = new RideTrack(0);
        Random n = new Random(4);
        for (int i = 1; i <= 1800; i++) r.add(i * 1000L, 13 + n.nextGaussian() * 4 * M, 77.6 + n.nextGaussian() * 4 * M, 900, 8, Math.abs(n.nextGaussian()) * .3);
        assertTrue("wandered " + r.metres, r.metres < 60);
        assertTrue(r.movingMs < 60000);
        assertEquals(0, r.kmh, .01);
    }

    @Test
    public void oneWildFixIsLeftOut() {
        RideTrack r = new RideTrack(0);
        double[] la = {13};
        long t = north(r, 0, la, 15, 60);
        double before = r.metres;
        assertFalse(r.add(t + 1000, la[0] + .5, 77.6, 900, 5, 15));
        north(r, t + 1000, la, 15, 10);
        assertEquals(before + 165, r.metres, 20);
        assertTrue(r.topKmh < 60);
    }

    @Test
    public void afterALongTunnelTheRideGoesOn() {
        RideTrack r = new RideTrack(0);
        double[] la = {13};
        long t = north(r, 0, la, 15, 60);
        la[0] += 3000 * M;
        t = north(r, t + 200000, la, 15, 5);
        assertEquals(60 * 15 - 15 + 3000 + 75, r.metres, 40);
        assertTrue(t > 0);
    }

    @Test
    public void aWeakFixIsRefusedAndTimeNeverRunsBack() {
        RideTrack r = new RideTrack(0);
        assertFalse(r.add(1000, 13, 77.6, 900, 120, 10));
        assertFalse(r.any);
        assertTrue(r.add(2000, 13, 77.6, 900, 5, 10));
        assertFalse(r.add(1500, 13.001, 77.6, 900, 5, 10));
    }

    @Test
    public void aRideCutShortKeepsItsTotals() {
        RideTrack r = new RideTrack(0);
        r.resume(12000, 900000, 88, 1400);
        double[] la = {13};
        north(r, 0, la, 10, 61);
        assertEquals(12600, r.metres, 30);
        assertEquals(88, r.topKmh, 0);
        assertEquals(1400, r.highest, 0);
    }
}
