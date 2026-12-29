package com.smartwake.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.smartwake.app.data.TripPlan
import com.smartwake.app.ui.MainActivity
import java.util.concurrent.TimeUnit

object AlarmScheduler {

    private const val REQUEST_CODE_ALARM = 1001
    private const val REQUEST_CODE_SHOW = 1002
    private const val WORK_NAME_TRAFFIC = "smartwake_traffic_refresh"

    fun scheduleForTrip(context: Context, plan: TripPlan) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (!plan.alarmEnabled) {
            cancel(context)
            return
        }

        val now = System.currentTimeMillis()
        val wakeMillis = plan.wakeTimeEpochMillis(now)

        // Only schedule future alarm
        if (wakeMillis > now + 5_000L) {
            val triggerIntent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra(EXTRA_DESTINATION, plan.destinationName)
                putExtra(EXTRA_TARGET_TIME, plan.formattedTargetTime())
                putExtra(EXTRA_LEAVE_TIME, plan.formattedLeaveTime())
                putExtra(EXTRA_TRAVEL_MIN, plan.travelMinutes)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_ALARM,
                triggerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val showIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_SHOW,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // setAlarmClock guarantees exact wake-up even during Doze and displays alarm clock badge
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            if (canExact) {
                val info = AlarmManager.AlarmClockInfo(wakeMillis, showIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, wakeMillis, pendingIntent)
            }
        } else {
            cancelAlarmOnly(context)
        }

        // Schedule periodic traffic check every 15 minutes (minimum WorkManager interval)
        if (plan.autoAdjustAlarm) {
            val req = PeriodicWorkRequestBuilder<TrafficRefreshWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME_TRAFFIC,
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        } else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME_TRAFFIC)
        }
    }

    fun scheduleSnooze(context: Context, minutes: Int, destination: String, targetTime: String, leaveTime: String, travelMin: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val triggerIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_DESTINATION, destination)
            putExtra(EXTRA_TARGET_TIME, targetTime)
            putExtra(EXTRA_LEAVE_TIME, leaveTime)
            putExtra(EXTRA_TRAVEL_MIN, travelMin)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_SHOW,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context) {
        cancelAlarmOnly(context)
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME_TRAFFIC)
    }

    private fun cancelAlarmOnly(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    const val EXTRA_DESTINATION = "extra_destination"
    const val EXTRA_TARGET_TIME = "extra_target_time"
    const val EXTRA_LEAVE_TIME = "extra_leave_time"
    const val EXTRA_TRAVEL_MIN = "extra_travel_min"
}
