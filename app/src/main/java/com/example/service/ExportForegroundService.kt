package com.example.service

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
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.ProjectStorage
import com.example.engine.Mp4VideoExporter
import com.example.engine.RealMapTileEngine
import com.example.model.ExportResolution
import com.example.model.ExportUiState
import com.example.model.VideoProject
import com.example.model.formatDurationHms
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Foreground Service that runs MP4 video rendering in the background even if the user
 * minimizes GeoMotion or locks the screen.
 */
class ExportForegroundService : Service() {

    data class ExportRequest(
        val project: VideoProject,
        val fps: Int,
        val resolution: ExportResolution
    )

    companion object {
        private const val CHANNEL_ID = "geomotion_background_export"
        private const val NOTIFICATION_ID = 4101
        private const val COMPLETION_NOTIFICATION_ID = 4102

        const val ACTION_START_EXPORT = "com.example.geomotion.ACTION_START_EXPORT"
        const val ACTION_CANCEL_EXPORT = "com.example.geomotion.ACTION_CANCEL_EXPORT"

        private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
        val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

        @Volatile
        private var pendingRequest: ExportRequest? = null

        fun startExport(
            context: Context,
            project: VideoProject,
            fps: Int,
            resolution: ExportResolution
        ) {
            if (_exportState.value is ExportUiState.Exporting) return
            pendingRequest = ExportRequest(project, fps, resolution)
            _exportState.value = ExportUiState.Exporting(0.01f, "Starting background export...")
            val intent = Intent(context, ExportForegroundService::class.java).apply {
                action = ACTION_START_EXPORT
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancelExport(context: Context) {
            pendingRequest = null
            if (_exportState.value is ExportUiState.Exporting) {
                val intent = Intent(context, ExportForegroundService::class.java).apply {
                    action = ACTION_CANCEL_EXPORT
                }
                runCatching { context.startService(intent) }
            }
            _exportState.value = ExportUiState.Idle
        }

        fun dismissState() {
            if (_exportState.value !is ExportUiState.Exporting) {
                _exportState.value = ExportUiState.Idle
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL_EXPORT) {
            activeJob?.cancel()
            activeJob = null
            _exportState.value = ExportUiState.Idle
            releaseWakeLock()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotif = buildProgressNotification(
            progress = 0.01f,
            stage = "Preparing background export..."
        )
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, initialNotif, fgType)

        if (activeJob?.isActive == true) {
            return START_NOT_STICKY
        }

        val request = pendingRequest ?: ProjectStorage(this).loadProjects().firstOrNull()?.let {
            ExportRequest(it, fps = 24, resolution = ExportResolution.HD_720P)
        }

        if (request == null) {
            _exportState.value = ExportUiState.Error("No active project found for export.")
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()

        activeJob = serviceScope.launch {
            val exporter = Mp4VideoExporter(this@ExportForegroundService, RealMapTileEngine(this@ExportForegroundService))
            var lastNotifyMs = 0L
            try {
                val out = exporter.exportProjectToMp4(
                    project = request.project,
                    fps = request.fps,
                    resolution = request.resolution
                ) { progress, stage ->
                    _exportState.value = ExportUiState.Exporting(progress, stage)
                    val now = System.currentTimeMillis()
                    if (now - lastNotifyMs >= 450L || progress >= 0.99f) {
                        lastNotifyMs = now
                        updateProgressNotification(progress, stage)
                    }
                }
                _exportState.value = ExportUiState.Success(
                    filePath = out.cacheFilePath,
                    mediaUriString = out.shareUri.toString(),
                    fileSizeMb = out.fileSizeMb,
                    durationMs = out.durationMs
                )
                postCompletionNotification(
                    title = "GeoMotion Export Complete",
                    text = "Saved to Movies/GeoMotion (${"%.2f".format(out.fileSizeMb)} MB • ${formatDurationHms(out.durationMs)})"
                )
            } catch (_: CancellationException) {
                _exportState.value = ExportUiState.Idle
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Video export failed."
                _exportState.value = ExportUiState.Error(msg)
                postCompletionNotification(
                    title = "GeoMotion Export Failed",
                    text = msg
                )
            } finally {
                pendingRequest = null
                releaseWakeLock()
                ServiceCompat.stopForeground(this@ExportForegroundService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null && wakeLock == null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "GeoMotion:ExportWakeLock"
                ).apply {
                    setReferenceCounted(false)
                    // 90-minute bounded safety timeout for up to 1-hour video exports
                    acquire(90L * 60L * 1000L)
                }
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = null
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Background Video Export",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows MP4 rendering progress when GeoMotion is running in the background."
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildProgressNotification(progress: Float, stage: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, ExportForegroundService::class.java).apply {
            action = ACTION_CANCEL_EXPORT
        }
        val cancelPending = PendingIntent.getService(
            this,
            1,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pct = (progress * 100f).toInt().coerceIn(0, 100)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("GeoMotion Exporting MP4 ($pct%)")
            .setContentText(stage)
            .setProgress(100, pct, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPending)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun updateProgressNotification(progress: Float, stage: String) {
        runCatching {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            manager.notify(NOTIFICATION_ID, buildProgressNotification(progress, stage))
        }
    }

    private fun postCompletionNotification(title: String, text: String) {
        runCatching {
            val openIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                this,
                2,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val notif = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(openPending)
                .build()
            manager.notify(COMPLETION_NOTIFICATION_ID, notif)
        }
    }

    override fun onDestroy() {
        activeJob?.cancel()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }
}
