package com.overwiper.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.overwiper.android.MainActivity
import com.overwiper.android.R
import com.overwiper.android.model.OverwriteState
import com.overwiper.android.model.StorageStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class OverWiperForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var stateObserverJob: Job? = null
    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            OverWiperServiceBridge.engine?.abort()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotification = buildNotification(
            title = "OverWiper Engine Active",
            content = "Starting saturation pass...",
            progress = 0
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        observeEngineState()

        return START_NOT_STICKY
    }

    private fun observeEngineState() {
        stateObserverJob?.cancel()
        stateObserverJob = serviceScope.launch {
            val engine = OverWiperServiceBridge.engine
            if (engine == null) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return@launch
            }
            engine.state.collectLatest { state ->
                when (state) {
                    is OverwriteState.Running -> {
                        val percent = (state.saturationPercent * 100).toInt().coerceIn(0, 100)
                        val speedStr = StorageStats.formatSpeed(state.currentSpeedBytesPerSec)
                        val etaStr = if (state.estimatedRemainingMillis > 0) {
                            " • ETA: ${StorageStats.formatDuration(state.estimatedRemainingMillis)}"
                        } else ""
                        val content = if (state.isVerifying) {
                            "Verifying written block integrity..."
                        } else {
                            "$speedStr • $percent% Saturated$etaStr"
                        }

                        val notification = buildNotification(
                            title = "Overwriting Flash Storage (${state.standard.title})",
                            content = content,
                            progress = percent
                        )
                        notificationManager.notify(NOTIFICATION_ID, notification)
                    }
                    is OverwriteState.Completed -> {
                        val completionNotification = NotificationCompat.Builder(this@OverWiperForegroundService, CHANNEL_ID)
                            .setSmallIcon(R.drawable.ic_launcher_foreground)
                            .setContentTitle("Overwrite Succeeded")
                            .setContentText("Unallocated space saturated. Ready for purge or factory reset.")
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setAutoCancel(true)
                            .setContentIntent(createOpenAppPendingIntent())
                            .build()
                        notificationManager.notify(NOTIFICATION_ID + 1, completionNotification)
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    is OverwriteState.Aborted, is OverwriteState.Error, is OverwriteState.Idle -> {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    OverwriteState.Preparing -> Unit
                }
            }
        }
    }

    private fun buildNotification(
        title: String,
        content: String,
        progress: Int
    ): Notification {
        val openAppIntent = createOpenAppPendingIntent()

        val stopIntent = Intent(this, OverWiperForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, progress == 0)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createOpenAppPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "OverWiper Saturation Engine",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live write speed, ETA, and progress during flash sanitization."
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stateObserverJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 4040
        const val CHANNEL_ID = "overwiper_engine_channel"
        const val ACTION_START = "com.overwiper.android.service.ACTION_START"
        const val ACTION_STOP = "com.overwiper.android.service.ACTION_STOP"

        fun start(context: Context) {
            val intent = Intent(context, OverWiperForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverWiperForegroundService::class.java))
        }
    }
}
