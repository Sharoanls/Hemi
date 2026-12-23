package com.himalayan450.garage;

/** Distances and directions on the ground. */
public final class Geo {
    private Geo() { }

    /** Metres between two points. */
    public static double metres(double la1, double lo1, double la2, double lo2) {
        double p1 = Math.toRadians(la1), p2 = Math.toRadians(la2), dp = p2 - p1, dl = Math.toRadians(lo2 - lo1);
        double a = Math.sin(dp / 2) * Math.sin(dp / 2) + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 12742000 * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    /** The direction from the first point to the second, 0 to 360 clockwise from north. */
    public static double bearing(double la1, double lo1, double la2, double lo2) {
        double p1 = Math.toRadians(la1), p2 = Math.toRadians(la2), dl = Math.toRadians(lo2 - lo1);
        double d = Math.toDegrees(Math.atan2(Math.sin(dl) * Math.cos(p2), Math.cos(p1) * Math.sin(p2) - Math.sin(p1) * Math.cos(p2) * Math.cos(dl)));
        return (d + 360) % 360;
    }
}
