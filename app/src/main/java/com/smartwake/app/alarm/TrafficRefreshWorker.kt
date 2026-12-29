package com.smartwake.app.alarm

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.smartwake.app.R
import com.smartwake.app.SmartWakeApp
import com.smartwake.app.data.TripPreferences
import com.smartwake.app.maps.LocationHelper
import com.smartwake.app.maps.TravelTimeService
import com.smartwake.app.widget.SmartClockWidgetProvider
import kotlin.math.abs

class TrafficRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = TripPreferences(applicationContext)
        val plan = prefs.load()
        if (!plan.alarmEnabled) return Result.success()

        val location = runCatching { LocationHelper(applicationContext).getCurrentLocation() }.getOrNull()
        val originLat = location?.lat ?: plan.originLat ?: 30.0444
        val originLng = location?.lng ?: plan.originLng ?: 31.2357

        val service = TravelTimeService { prefs.getMapsApiKey() }
        val estimate = service.estimateTravelTime(
            originLat = originLat,
            originLng = originLng,
            destLat = plan.destinationLat,
            destLng = plan.destinationLng,
            mode = plan.travelMode
        )

        val oldTravel = plan.travelMinutes
        val updated = plan.copy(
            originLat = originLat,
            originLng = originLng,
            travelMinutes = estimate.durationMinutes,
            trafficDelayMinutes = estimate.trafficDelayMinutes,
            distanceKm = estimate.distanceKm,
            etaSource = estimate.source,
            lastUpdatedMillis = estimate.updatedAtMillis
        )
        prefs.save(updated)

        if (plan.autoAdjustAlarm && abs(estimate.durationMinutes - oldTravel) >= 2) {
            AlarmScheduler.scheduleForTrip(applicationContext, updated)
            notifyTrafficShift(applicationContext, updated.destinationName, oldTravel, estimate.durationMinutes, updated.formattedWakeTime())
        }

        SmartClockWidgetProvider.updateAllWidgets(applicationContext)
        return Result.success()
    }

    private fun notifyTrafficShift(
        context: Context,
        destination: String,
        oldMin: Int,
        newMin: Int,
        newWakeTime: String
    ) {
        val direction = if (newMin > oldMin) "الطريق زاد زحمة" else "الطريق خفّ"
        val notification = NotificationCompat.Builder(context, SmartWakeApp.CHANNEL_TRAFFIC)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle("$direction نحو $destination")
            .setContentText("مدة الطريق بقت $newMin د — عدّلنا معاد الصحيان لـ $newWakeTime")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(4200, notification)
        }
    }
}
