package com.smartwake.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class SmartWakeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM,
                "منبّه المشوار",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات المنبّه الذكي المحسوب حسب حالة الطريق"
                enableVibration(true)
                setBypassDnd(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val trafficChannel = NotificationChannel(
                CHANNEL_TRAFFIC,
                "تحديثات الزحمة والطريق",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "تنبيه عند تغيّر وقت الوصول أو تعديل معاد الصحيان تلقائياً"
            }

            manager.createNotificationChannel(alarmChannel)
            manager.createNotificationChannel(trafficChannel)
        }
    }

    companion object {
        const val CHANNEL_ALARM = "smartwake_alarm_channel"
        const val CHANNEL_TRAFFIC = "smartwake_traffic_channel"
    }
}
