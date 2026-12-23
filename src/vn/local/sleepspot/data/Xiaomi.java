package vn.local.sleepspot.data;

import android.app.AppOpsManager;
import android.content.Context;
import android.os.Build;

/** Permissions only Xiaomi phones have. They can be read, but nobody promises that; so every answer may be missing. */
public final class Xiaomi {
    public static final int AUTOSTART = 10008, ON_LOCK = 10020, POP_UP = 10021;

    private Xiaomi() {}
    public static boolean is() { return Build.MANUFACTURER.equalsIgnoreCase("xiaomi"); }

    /** null: not such a phone, or it does not say. */
    public static Boolean allows(Context c, int what) {
        if (!is()) return null;
        try {
            Object mode = AppOpsManager.class.getMethod("checkOpNoThrow", int.class, int.class, String.class)
                    .invoke(c.getSystemService(AppOpsManager.class), what, android.os.Process.myUid(), c.getPackageName());
            return (Integer) mode == AppOpsManager.MODE_ALLOWED;
        } catch (ReflectiveOperationException | RuntimeException e) { return null; }
    }
}
