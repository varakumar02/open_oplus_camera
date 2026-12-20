package mm;

import com.oplus.camera.data.DataKey;
import com.oplus.camera.data.DataManager;

// Settings > Formats on by default: HEIF photos, HEVC video and "10-bit color". Called from DV.resume() (camera
// onResume); only fills keys that were never set, so a choice the user made is kept.
public final class FormatDefaults {
    static boolean done;

    public static void init() {
        if (done) return;
        done = true;
        try {
            DataManager m = DataManager.getInstance();
            set(m, n9.d.B0, "HEIF");   // photo codec
            set(m, n9.d.C0, "HEIF");   // photo codec restored outside 10-bit modes
            set(m, n9.d.z0, "H265");   // video codec
            set(m, n9.f.p, "H265");    // last video codec
            set(m, n9.d.N0, "on");     // 10-bit color
        } catch (Throwable t) {
            android.util.Log.w("FormatDefaults", "not applied", t);
        }
    }

    static void set(DataManager m, DataKey k, String v) {
        if (m.c(k) == null) m.g(k, v);
    }
}
