package com.smartwake.app.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TravelMode(val labelAr: String, val googleMode: String, val osrmProfile: String, val avgSpeedKmh: Double) {
    DRIVE("سيارة", "DRIVE", "driving", 32.0),
    TRANSIT("مواصلات", "TRANSIT", "driving", 22.0),
    WALK("مشي", "WALK", "walking", 4.8)
}

enum class CountdownMode(val labelAr: String) {
    TO_TARGET("الوقت الباقي على الوصول"),
    TO_WAKE("الوقت الباقي على الصحيان")
}

data class PlaceResult(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double
)

data class TravelEstimate(
    val durationMinutes: Int,
    val staticDurationMinutes: Int,
    val distanceKm: Double,
    val source: String,
    val trafficDelayMinutes: Int = (durationMinutes - staticDurationMinutes).coerceAtLeast(0),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class TripPlan(
    val originName: String = "موقعي الحالي",
    val originLat: Double? = null,
    val originLng: Double? = null,
    val destinationName: String = "التجمع الخامس",
    val destinationSubtitle: String = "القاهرة الجديدة",
    val destinationLat: Double = 30.0074,
    val destinationLng: Double = 31.4913,
    val targetHour: Int = 15, // Default: 3:00 PM as requested by user
    val targetMinute: Int = 0,
    val prepMinutes: Int = 30,
    val bufferMinutes: Int = 10,
    val travelMode: TravelMode = TravelMode.DRIVE,
    val travelMinutes: Int = 35,
    val trafficDelayMinutes: Int = 8,
    val distanceKm: Double = 18.4,
    val etaSource: String = "تقدير مبدئي",
    val lastUpdatedMillis: Long = System.currentTimeMillis(),
    val alarmEnabled: Boolean = true,
    val autoAdjustAlarm: Boolean = true,
    val countdownMode: CountdownMode = CountdownMode.TO_TARGET
) {
    /**
     * Next upcoming epoch timestamp for the target arrival time (e.g., 3:00 PM today, or tomorrow if passed).
     */
    fun nextTargetEpochMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, targetMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    /**
     * When the user must leave their current location to arrive on time (with optional safety buffer).
     */
    fun leaveTimeEpochMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return nextTargetEpochMillis(nowMillis) - (travelMinutes + bufferMinutes) * 60_000L
    }

    /**
     * When the alarm should wake the user up = target - travel - buffer - prep.
     */
    fun wakeTimeEpochMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return leaveTimeEpochMillis(nowMillis) - prepMinutes * 60_000L
    }

    /**
     * Which timestamp the home screen widget countdown tracks.
     */
    fun activeCountdownTargetMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return when (countdownMode) {
            CountdownMode.TO_TARGET -> nextTargetEpochMillis(nowMillis)
            CountdownMode.TO_WAKE -> {
                val wake = wakeTimeEpochMillis(nowMillis)
                if (wake > nowMillis) wake else nextTargetEpochMillis(nowMillis)
            }
        }
    }

    fun formattedTargetTime(): String = formatArabicTime(nextTargetEpochMillis())
    fun formattedLeaveTime(): String = formatArabicTime(leaveTimeEpochMillis())
    fun formattedWakeTime(): String = formatArabicTime(wakeTimeEpochMillis())

    fun formattedCountdownLabel(nowMillis: Long = System.currentTimeMillis()): String {
        return when (countdownMode) {
            CountdownMode.TO_TARGET -> "فاضل على الساعة ${formattedTargetTime()}"
            CountdownMode.TO_WAKE -> {
                if (wakeTimeEpochMillis(nowMillis) > nowMillis) {
                    "فاضل على الصحيان (${formattedWakeTime()})"
                } else {
                    "جه وقت الصحيان! فاضل على ${formattedTargetTime()}"
                }
            }
        }
    }

    companion object {
        private val arabicLocale = Locale("ar", "EG")

        fun formatArabicTime(epochMillis: Long): String {
            val fmt = SimpleDateFormat("h:mm a", arabicLocale)
            return fmt.format(Date(epochMillis))
                .replace("AM", "ص")
                .replace("PM", "م")
        }

        fun formatDurationRemaining(remainingMillis: Long): String {
            if (remainingMillis <= 0L) return "حان الموعد!"
            val totalMinutes = (remainingMillis / 60_000L).toInt()
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            return when {
                hours > 0 && minutes > 0 -> "$hours س و $minutes د"
                hours > 0 -> "$hours ساعة"
                else -> "$minutes دقيقة"
            }
        }
    }
}
