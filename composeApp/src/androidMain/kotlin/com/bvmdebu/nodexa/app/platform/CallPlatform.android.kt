package com.bvmdebu.nodexa.app.platform

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.view.WindowManager
import java.lang.ref.WeakReference

internal object CurrentActivity {
    private var ref: WeakReference<Activity>? = null

    fun set(activity: Activity) {
        ref = WeakReference(activity)
    }

    fun clear(activity: Activity) {
        if (ref?.get() === activity) ref = null
    }

    fun get(): Activity? = ref?.get()
}

actual fun setSecureWindow(enabled: Boolean) {
    val window = CurrentActivity.get()?.window ?: return
    if (enabled) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

actual fun playCallTone(tone: CallTone) {
    // Audio engine integration (ToneGenerator/Ringtone) lands with the native media layer.
}

internal object ProximityController {
    private var wakeLock: PowerManager.WakeLock? = null

    fun set(enabled: Boolean) {
        runCatching {
            val activity = CurrentActivity.get()
            if (enabled) {
                if (wakeLock == null && activity != null) {
                    val pm = activity.getSystemService(Context.POWER_SERVICE) as PowerManager
                    wakeLock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "nodexa:proximity").apply {
                        setReferenceCounted(false)
                        acquire(10 * 60 * 1000L)
                    }
                }
            } else {
                wakeLock?.let { if (it.isHeld) it.release() }
                wakeLock = null
            }
        }
    }
}

actual fun setProximityScreenOff(enabled: Boolean) {
    ProximityController.set(enabled)
}

actual fun showTestNotification(title: String, body: String) {
    val context = CurrentActivity.get() ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    runCatching {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            nm.getNotificationChannel(AndroidPlatform.CHANNEL_MESSAGES) == null
        ) {
            nm.createNotificationChannel(
                NotificationChannel(
                    AndroidPlatform.CHANNEL_MESSAGES,
                    "Messages",
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, AndroidPlatform.CHANNEL_MESSAGES)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        nm.notify(
            990001,
            builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .build(),
        )
    }
}
