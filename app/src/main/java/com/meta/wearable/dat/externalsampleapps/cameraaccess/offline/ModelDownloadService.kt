package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.meta.wearable.dat.externalsampleapps.cameraaccess.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Runs the 2.6 GB offline brain download as a foreground service with a progress notification, so it keeps going
 * when the app is closed or Android stops the screen (TODO_NEXT §3). [OfflineBrain] still does the work and owns the
 * state; the Offline & data page reads the same [OfflineBrain.pack]. The notification's Pause stops it like the
 * page's Pause. If Android restarts the service after stopping the app mid-download, it carries on (Wi-Fi only).
 */
class ModelDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watch: Job? = null
    private var lastShown = 0L
    private var pausedByUser = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_PAUSE) {
            pausedByUser = true
            OfflineBrain.pauseDownload()
            if (watch == null) stopSelf()
            return START_NOT_STICKY
        }
        OfflineBrain.init(applicationContext)
        // Restarted by Android (no intent): only carry on if a download was running and never ended.
        if (intent == null && !OfflineBrain.downloadWanted()) { stopSelf(); return START_NOT_STICKY }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, progress(OfflineBrain.pack.value, OfflineBrain.working.value),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } catch (e: Exception) {
            // Android 12+ can refuse a foreground start from the background: download anyway while the app lives.
            Log.w(TAG, "Couldn't start in the foreground: ${e.javaClass.simpleName}")
            OfflineBrain.runDownload()
            stopSelf()
            return START_NOT_STICKY
        }
        pausedByUser = false
        OfflineBrain.runDownload()
        if (watch == null) watch = scope.launch {
            combine(OfflineBrain.pack, OfflineBrain.working) { p, w -> p to w }.collect { (p, w) ->
                if (!w) { finish(p); return@collect }
                // Notifications are rate-limited by Android: about once a second is plenty.
                val now = SystemClock.elapsedRealtime()
                if (p is OfflineBrain.Pack.Downloading && now - lastShown < 1_000) return@collect
                lastShown = now
                getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, progress(p, w))
            }
        }
        return START_STICKY
    }

    /** The download ended: drop the progress notification, say how it ended (unless the owner paused it), stop. */
    private fun finish(p: OfflineBrain.Pack) {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        val text = when (p) {
            OfflineBrain.Pack.Ready -> "Ready. Ubuntu Vision can now answer with no signal."
            is OfflineBrain.Pack.Failed -> p.message
            is OfflineBrain.Pack.Paused -> if (pausedByUser || p.reason == "Download paused") null else p.reason
            else -> null
        }
        if (text != null) getSystemService(NotificationManager::class.java)?.notify(DONE_ID,
            base().setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(android.R.drawable.stat_sys_download_done).setAutoCancel(true).build())
        stopSelf()
    }

    private fun base() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("Offline brain")
        .setContentIntent(PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setOnlyAlertOnce(true)

    private fun progress(p: OfflineBrain.Pack, working: Boolean) = base()
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setOngoing(true)
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .apply {
            when {
                p is OfflineBrain.Pack.Downloading -> {
                    setContentText("Downloading on Wi-Fi · ${OfflineText.downloadLine(p.done, p.total)}")
                    setProgress(100, OfflineText.percent(p.done, p.total), false)
                    addAction(0, "Pause", PendingIntent.getService(this@ModelDownloadService, 1,
                        Intent(this@ModelDownloadService, ModelDownloadService::class.java).setAction(ACTION_PAUSE),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                }
                p is OfflineBrain.Pack.Verifying -> { setContentText("Checking the download"); setProgress(0, 0, true) }
                p is OfflineBrain.Pack.Ready && working -> { setContentText("Getting the offline brain ready"); setProgress(0, 0, true) }
                else -> { setContentText("Starting the download"); setProgress(0, 0, true) }
            }
        }
        .build()

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ModelDownload"
        private const val CHANNEL_ID = "offline_brain_download"
        private const val NOTIFICATION_ID = 7301
        private const val DONE_ID = 7302
        private const val ACTION_PAUSE = "com.openvision.android.offline.PAUSE"

        /** False when Android refused (the caller then downloads without the service). */
        fun start(context: Context): Boolean = try {
            context.startForegroundService(Intent(context, ModelDownloadService::class.java))
            true
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't start the download service: ${e.javaClass.simpleName}")
            false
        }

        private fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Offline brain download", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Progress while the offline brain downloads"; setShowBadge(false) })
        }
    }
}
