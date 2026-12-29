package com.smartwake.app.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.smartwake.app.R
import com.smartwake.app.SmartWakeApp

class AlarmSoundService : Service() {

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val destination = intent?.getStringExtra(AlarmScheduler.EXTRA_DESTINATION) ?: "مشوارك"
        val targetTime = intent?.getStringExtra(AlarmScheduler.EXTRA_TARGET_TIME) ?: ""
        val leaveTime = intent?.getStringExtra(AlarmScheduler.EXTRA_LEAVE_TIME) ?: ""
        val travelMin = intent?.getIntExtra(AlarmScheduler.EXTRA_TRAVEL_MIN, 0) ?: 0

        val notification = buildNotification(destination, targetTime, leaveTime, travelMin)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startSoundAndVibration()

        // Launch full-screen wake-up activity
        val activityIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(AlarmScheduler.EXTRA_DESTINATION, destination)
            putExtra(AlarmScheduler.EXTRA_TARGET_TIME, targetTime)
            putExtra(AlarmScheduler.EXTRA_LEAVE_TIME, leaveTime)
            putExtra(AlarmScheduler.EXTRA_TRAVEL_MIN, travelMin)
        }
        startActivity(activityIntent)

        return START_STICKY
    }

    private fun buildNotification(
        destination: String,
        targetTime: String,
        leaveTime: String,
        travelMin: Int
    ): Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_DESTINATION, destination)
            putExtra(AlarmScheduler.EXTRA_TARGET_TIME, targetTime)
            putExtra(AlarmScheduler.EXTRA_LEAVE_TIME, leaveTime)
            putExtra(AlarmScheduler.EXTRA_TRAVEL_MIN, travelMin)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            2001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmSoundService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this,
            2002,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val content = buildString {
            append("معادك ")
            if (targetTime.isNotEmpty()) append(targetTime)
            append(" • الطريق ")
            append(travelMin)
            append(" د")
            if (leaveTime.isNotEmpty()) append(" • تحرّك $leaveTime")
        }

        return NotificationCompat.Builder(this, SmartWakeApp.CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle("قوم يا بطل! مشوار $destination")
            .setContentText(content)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(0, "إيقاف المنبّه", stopPending)
            .build()
    }

    private fun startSoundAndVibration() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }
        }

        runCatching {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 700, 350, 700, 500)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun stopAlarmAndSelf() {
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        runCatching { ringtone?.stop() }
        runCatching { vibrator?.cancel() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.smartwake.app.ACTION_START_ALARM"
        const val ACTION_STOP = "com.smartwake.app.ACTION_STOP_ALARM"
        private const val NOTIFICATION_ID = 4100
    }
}
