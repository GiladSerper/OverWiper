package com.overwiper.android.util

import android.content.Context
import android.os.PowerManager
import android.util.Log

class WakeLockHelper(context: Context) {
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private var wakeLock: PowerManager.WakeLock? = null

    @Synchronized
    fun acquire(tag: String = "OverWiper::StorageSaturation") {
        try {
            if (wakeLock == null) {
                wakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    tag
                )?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                // Set max timeout of 6 hours for safety
                wakeLock?.acquire(6 * 60 * 60 * 1000L)
            }
        } catch (e: Exception) {
            Log.e("WakeLockHelper", "Failed to acquire WakeLock", e)
        }
    }

    @Synchronized
    fun release() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            Log.e("WakeLockHelper", "Failed to release WakeLock", e)
        } finally {
            wakeLock = null
        }
    }
}
