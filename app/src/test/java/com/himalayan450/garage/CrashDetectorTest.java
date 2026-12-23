package com.himalayan450.garage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Before;
import org.junit.Test;

/** Made-up rides, 50 readings a second: they pin the rules down, they do not stand in for a real fall. */
public class CrashDetectorTest {
    private static final double G = CrashDetector.G;
    private final Random n = new Random(7);
    private CrashDetector d;
    private long t;
    private boolean rang;

    @Before
    public void fresh() {
        d = new CrashDetector(6, 16 * G);
        t = 0;
        rang = false;
    }

    /** The phone upright (y) or on its side (x), with the shake of an engine and a road. */
    private void go(double seconds, double fromKmh, double toKmh, boolean side, double shake) {
        int k = (int) (seconds * 50);
        for (int i = 0; i < k; i++) {
            t += 20;
            if (i % 50 == 0) d.speed(t, fromKmh + (toKmh - fromKmh) * i / k);
            rang |= d.accel(t, (side ? G : 0) + n.nextGaussian() * shake, (side ? 0 : G) + n.nextGaussian() * shake, n.nextGaussian() * shake);
        }
    }

    private void knock(double g) {
        for (int i = 0; i < 4; i++) {
            t += 20;
            rang |= d.accel(t, g * G * .8, g * G * .6, 0);
        }
    }

    @Test
    public void aFallRings() {
        go(60, 60, 60, false, 2);
        knock(9);
        go(3, 30, 0, true, 3);
        go(9, 0, 0, true, .1);
        assertFalse("not before the rider has lain still", rang);
        go(10, 0, 0, true, .1);
        assertTrue(rang);
        assertEquals(60, d.speedBefore(), 1);
    }

    @Test
    public void aPotholeAtSpeedDoesNot() {
        go(30, 60, 60, false, 2);
        knock(8);
        go(60, 58, 62, false, 2);
        assertFalse(rang);
    }

    @Test
    public void aPotholeBeforeARedLightDoesNot() {
        go(30, 50, 50, false, 2);
        knock(8);
        go(6, 50, 0, false, 2);
        go(60, 0, 0, false, .3);
        assertFalse(rang);
    }

    @Test
    public void aPhoneDroppedWhileParkedDoesNot() {
        go(60, 0, 0, false, .1);
        knock(12);
        go(60, 0, 0, true, .05);
        assertFalse(rang);
    }

    @Test
    public void aBikeDroppedAtWalkingPaceDoesNot() {
        go(60, 12, 12, false, 1);
        knock(7);
        go(30, 0, 0, true, .1);
        assertFalse(rang);
    }

    @Test
    public void aRiderWhoGetsUpAndRidesOnIsLeftAlone() {
        go(30, 50, 50, false, 2);
        knock(9);
        go(4, 20, 0, true, 3);
        go(8, 0, 0, true, 2.5);
        go(40, 20, 50, false, 2);
        assertFalse(rang);
    }

    @Test
    public void aVeryHardKnockRingsAtAnyAngle() {
        go(30, 70, 70, false, 2);
        knock(13);
        go(2, 20, 0, false, 3);
        go(20, 0, 0, false, .1);
        assertTrue(rang);
    }

    @Test
    public void withoutGpsTheStillnessDecides() {
        go(30, 60, 60, false, 2);
        knock(9);
        for (int i = 0; i < 40 * 50; i++) {
            t += 20;
            rang |= d.accel(t, G, 0, 0);
        }
        assertTrue(rang);
    }

    /** A phone busy with the dash's video hands the sensor's readings over a second at a time. */
    @Test
    public void readingsInBurstsStillRing() {
        SensorClock c = new SensorClock();
        long base = 7_000_000L;
        for (int i = 0; i < 80 * 50 && !rang; i++) {
            long ms = i * 20L, now = (ms / 1000 + 1) * 1000 + 5;
            if (i % 50 == 0) d.speed(now, ms < 26000 ? 59 : 0);
            boolean knock = ms >= 25000 && ms < 25100;
            rang = d.accel(c.at((ms + base) * 1_000_000, now), knock ? 70 : ms < 25000 ? 0 : 9.6, knock ? 60 : ms < 25000 ? G : 1, 0);
        }
        assertTrue(rang);
    }

    /** The worst case: one reading in two seconds, and the knock among them. */
    @Test
    public void aStarvedSensorStillRings() {
        for (int s = 0; s <= 60 && !rang; s += 2) {
            d.speed(s * 1000L, s < 26 ? 59 : 0);
            rang = d.accel(s * 1000L + 10, s == 26 ? 70 : s < 26 ? 0 : 9.6, s == 26 ? 60 : s < 26 ? G : 1, 0);
        }
        assertTrue(rang);
    }

    @Test
    public void theSensorsClockKeepsTheSpacingOfItsReadings() {
        SensorClock c = new SensorClock();
        long a = c.at(1_000_000_000L, 5000), b = c.at(1_020_000_000L, 5000), e = c.at(2_000_000_000L, 5000);
        assertEquals(20, c.at(1_040_000_000L, 5000) - c.at(1_020_000_000L, 5000));
        assertTrue(a <= 5000 && b <= 5020 && e == 5000);
        assertEquals("a clock that was set again is learnt again", 90000, c.at(3_000_000_000L, 90000));
    }
}
