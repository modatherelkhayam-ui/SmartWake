package com.smartwake.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val serviceIntent = Intent(context, AlarmSoundService::class.java).apply {
            action = AlarmSoundService.ACTION_START
            putExtra(AlarmScheduler.EXTRA_DESTINATION, intent.getStringExtra(AlarmScheduler.EXTRA_DESTINATION) ?: "مشوارك")
            putExtra(AlarmScheduler.EXTRA_TARGET_TIME, intent.getStringExtra(AlarmScheduler.EXTRA_TARGET_TIME) ?: "")
            putExtra(AlarmScheduler.EXTRA_LEAVE_TIME, intent.getStringExtra(AlarmScheduler.EXTRA_LEAVE_TIME) ?: "")
            putExtra(AlarmScheduler.EXTRA_TRAVEL_MIN, intent.getIntExtra(AlarmScheduler.EXTRA_TRAVEL_MIN, 0))
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
