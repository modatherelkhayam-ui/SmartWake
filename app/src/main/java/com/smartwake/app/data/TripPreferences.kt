package com.smartwake.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TripPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _tripFlow = MutableStateFlow(load())
    val tripFlow: StateFlow<TripPlan> = _tripFlow.asStateFlow()

    fun load(): TripPlan {
        val originLat = if (prefs.contains(KEY_ORIGIN_LAT)) prefs.getFloat(KEY_ORIGIN_LAT, 0f).toDouble() else null
        val originLng = if (prefs.contains(KEY_ORIGIN_LNG)) prefs.getFloat(KEY_ORIGIN_LNG, 0f).toDouble() else null
        val modeName = prefs.getString(KEY_TRAVEL_MODE, TravelMode.DRIVE.name) ?: TravelMode.DRIVE.name
        val countdownName = prefs.getString(KEY_COUNTDOWN_MODE, CountdownMode.TO_TARGET.name) ?: CountdownMode.TO_TARGET.name

        return TripPlan(
            originName = prefs.getString(KEY_ORIGIN_NAME, "موقعي الحالي") ?: "موقعي الحالي",
            originLat = originLat,
            originLng = originLng,
            destinationName = prefs.getString(KEY_DEST_NAME, "التجمع الخامس") ?: "التجمع الخامس",
            destinationSubtitle = prefs.getString(KEY_DEST_SUBTITLE, "القاهرة الجديدة") ?: "القاهرة الجديدة",
            destinationLat = prefs.getFloat(KEY_DEST_LAT, 30.0074f).toDouble(),
            destinationLng = prefs.getFloat(KEY_DEST_LNG, 31.4913f).toDouble(),
            targetHour = prefs.getInt(KEY_TARGET_HOUR, 15),
            targetMinute = prefs.getInt(KEY_TARGET_MINUTE, 0),
            prepMinutes = prefs.getInt(KEY_PREP_MINUTES, 30),
            bufferMinutes = prefs.getInt(KEY_BUFFER_MINUTES, 10),
            travelMode = runCatching { TravelMode.valueOf(modeName) }.getOrDefault(TravelMode.DRIVE),
            travelMinutes = prefs.getInt(KEY_TRAVEL_MINUTES, 35),
            trafficDelayMinutes = prefs.getInt(KEY_TRAFFIC_DELAY, 8),
            distanceKm = prefs.getFloat(KEY_DISTANCE_KM, 18.4f).toDouble(),
            etaSource = prefs.getString(KEY_ETA_SOURCE, "تقدير مبدئي") ?: "تقدير مبدئي",
            lastUpdatedMillis = prefs.getLong(KEY_LAST_UPDATED, System.currentTimeMillis()),
            alarmEnabled = prefs.getBoolean(KEY_ALARM_ENABLED, true),
            autoAdjustAlarm = prefs.getBoolean(KEY_AUTO_ADJUST, true),
            countdownMode = runCatching { CountdownMode.valueOf(countdownName) }.getOrDefault(CountdownMode.TO_TARGET)
        )
    }

    fun save(plan: TripPlan) {
        prefs.edit().apply {
            putString(KEY_ORIGIN_NAME, plan.originName)
            if (plan.originLat != null && plan.originLng != null) {
                putFloat(KEY_ORIGIN_LAT, plan.originLat.toFloat())
                putFloat(KEY_ORIGIN_LNG, plan.originLng.toFloat())
            } else {
                remove(KEY_ORIGIN_LAT)
                remove(KEY_ORIGIN_LNG)
            }
            putString(KEY_DEST_NAME, plan.destinationName)
            putString(KEY_DEST_SUBTITLE, plan.destinationSubtitle)
            putFloat(KEY_DEST_LAT, plan.destinationLat.toFloat())
            putFloat(KEY_DEST_LNG, plan.destinationLng.toFloat())
            putInt(KEY_TARGET_HOUR, plan.targetHour)
            putInt(KEY_TARGET_MINUTE, plan.targetMinute)
            putInt(KEY_PREP_MINUTES, plan.prepMinutes)
            putInt(KEY_BUFFER_MINUTES, plan.bufferMinutes)
            putString(KEY_TRAVEL_MODE, plan.travelMode.name)
            putInt(KEY_TRAVEL_MINUTES, plan.travelMinutes)
            putInt(KEY_TRAFFIC_DELAY, plan.trafficDelayMinutes)
            putFloat(KEY_DISTANCE_KM, plan.distanceKm.toFloat())
            putString(KEY_ETA_SOURCE, plan.etaSource)
            putLong(KEY_LAST_UPDATED, plan.lastUpdatedMillis)
            putBoolean(KEY_ALARM_ENABLED, plan.alarmEnabled)
            putBoolean(KEY_AUTO_ADJUST, plan.autoAdjustAlarm)
            putString(KEY_COUNTDOWN_MODE, plan.countdownMode.name)
            apply()
        }
        _tripFlow.value = plan
    }

    fun getMapsApiKey(): String = prefs.getString(KEY_MAPS_API_KEY, "") ?: ""

    fun setMapsApiKey(key: String) {
        prefs.edit().putString(KEY_MAPS_API_KEY, key.trim()).apply()
    }

    fun toggleCountdownMode(): TripPlan {
        val current = load()
        val next = if (current.countdownMode == CountdownMode.TO_TARGET) {
            CountdownMode.TO_WAKE
        } else {
            CountdownMode.TO_TARGET
        }
        val updated = current.copy(countdownMode = next)
        save(updated)
        return updated
    }

    companion object {
        private const val PREFS_NAME = "smartwake_prefs"
        private const val KEY_ORIGIN_NAME = "origin_name"
        private const val KEY_ORIGIN_LAT = "origin_lat"
        private const val KEY_ORIGIN_LNG = "origin_lng"
        private const val KEY_DEST_NAME = "dest_name"
        private const val KEY_DEST_SUBTITLE = "dest_subtitle"
        private const val KEY_DEST_LAT = "dest_lat"
        private const val KEY_DEST_LNG = "dest_lng"
        private const val KEY_TARGET_HOUR = "target_hour"
        private const val KEY_TARGET_MINUTE = "target_minute"
        private const val KEY_PREP_MINUTES = "prep_minutes"
        private const val KEY_BUFFER_MINUTES = "buffer_minutes"
        private const val KEY_TRAVEL_MODE = "travel_mode"
        private const val KEY_TRAVEL_MINUTES = "travel_minutes"
        private const val KEY_TRAFFIC_DELAY = "traffic_delay"
        private const val KEY_DISTANCE_KM = "distance_km"
        private const val KEY_ETA_SOURCE = "eta_source"
        private const val KEY_LAST_UPDATED = "last_updated"
        private const val KEY_ALARM_ENABLED = "alarm_enabled"
        private const val KEY_AUTO_ADJUST = "auto_adjust"
        private const val KEY_COUNTDOWN_MODE = "countdown_mode"
        private const val KEY_MAPS_API_KEY = "maps_api_key"
    }
}
