package com.oplus.camera.aosp;

import android.graphics.Rect;
import android.os.SystemClock;

import java.util.Collections;
import java.util.List;

// Finds a QR code in a preview frame with the ZXing copy inside the app. The camera asks the AIUnit system app for
// this, which AxionOS does not ship. Called from si.c.c() (the scan client) on the scanner's own thread; the camera
// then decodes the code inside the returned rectangle and shows the chip.
public final class QrFinder {
    private static final int TYPE_QR = 1;          // 0 = barcode, 1 = QR and other 2D codes, 3 = ignored by the camera
    private static final long MIN_GAP_MS = 400;    // the camera asks every 90 ms while a code is in view

    private static long sLast;
    private static List<si.f> sResult = Collections.emptyList();

    private QrFinder() {
    }

    // nv21: w x h frame in sensor orientation; the result is in upright coordinates (h wide, w high)
    public static synchronized List<si.f> find(byte[] nv21, int w, int h) {
        long now = SystemClock.elapsedRealtime();
        if (now - sLast < MIN_GAP_MS) return sResult;
        List<si.f> found = Collections.emptyList();
        try {
            com.oplus.zxing.i r = com.oplus.scanengine.decoder.b.a(TYPE_QR).b(new com.oplus.zxing.b(new xv.f(
                    new com.oplus.zxing.g(nv21, w, h, 0, 0, w, h))));
            int[] b = bounds(r.c, w, h);
            if (b != null) found = Collections.singletonList(new si.f(new Rect(b[0], b[1], b[2], b[3]), TYPE_QR));
        } catch (Exception e) {
            // no code in this frame
        }
        sLast = SystemClock.elapsedRealtime();
        sResult = found;
        return found;
    }

    // The points are the centres of the finder patterns: widen the box so the whole code and its border are inside.
    private static int[] bounds(com.oplus.zxing.j[] pts, int w, int h) {
        float[] x = new float[pts.length], y = new float[pts.length];
        for (int i = 0; i < pts.length; i++) {
            x[i] = pts[i].a;
            y[i] = pts[i].b;
        }
        return upright(x, y, w, h);
    }

    static int[] upright(float[] x, float[] y, int w, int h) {
        if (x.length < 2) return null;
        float x1 = w, y1 = h, x2 = 0, y2 = 0;
        for (int i = 0; i < x.length; i++) {
            x1 = Math.min(x1, x[i]);
            x2 = Math.max(x2, x[i]);
            y1 = Math.min(y1, y[i]);
            y2 = Math.max(y2, y[i]);
        }
        float pad = 0.35f * Math.max(x2 - x1, y2 - y1);
        x1 = Math.max(0, x1 - pad);
        y1 = Math.max(0, y1 - pad);
        x2 = Math.min(w, x2 + pad);
        y2 = Math.min(h, y2 + pad);
        return new int[] { (int) (h - y2), (int) x1, (int) (h - y1), (int) x2 };
    }
}
