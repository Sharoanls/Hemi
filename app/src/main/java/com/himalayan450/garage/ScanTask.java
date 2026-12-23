package com.himalayan450.garage;

import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Reads a photo of a pump or a receipt off the main thread and hands the lines, with a small copy of the photo, to the page. */
final class ScanTask extends Thread {
    private static final int MOST = 1600, SMALL = 720;
    private final GarageActivity act;
    private final Uri uri;

    ScanTask(GarageActivity act, Uri uri) {
        super("scan");
        this.act = act;
        this.uri = uri;
    }

    @Override
    public void run() {
        JSONObject out = new JSONObject();
        try {
            act.say("window.__h450Scan&&window.__h450Scan({busy:1})");
            // ImageDecoder turns the photo the way the camera held it.
            Bitmap b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(act.getContentResolver(), uri), (d, info, s) -> {
                d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                double k = Math.min(1, (double) MOST / Math.max(w, h));
                d.setTargetSize(Math.max(1, (int) (w * k)), Math.max(1, (int) (h * k)));
            });
            int w = b.getWidth(), h = b.getHeight();
            int[] px = new int[w * h];
            b.getPixels(px, 0, w, 0, 0, w, h);
            double k = Math.min(1, (double) SMALL / Math.max(w, h));
            ByteArrayOutputStream j = new ByteArrayOutputStream();
            Bitmap.createScaledBitmap(b, Math.max(1, (int) (w * k)), Math.max(1, (int) (h * k)), true).compress(Bitmap.CompressFormat.JPEG, 72, j);
            JSONArray lines = new JSONArray();
            try (PumpReader r = new PumpReader(asset("ocr/det.onnx"), asset("ocr/rec.onnx"), new String(asset("ocr/chars.txt"), "UTF-8"))) {
                List<PumpReader.Line> l = r.read(new PumpReader.Pic(px, w, h));
                for (PumpReader.Line q : l) lines.put(new JSONObject().put("t", q.text).put("c", q.sure).put("x0", q.x0).put("y0", q.y0).put("x1", q.x1).put("y1", q.y1));
            }
            out.put("lines", lines).put("img", "data:image/jpeg;base64," + Base64.encodeToString(j.toByteArray(), Base64.NO_WRAP));
        } catch (Exception | OutOfMemoryError | LinkageError e) {
            try { out.put("err", "This photo could not be read. Type the numbers instead."); } catch (org.json.JSONException ignored) { }
        }
        act.say("window.__h450Scan&&window.__h450Scan(" + out + ")");
    }

    private byte[] asset(String name) throws IOException {
        try (InputStream i = act.getAssets().open(name)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            for (int n; (n = i.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        }
    }
}
