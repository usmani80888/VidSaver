package com.ahmednawaz.vidsaver.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ahmednawaz.vidsaver.MainActivity
import com.ahmednawaz.vidsaver.VidSaverApp
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.domain.ProgressParser
import com.ahmednawaz.vidsaver.model.AppTab
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service keeping downloads alive across backgrounding and screen lock,
 * displaying real-time progress and Pause/Resume/Cancel controls in the system notification.
 * Updates are throttled to ~1/sec and the service stops cleanly when no active or paused tasks remain.
 */
class DownloadForegroundService : Service() {

    private val tag = "VidSaverService"
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null
    private var isForegroundStarted = false
    private var lastNotifyMs = 0L
    private var lastStateSignature = ""

    private val app by lazy { application as VidSaverApp }
    private val nm by lazy { getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = app.downloadManager
        when (intent?.action) {
            ACTION_PAUSE_TASK -> intent.getStringExtra(EXTRA_TASK_ID)?.let(manager::pause)
            ACTION_RESUME_TASK -> intent.getStringExtra(EXTRA_TASK_ID)?.let(manager::resume)
            ACTION_CANCEL_TASK -> intent.getStringExtra(EXTRA_TASK_ID)?.let(manager::cancel)
            ACTION_PAUSE_ALL -> manager.pauseAll()
            ACTION_RESUME_ALL -> manager.resumeAll()
            ACTION_CANCEL_ALL -> manager.cancelAll()
        }

        val currentTasks = manager.tasks.value.filter { it.status.isInDownloadingSection }
        if (currentTasks.isEmpty()) {
            stopCleanly()
            return START_NOT_STICKY
        }

        val notification = buildNotification(currentTasks)
        startOrUpdateForeground(notification, force = true)
        ensureObservingTasks()
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        collectorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureObservingTasks() {
        if (collectorJob?.isActive == true) return
        collectorJob = serviceScope.launch {
            app.downloadManager.tasks.collect { allTasks ->
                val tracked = allTasks.filter { it.status.isInDownloadingSection }
                if (tracked.isEmpty()) {
                    stopCleanly()
                    return@collect
                }

                val signature = tracked.joinToString("|") { "${it.id}:${it.status.name}:${it.statusMessage.take(16)}" }
                val stateChanged = signature != lastStateSignature
                val now = System.currentTimeMillis()
                if (stateChanged || (now - lastNotifyMs) >= THROTTLE_MS) {
                    lastStateSignature = signature
                    val notification = buildNotification(tracked)
                    startOrUpdateForeground(notification, force = stateChanged)
                }
            }
        }
    }

    private fun startOrUpdateForeground(notification: Notification, force: Boolean) {
        if (!isForegroundStarted) {
            val started = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                true
            }.onFailure { err ->
                Log.w(tag, "Could not promote to foreground: ${err.javaClass.simpleName}")
            }.getOrDefault(false)

            if (started) {
                isForegroundStarted = true
                lastNotifyMs = System.currentTimeMillis()
            } else {
                stopSelf()
            }
            return
        }

        if (force || (System.currentTimeMillis() - lastNotifyMs) >= THROTTLE_MS) {
            if (canPostNotifications(this)) {
                runCatching { nm.notify(NOTIFICATION_ID, notification) }
            }
            lastNotifyMs = System.currentTimeMillis()
        }
    }

    private fun stopCleanly() {
        isForegroundStarted = false
        collectorJob?.cancel()
        collectorJob = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        runCatching { nm.cancel(NOTIFICATION_ID) }
        stopSelf()
    }

    private fun buildNotification(tracked: List<DownloadTask>): Notification {
        val openLibraryIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, AppTab.DOWNLOADS.name)
        }
        val contentPi = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openLibraryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentPi)

        val activeCount = tracked.count { it.status.isActiveTransfer }
        val pausedCount = tracked.count { it.status == DownloadStatus.PAUSED }
        val single = tracked.singleOrNull()

        if (single != null) {
            val isPaused = single.status == DownloadStatus.PAUSED
            val isProcessing = single.status == DownloadStatus.PROCESSING
            val isQueued = single.status == DownloadStatus.QUEUED
            val pct = single.progressPercent.toInt().coerceIn(0, 100)

            val title = single.fileName
            val subtitle = when {
                isPaused -> "Paused • $pct% • ${MediaFormatBuilder.formatDownloadedVsTotal(single.downloadedBytes, single.totalBytes)}"
                isQueued -> single.statusMessage.ifBlank { "Queued" }
                isProcessing -> single.statusMessage.ifBlank { "Processing..." }
                else -> buildString {
                    append("$pct%")
                    val speed = ProgressParser.formatSpeed(single.speedBytesPerSec)
                    if (speed.isNotBlank()) append(" • $speed")
                    if (single.etaSeconds >= 0L) {
                        append(" • ${LinkDetector.formatEta(single.etaSeconds)}")
                    }
                }
            }

            builder.setContentTitle(title)
                .setContentText(subtitle)
                .setSmallIcon(
                    if (isPaused) android.R.drawable.stat_sys_download_done
                    else android.R.drawable.stat_sys_download
                )
                .setProgress(100, pct, isProcessing || (isQueued && single.progressPercent <= 0f))

            if (isPaused) {
                builder.addAction(
                    android.R.drawable.ic_media_play,
                    "Resume",
                    serviceActionPendingIntent(ACTION_RESUME_TASK, single.id, REQ_PRIMARY)
                )
            } else {
                builder.addAction(
                    android.R.drawable.ic_media_pause,
                    "Pause",
                    serviceActionPendingIntent(ACTION_PAUSE_TASK, single.id, REQ_PRIMARY)
                )
            }
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Cancel",
                serviceActionPendingIntent(ACTION_CANCEL_TASK, single.id, REQ_CANCEL)
            )
        } else {
            val avgProgress = tracked.map { it.progressPercent.coerceIn(0f, 100f) }.average().toInt()
            val title = when {
                activeCount > 0 && pausedCount > 0 -> "$activeCount downloading, $pausedCount paused"
                activeCount > 0 -> "$activeCount downloads in progress"
                else -> "$pausedCount downloads paused"
            }
            val lead = tracked.firstOrNull { it.status == DownloadStatus.DOWNLOADING } ?: tracked.first()
            val totalSpeed = tracked
                .filter { it.status == DownloadStatus.DOWNLOADING }
                .sumOf { it.speedBytesPerSec.coerceAtLeast(0L) }
            val subtitle = buildString {
                append(lead.fileName)
                val speed = ProgressParser.formatSpeed(totalSpeed)
                if (speed.isNotBlank()) append(" • $speed")
            }

            builder.setContentTitle(title)
                .setContentText(subtitle)
                .setProgress(100, avgProgress, false)

            if (activeCount > 0) {
                builder.addAction(
                    android.R.drawable.ic_media_pause,
                    "Pause All",
                    serviceActionPendingIntent(ACTION_PAUSE_ALL, null, REQ_PRIMARY)
                )
            } else {
                builder.addAction(
                    android.R.drawable.ic_media_play,
                    "Resume All",
                    serviceActionPendingIntent(ACTION_RESUME_ALL, null, REQ_PRIMARY)
                )
            }
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Cancel All",
                serviceActionPendingIntent(ACTION_CANCEL_ALL, null, REQ_CANCEL)
            )
        }

        return builder.build()
    }

    private fun serviceActionPendingIntent(action: String, taskId: String?, requestCode: Int): PendingIntent {
        val intent = Intent(this, DownloadForegroundService::class.java).apply {
            this.action = action
            if (taskId != null) putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Active Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live download progress and Pause/Resume/Cancel controls"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "vidsaver_downloads"
        const val NOTIFICATION_ID = 1001
        const val SUMMARY_NOTIFICATION_ID = 1002
        private const val THROTTLE_MS = 900L

        private const val REQ_OPEN_APP = 10
        private const val REQ_PRIMARY = 11
        private const val REQ_CANCEL = 12

        const val ACTION_START = "com.ahmednawaz.vidsaver.action.START_DOWNLOAD_SERVICE"
        const val ACTION_PAUSE_TASK = "com.ahmednawaz.vidsaver.action.PAUSE_TASK"
        const val ACTION_RESUME_TASK = "com.ahmednawaz.vidsaver.action.RESUME_TASK"
        const val ACTION_CANCEL_TASK = "com.ahmednawaz.vidsaver.action.CANCEL_TASK"
        const val ACTION_PAUSE_ALL = "com.ahmednawaz.vidsaver.action.PAUSE_ALL"
        const val ACTION_RESUME_ALL = "com.ahmednawaz.vidsaver.action.RESUME_ALL"
        const val ACTION_CANCEL_ALL = "com.ahmednawaz.vidsaver.action.CANCEL_ALL"
        const val EXTRA_TASK_ID = "extra_task_id"

        fun canPostNotifications(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun ensureRunning(context: Context) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }.onFailure { err ->
                Log.w("VidSaverService", "startForegroundService skipped: ${err.javaClass.simpleName}")
            }
        }

        fun postCompletedNotice(context: Context, title: String, isError: Boolean = false) {
            if (!canPostNotifications(context)) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Active Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows live download progress and completion notices"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
            val openLibraryIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, AppTab.DOWNLOADS.name)
            }
            val contentPi = PendingIntent.getActivity(
                context,
                20,
                openLibraryIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(
                    if (isError) android.R.drawable.stat_notify_error
                    else android.R.drawable.stat_sys_download_done
                )
                .setContentTitle(if (isError) "Download failed" else "Download complete")
                .setContentText(title)
                .setAutoCancel(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(contentPi)
                .build()
            runCatching { nm.notify(SUMMARY_NOTIFICATION_ID, notification) }
        }
    }
}
