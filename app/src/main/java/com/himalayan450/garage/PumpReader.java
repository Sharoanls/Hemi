package com.himalayan450.garage;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reads the text of a photo on the phone, with PaddleOCR's two small models (Apache-2.0): one finds the lines, the other reads each. No photo leaves the phone.
 * It works on plain pixels, so it is tested on the JVM with the same models.
 */
public final class PumpReader implements AutoCloseable {
    /** A picture as 0xRRGGBB pixels. */
    public static final class Pic {
        public final int[] px;
        public final int w, h;

        public Pic(int[] px, int w, int h) {
            this.px = px;
            this.w = w;
            this.h = h;
        }
    }

    /** A line of text, how sure the model is, and where it stands. */
    public static final class Line {
        public final String text;
        public final float sure;
        public final int x0, y0, x1, y1;

        Line(String text, float sure, int x0, int y0, int x1, int y1) {
            this.text = text;
            this.sure = sure;
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
        }
    }

    static final int SIDE = 960, HIGH = 48, MOST_LINES = 60;
    private static final float[] MEAN = {.485f, .456f, .406f}, STD = {.229f, .224f, .225f};
    private final OrtEnvironment env = OrtEnvironment.getEnvironment();
    private final OrtSession det, rec;
    private final String chars;

    public PumpReader(byte[] detModel, byte[] recModel, String chars) throws OrtException {
        try (OrtSession.SessionOptions o = new OrtSession.SessionOptions()) {
            o.setIntraOpNumThreads(Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1)));
            det = env.createSession(detModel, o);
            rec = env.createSession(recModel, o);
        }
        this.chars = chars + " ";
    }

    public List<Line> read(Pic p) throws OrtException {
        double k = Math.min(1, (double) SIDE / Math.max(p.w, p.h));
        int w = Math.max(32, (int) Math.round(p.w * k / 32) * 32), h = Math.max(32, (int) Math.round(p.h * k / 32) * 32);
        float[] in = scaled(p, 0, 0, p.w, p.h, w, h, true);
        float[] map;
        try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(in), new long[]{1, 3, h, w}); OrtSession.Result r = det.run(Collections.singletonMap("x", t))) {
            map = new float[w * h];
            ((OnnxTensor) r.get(0)).getFloatBuffer().get(map);
        }
        List<Line> out = new ArrayList<>();
        for (int[] b : boxes(map, w, h)) {
            int x0 = (int) ((long) b[0] * p.w / w), y0 = (int) ((long) b[1] * p.h / h), x1 = (int) Math.min(p.w, Math.ceil(b[2] * (double) p.w / w)), y1 = (int) Math.min(p.h, Math.ceil(b[3] * (double) p.h / h));
            int bw = x1 - x0, bh = y1 - y0;
            if (bw < 6 || bh < 6 || bh > bw * 1.6) continue;
            Line l = line(p, x0, y0, x1, y1, Math.max(HIGH, Math.min(960, Math.round(HIGH * (float) bw / bh))));
            if (!l.text.trim().isEmpty()) out.add(l);
            if (out.size() >= MOST_LINES) break;
        }
        return out;
    }

    private Line line(Pic p, int x0, int y0, int x1, int y1, int w) throws OrtException {
        float[] in = scaled(p, x0, y0, x1, y1, w, HIGH, false);
        try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(in), new long[]{1, 3, HIGH, w}); OrtSession.Result r = rec.run(Collections.singletonMap("x", t))) {
            OnnxTensor o = (OnnxTensor) r.get(0);
            long[] shape = o.getInfo().getShape();
            int steps = (int) shape[1], n = (int) shape[2], last = 0, seen = 0;
            FloatBuffer f = o.getFloatBuffer();
            StringBuilder s = new StringBuilder();
            float sure = 0;
            for (int i = 0; i < steps; i++) {
                int best = 0;
                float top = f.get(i * n);
                for (int j = 1; j < n; j++) if (f.get(i * n + j) > top) { top = f.get(i * n + j); best = j; }
                // One letter lasts for several steps; a blank between two of the same keeps them apart.
                if (best != 0 && best != last) { s.append(chars.charAt(best - 1)); sure += top; seen++; }
                last = best;
            }
            return new Line(s.toString(), seen == 0 ? 0 : sure / seen, x0, y0, x1, y1);
        }
    }

    /** The patches of the map that are text, grown back to the size of the letters (the model marks only their middle), from the top down. */
    static List<int[]> boxes(float[] map, int w, int h) {
        List<int[]> out = new ArrayList<>();
        boolean[] done = new boolean[w * h];
        int[] todo = new int[w * h];
        for (int s = 0; s < done.length; s++) {
            if (done[s] || map[s] <= .3f) continue;
            int n = 0, at = 0, x0 = w, y0 = h, x1 = 0, y1 = 0;
            double sum = 0;
            todo[n++] = s;
            done[s] = true;
            while (at < n) {
                int c = todo[at++], x = c % w, y = c / w;
                sum += map[c];
                x0 = Math.min(x0, x); x1 = Math.max(x1, x + 1); y0 = Math.min(y0, y); y1 = Math.max(y1, y + 1);
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx, ny = y + dy;
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                    int q = ny * w + nx;
                    if (!done[q] && map[q] > .3f) { done[q] = true; todo[n++] = q; }
                }
            }
            int bw = x1 - x0, bh = y1 - y0;
            if (bw < 4 || bh < 4 || sum / n < .5) continue;
            int e = Math.round(bw * bh * 1.6f / (2 * (bw + bh)));
            out.add(new int[]{Math.max(0, x0 - e), Math.max(0, y0 - e), Math.min(w, x1 + e), Math.min(h, y1 + e)});
        }
        return out;
    }

    /** A part of the picture at another size, as the models want it: each pixel the mean of what it covers, or between its neighbours when it grows. */
    static float[] scaled(Pic p, int x0, int y0, int x1, int y1, int w, int h, boolean det) {
        float[] out = new float[3 * w * h];
        double sx = (x1 - x0) / (double) w, sy = (y1 - y0) / (double) h;
        int nx = Math.max(1, (int) Math.round(sx)), ny = Math.max(1, (int) Math.round(sy));
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float r = 0, g = 0, b = 0;
            for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) {
                double fx = Math.max(x0, Math.min(x1 - 1, x0 + (x + (i + .5) / nx) * sx - .5)), fy = Math.max(y0, Math.min(y1 - 1, y0 + (y + (j + .5) / ny) * sy - .5));
                int ax = (int) fx, ay = (int) fy, bx = Math.min(x1 - 1, ax + 1), by = Math.min(y1 - 1, ay + 1);
                float u = (float) (fx - ax), v = (float) (fy - ay), a00 = (1 - u) * (1 - v), a10 = u * (1 - v), a01 = (1 - u) * v, a11 = u * v;
                int c0 = p.px[ay * p.w + ax], c1 = p.px[ay * p.w + bx], c2 = p.px[by * p.w + ax], c3 = p.px[by * p.w + bx];
                r += (c0 >> 16 & 255) * a00 + (c1 >> 16 & 255) * a10 + (c2 >> 16 & 255) * a01 + (c3 >> 16 & 255) * a11;
                g += (c0 >> 8 & 255) * a00 + (c1 >> 8 & 255) * a10 + (c2 >> 8 & 255) * a01 + (c3 >> 8 & 255) * a11;
                b += (c0 & 255) * a00 + (c1 & 255) * a10 + (c2 & 255) * a01 + (c3 & 255) * a11;
            }
            float n = nx * ny * 255f;
            float[] c = {r / n, g / n, b / n};
            for (int k = 0; k < 3; k++) out[k * w * h + y * w + x] = det ? (c[k] - MEAN[k]) / STD[k] : c[k] * 2 - 1;
        }
        return out;
    }

    @Override
    public void close() throws OrtException {
        det.close();
        rec.close();
    }
}
