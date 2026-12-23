package vn.local.sleepspot.data

import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.Process

/** Permissions only Xiaomi phones have. They can be read, but nobody promises that; so every answer may be missing. */
object Xiaomi {
    const val AUTOSTART = 10008
    const val ON_LOCK = 10020
    const val POP_UP = 10021

    fun phone(): Boolean = Build.MANUFACTURER.equals("xiaomi", ignoreCase = true)

    /** null: not such a phone, or it does not say. */
    fun allows(c: Context, what: Int): Boolean? {
        if (!phone()) return null
        return runCatching {
            AppOpsManager::class.java.getMethod("checkOpNoThrow", Int::class.java, Int::class.java, String::class.java)
                .invoke(c.getSystemService(AppOpsManager::class.java), what, Process.myUid(), c.packageName) == AppOpsManager.MODE_ALLOWED
        }.getOrNull()
    }
}
