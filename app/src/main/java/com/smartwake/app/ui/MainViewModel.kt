package com.smartwake.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartwake.app.alarm.AlarmScheduler
import com.smartwake.app.data.CountdownMode
import com.smartwake.app.data.PlaceResult
import com.smartwake.app.data.TravelMode
import com.smartwake.app.data.TripPlan
import com.smartwake.app.data.TripPreferences
import com.smartwake.app.maps.LocationHelper
import com.smartwake.app.maps.TravelTimeService
import com.smartwake.app.widget.SmartClockWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = TripPreferences(application)
    private val locationHelper = LocationHelper(application)
    private val travelService = TravelTimeService { prefs.getMapsApiKey() }

    val trip: StateFlow<TripPlan> = prefs.tripFlow

    private val _isLoadingEta = MutableStateFlow(false)
    val isLoadingEta: StateFlow<Boolean> = _isLoadingEta.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchResults = MutableStateFlow(TravelTimeService.POPULAR_EGYPT_PLACES)
    val searchResults: StateFlow<List<PlaceResult>> = _searchResults.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _mapsApiKey = MutableStateFlow(prefs.getMapsApiKey())
    val mapsApiKey: StateFlow<String> = _mapsApiKey.asStateFlow()

    private fun commit(plan: TripPlan) {
        prefs.save(plan)
        AlarmScheduler.scheduleForTrip(getApplication(), plan)
        SmartClockWidgetProvider.updateAllWidgets(getApplication())
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun searchPlaces(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            _searchResults.value = travelService.searchPlaces(query)
            _isSearching.value = false
        }
    }

    fun selectDestination(place: PlaceResult) {
        val updated = trip.value.copy(
            destinationName = place.name,
            destinationSubtitle = place.subtitle,
            destinationLat = place.lat,
            destinationLng = place.lng
        )
        commit(updated)
        refreshTravelTime(useGps = false)
    }

    fun updateTargetTime(hour: Int, minute: Int) {
        val updated = trip.value.copy(targetHour = hour, targetMinute = minute)
        commit(updated)
        _statusMessage.value = "تم ضبط معاد الوصول على ${updated.formattedTargetTime()} والمنبّه على ${updated.formattedWakeTime()}"
    }

    fun updatePrepMinutes(minutes: Int) {
        commit(trip.value.copy(prepMinutes = minutes.coerceIn(5, 120)))
    }

    fun updateBufferMinutes(minutes: Int) {
        commit(trip.value.copy(bufferMinutes = minutes.coerceIn(0, 45)))
    }

    fun updateTravelMode(mode: TravelMode) {
        commit(trip.value.copy(travelMode = mode))
        refreshTravelTime(useGps = false)
    }

    fun toggleAlarm(enabled: Boolean) {
        val updated = trip.value.copy(alarmEnabled = enabled)
        commit(updated)
        _statusMessage.value = if (enabled) {
            "تم تفعيل المنبّه ليصحّيك الساعة ${updated.formattedWakeTime()}"
        } else {
            "تم إيقاف المنبّه"
        }
    }

    fun toggleAutoAdjust(enabled: Boolean) {
        commit(trip.value.copy(autoAdjustAlarm = enabled))
    }

    fun toggleCountdownMode() {
        val next = if (trip.value.countdownMode == CountdownMode.TO_TARGET) {
            CountdownMode.TO_WAKE
        } else {
            CountdownMode.TO_TARGET
        }
        commit(trip.value.copy(countdownMode = next))
    }

    fun saveMapsApiKey(key: String) {
        prefs.setMapsApiKey(key)
        _mapsApiKey.value = key.trim()
        _statusMessage.value = if (key.isBlank()) {
            "تم التحويل لخرائط OpenStreetMap المجانية"
        } else {
            "تم حفظ مفتاح خرائط جوجل بنجاح"
        }
        refreshTravelTime(useGps = false)
    }

    fun refreshTravelTime(useGps: Boolean) {
        viewModelScope.launch {
            _isLoadingEta.value = true
            val current = trip.value
            var originLat = current.originLat
            var originLng = current.originLng
            var originLabel = current.originName

            if (useGps || originLat == null || originLng == null) {
                val gps = runCatching { locationHelper.getCurrentLocation() }.getOrNull()
                if (gps != null) {
                    originLat = gps.lat
                    originLng = gps.lng
                    originLabel = "موقعي الحالي (GPS)"
                } else {
                    // Default Cairo center if GPS unavailable
                    originLat = originLat ?: 30.0444
                    originLng = originLng ?: 31.2357
                    originLabel = if (useGps) "وسط القاهرة (افتراضي)" else originLabel
                }
            }

            val estimate = travelService.estimateTravelTime(
                originLat = originLat,
                originLng = originLng,
                destLat = current.destinationLat,
                destLng = current.destinationLng,
                mode = current.travelMode
            )

            val updated = current.copy(
                originName = originLabel,
                originLat = originLat,
                originLng = originLng,
                travelMinutes = estimate.durationMinutes,
                trafficDelayMinutes = estimate.trafficDelayMinutes,
                distanceKm = estimate.distanceKm,
                etaSource = estimate.source,
                lastUpdatedMillis = estimate.updatedAtMillis
            )
            commit(updated)
            _isLoadingEta.value = false
            _statusMessage.value = "الوقت من الخرائط: ${estimate.durationMinutes} دقيقة (${estimate.source})"
        }
    }
}
