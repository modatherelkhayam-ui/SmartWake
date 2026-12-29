package com.smartwake.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.smartwake.app.R
import com.smartwake.app.alarm.TrafficRefreshWorker
import com.smartwake.app.data.TripPreferences
import com.smartwake.app.ui.MainActivity

class SmartClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH -> {
                val req = OneTimeWorkRequestBuilder<TrafficRefreshWorker>().build()
                WorkManager.getInstance(context).enqueue(req)
                updateAllWidgets(context)
            }
            ACTION_TOGGLE_MODE -> {
                TripPreferences(context).toggleCountdownMode()
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.smartwake.app.ACTION_REFRESH_WIDGET"
        const val ACTION_TOGGLE_MODE = "com.smartwake.app.ACTION_TOGGLE_COUNTDOWN_MODE"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SmartClockWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val plan = TripPreferences(context).load()
            val now = System.currentTimeMillis()
            val targetMillis = plan.activeCountdownTargetMillis(now)
            val remainingMillis = (targetMillis - now).coerceAtLeast(0L)

            val views = RemoteViews(context.packageName, R.layout.widget_smart_clock)

            // Alarm status badge
            views.setTextViewText(
                R.id.widget_alarm_badge,
                if (plan.alarmEnabled) "المنبّه مفعّل" else "المنبّه متوقف"
            )

            // Countdown label & live ticking Chronometer (zero battery drain!)
            views.setTextViewText(R.id.widget_countdown_label, plan.formattedCountdownLabel(now))
            val baseElapsed = SystemClock.elapsedRealtime() + remainingMillis
            views.setChronometer(R.id.widget_chronometer, baseElapsed, null, true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                views.setChronometerCountDown(R.id.widget_chronometer, true)
            }

            // Wake-up time box
            views.setTextViewText(R.id.widget_wake_time, plan.formattedWakeTime())

            // Destination + leave time + travel ETA chip
            views.setTextViewText(
                R.id.widget_destination_info,
                "${plan.destinationName} • تتحرك ${plan.formattedLeaveTime()}"
            )
            val trafficTag = if (plan.trafficDelayMinutes >= 8) " (زحمة)" else ""
            views.setTextViewText(
                R.id.widget_eta_chip,
                "${plan.travelMinutes} د طريق$trafficTag"
            )

            // Click widget root -> open app
            val openAppIntent = PendingIntent.getActivity(
                context,
                3001,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)

            // Click countdown area -> toggle between "time left to 3:00" and "time left to wake-up"
            val toggleIntent = PendingIntent.getBroadcast(
                context,
                3002,
                Intent(context, SmartClockWidgetProvider::class.java).apply { action = ACTION_TOGGLE_MODE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_countdown_container, toggleIntent)

            // Click refresh icon -> re-fetch live traffic ETA from maps
            val refreshIntent = PendingIntent.getBroadcast(
                context,
                3003,
                Intent(context, SmartClockWidgetProvider::class.java).apply { action = ACTION_REFRESH },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
