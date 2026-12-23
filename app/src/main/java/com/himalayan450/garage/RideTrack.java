package com.himalayan450.garage;

/**
 * Turns GPS fixes into a ride: distance, time on the move, top speed and highest point. A bike standing still does not gather metres from a GPS that wanders,
 * and a single wild fix is left out. No Android in it, so it is tested on the JVM.
 */
public final class RideTrack {
    static final double MAX_ACCURACY_M = 40, MIN_SPEED = 1.2, MAX_SPEED = 75, STORE_EVERY_M = 12;
    static final long LONG_GAP_MS = 15000;

    public long startMs, lastMs, movingMs;
    public double metres, topKmh, lat, lon, alt = Double.NaN, highest = Double.NaN, kmh, heading, accuracy;
    public boolean any;

    private double anchorLa, anchorLo, storedLa, storedLo, altMean = Double.NaN;
    private long anchorMs;
    private int altCount, wild;

    public RideTrack(long startMs) {
        this.startMs = startMs;
        this.lastMs = startMs;
    }

    /** Puts back the totals of a ride that Android cut short. */
    void resume(double metres, long movingMs, double topKmh, double highest) {
        this.metres = metres;
        this.movingMs = movingMs;
        this.topKmh = topKmh;
        this.highest = highest;
    }

    /** Takes a fix; true when it is worth a point of the track. Speed in m/s and height in metres may be NaN. */
    public boolean add(long t, double la, double lo, double height, double acc, double speed) {
        if (!(acc <= MAX_ACCURACY_M) || t <= anchorMs) return false;
        accuracy = acc;
        if (!any) {
            any = true;
            anchor(t, la, lo);
            storedLa = la;
            storedLo = lo;
            height(height);
            return true;
        }
        long dt = t - anchorMs;
        double d = Geo.metres(anchorLa, anchorLo, la, lo);
        if (d / (dt / 1000.0) > MAX_SPEED) {
            // One jump is a bad fix. Several in a row mean the old point was the bad one: go on from here, with no distance for the jump.
            if (++wild < 3) return false;
            wild = 0;
            anchor(t, la, lo);
            return false;
        }
        wild = 0;
        height(height);
        boolean known = !Double.isNaN(speed);
        boolean moving = known ? speed >= MIN_SPEED && d > 1 : d > Math.max(12, acc);
        // A bike that crept further than the GPS could be wrong by has moved, whatever the speed says.
        if (!moving && d > Math.max(25, acc * 1.5)) moving = true;
        kmh = known ? (speed >= MIN_SPEED ? speed * 3.6 : 0) : moving ? d / dt * 3600 : 0;
        lastMs = t;
        if (!moving) {
            lat = la;
            lon = lo;
            if (dt > LONG_GAP_MS) anchorMs = t;
            return false;
        }
        metres += d;
        movingMs += dt <= LONG_GAP_MS || d / (dt / 1000.0) > 2 ? dt : 0;
        if (d > 3) heading = Geo.bearing(anchorLa, anchorLo, la, lo);
        if (kmh > topKmh) topKmh = kmh;
        anchor(t, la, lo);
        if (Geo.metres(storedLa, storedLo, la, lo) < STORE_EVERY_M) return false;
        storedLa = la;
        storedLo = lo;
        return true;
    }

    private void anchor(long t, double la, double lo) {
        anchorMs = t;
        anchorLa = la;
        anchorLo = lo;
        lat = la;
        lon = lo;
        lastMs = t;
    }

    private void height(double h) {
        if (Double.isNaN(h)) return;
        altMean = Double.isNaN(altMean) ? h : altMean + (h - altMean) * .15;
        alt = altMean;
        // The first heights of a GPS that has just woken are the worst ones.
        if (++altCount > 8 && (Double.isNaN(highest) || altMean > highest)) highest = altMean;
    }
}
