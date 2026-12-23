package com.himalayan450.garage;

/**
 * Tells a crash from a pothole. All of these must come together: the bike was moving, a hard knock, the speed fell to nothing within seconds, the phone then
 * lay at another angle than before (or the knock was very hard), and nothing moved for ten seconds. A pothole keeps its speed; a pothole before a red light
 * keeps its angle. No Android in it, so it is tested on the JVM.
 */
public final class CrashDetector {
    public static final double G = 9.80665;
    static final double MOVING_KMH = 25, STOPPED_KMH = 6, TURNED_DEGREES = 35, VERY_HARD = 1.8, STILL = .9;
    static final long MOVING_WITHIN_MS = 8000, STOP_WITHIN_MS = 12000, STILL_FOR_MS = 10000, GIVE_UP_MS = 45000;

    private final double knock;
    private long movingAt = -1, speedAt = -1, knockAt = -1, stillFrom = -1;
    private double speed, before, peak;
    private boolean stopped;

    // The slow average is where gravity points; the one from before the knock is kept.
    private double gx, gy, gz, bx, by, bz, meanA, varA;
    private boolean started;
    private long lastT;

    /** The knock it wakes at, in g; a phone whose sensor ends below that wakes near the sensor's end. */
    public CrashDetector(double knockG, double sensorMaxMs2) {
        knock = Math.min(knockG * G, sensorMaxMs2 > 0 ? sensorMaxMs2 * .95 : Double.MAX_VALUE);
    }

    public double speedBefore() { return before; }

    public double peakG() { return peak / G; }

    /** Where it is: 0 nothing, 1 after a knock, 2 the bike has stopped too, 3 and nothing moves. */
    public int phase() { return knockAt < 0 ? 0 : stillFrom >= 0 ? 3 : stopped ? 2 : 1; }

    public void speed(long t, double kmh) {
        speed = kmh;
        speedAt = t;
        if (kmh >= MOVING_KMH) {
            movingAt = t;
            if (knockAt < 0) before = kmh;
        }
        if (knockAt >= 0) {
            if (kmh < STOPPED_KMH) stopped = true;
            else if (t - knockAt > STOP_WITHIN_MS || stopped && kmh > MOVING_KMH / 2) reset();
        }
    }

    /** One reading of the accelerometer, m/s²; true at the moment a crash is certain enough to ask the rider. */
    public boolean accel(long t, double x, double y, double z) {
        double a = Math.sqrt(x * x + y * y + z * z);
        if (!started) {
            started = true;
            gx = x; gy = y; gz = z;
            meanA = a;
            lastT = t;
            return false;
        }
        // A starved phone may give one reading a second: the averages still have to get there.
        double dt = Math.min(5, Math.max(0, (t - lastT) / 1000.0));
        lastT = t;
        if (a >= knock && movingAt >= 0 && t - movingAt <= MOVING_WITHIN_MS) {
            if (knockAt < 0) {
                bx = gx; by = gy; bz = gz;
                knockAt = t;
                stopped = false;
                peak = 0;
            }
            peak = Math.max(peak, a);
            stillFrom = -1;
        }
        double k = dt / (1.5 + dt);
        gx += (x - gx) * k; gy += (y - gy) * k; gz += (z - gz) * k;
        double kv = dt / (1 + dt);
        varA += ((a - meanA) * (a - meanA) - varA) * kv;
        meanA += (a - meanA) * kv;
        if (knockAt < 0) return false;
        if (t - knockAt > GIVE_UP_MS) {
            reset();
            return false;
        }
        // With no word from the GPS since the knock, the stillness has to say it.
        boolean halted = stopped || speedAt < knockAt && t - knockAt > STOP_WITHIN_MS;
        if (!halted || Math.sqrt(varA) > STILL) {
            stillFrom = -1;
            return false;
        }
        if (stillFrom < 0) stillFrom = t;
        if (t - stillFrom < STILL_FOR_MS) return false;
        boolean crash = angle() >= TURNED_DEGREES || peak >= knock * VERY_HARD;
        knockAt = -1;
        stillFrom = -1;
        movingAt = -1;
        return crash;
    }

    private double angle() {
        double n = Math.sqrt((gx * gx + gy * gy + gz * gz) * (bx * bx + by * by + bz * bz));
        return n == 0 ? 0 : Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, (gx * bx + gy * by + gz * bz) / n))));
    }

    private void reset() {
        knockAt = -1;
        stillFrom = -1;
        stopped = false;
    }
}
