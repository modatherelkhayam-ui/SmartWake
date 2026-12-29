package com.smartwake.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartwake.app.data.TripPreferences
import com.smartwake.app.widget.SmartClockWidgetProvider

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val plan = TripPreferences(context).load()
            if (plan.alarmEnabled) {
                AlarmScheduler.scheduleForTrip(context, plan)
            }
            SmartClockWidgetProvider.updateAllWidgets(context)
        }
    }
}
