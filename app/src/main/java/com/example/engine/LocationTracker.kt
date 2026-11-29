package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import com.example.model.GpsPoint
import com.example.model.MapKeyframe
import com.example.model.MarkerStyle
import com.example.model.TransitionStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Real-time Android LocationManager GPS & Network tracker.
 * Captures live latitude, longitude, speed, and bearing into a route trail.
 */
class LocationTracker(private val context: Context) {

    sealed interface TrackingStatus {
        data object Idle : TrackingStatus
        data object Searching : TrackingStatus
        data class Locked(val provider: String, val accuracyMeters: Float) : TrackingStatus
        data class Error(val message: String) : TrackingStatus
    }

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _isTracking = MutableStateFlow(false)
    val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()

    private val _status = MutableStateFlow<TrackingStatus>(TrackingStatus.Idle)
    val status: StateFlow<TrackingStatus> = _status.asStateFlow()

    private val _points = MutableStateFlow<List<GpsPoint>>(emptyList())
    val points: StateFlow<List<GpsPoint>> = _points.asStateFlow()

    private val _totalDistanceKm = MutableStateFlow(0.0)
    val totalDistanceKm: StateFlow<Double> = _totalDistanceKm.asStateFlow()

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val newPoint = GpsPoint(
                lat = location.latitude,
                lon = location.longitude,
                speedKmh = (location.speed * 3.6f).coerceAtLeast(0f),
                bearing = location.bearing,
                timestampMs = location.time.takeIf { it > 0 } ?: System.currentTimeMillis()
            )
            val current = _points.value
            val updated = current + newPoint
            _points.value = updated

            if (current.isNotEmpty()) {
                val prev = current.last()
                val delta = InAppDecisionEngine.haversineKm(prev.lat, prev.lon, newPoint.lat, newPoint.lon)
                _totalDistanceKm.value += delta
            }

            _status.value = TrackingStatus.Locked(
                provider = location.provider ?: "GPS",
                accuracyMeters = location.accuracy
            )
        }

        @Deprecated("Deprecated in Android API 29")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

        override fun onProviderDisabled(provider: String) {
            if (_points.value.isEmpty()) {
                _status.value = TrackingStatus.Error("Location provider ($provider) is disabled. Enable GPS in device settings.")
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startTracking() {
        if (_isTracking.value) return
        try {
            _status.value = TrackingStatus.Searching
            _isTracking.value = true

            val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val netEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (!gpsEnabled && !netEnabled) {
                _status.value = TrackingStatus.Error("Device GPS is turned off. Please enable Location services.")
                _isTracking.value = false
                return
            }

            // Seed with last known location immediately if available
            val lastKnown = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .mapNotNull { runCatching { locationManager.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time }

            if (lastKnown != null && _points.value.isEmpty()) {
                listener.onLocationChanged(lastKnown)
            }

            if (gpsEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1500L,
                    2f,
                    listener
                )
            }
            if (netEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2500L,
                    5f,
                    listener
                )
            }
        } catch (se: SecurityException) {
            _isTracking.value = false
            _status.value = TrackingStatus.Error("Location permission denied.")
        } catch (e: Exception) {
            _isTracking.value = false
            _status.value = TrackingStatus.Error(e.localizedMessage ?: "Failed to start GPS tracking.")
        }
    }

    fun stopTracking() {
        try {
            locationManager.removeUpdates(listener)
        } catch (_: Exception) {
        }
        _isTracking.value = false
        if (_points.value.isEmpty()) {
            _status.value = TrackingStatus.Idle
        }
    }

    fun clearTrack() {
        _points.value = emptyList()
        _totalDistanceKm.value = 0.0
        if (!_isTracking.value) {
            _status.value = TrackingStatus.Idle
        }
    }

    fun convertTrackToKeyframes(
        totalDurationMs: Long,
        accentHex: Int
    ): List<MapKeyframe> {
        val pts = _points.value
        if (pts.isEmpty()) return emptyList()

        // Downsample smoothly to at most 8 keyframes while keeping start & end
        val sampled = if (pts.size <= 6) {
            pts
        } else {
            val step = (pts.size - 1).toDouble() / 5.0
            (0..5).map { i -> pts[(i * step).toInt().coerceIn(0, pts.lastIndex)] }
        }

        val count = sampled.size
        return sampled.mapIndexed { idx, pt ->
            val t = if (count == 1) 0L else ((idx.toFloat() / (count - 1)) * (totalDurationMs * 0.84f)).toLong()
            val label = when (idx) {
                0 -> "Start Point"
                count - 1 -> "Finish Point"
                else -> "Waypoint $idx"
            }
            MapKeyframe(
                id = UUID.randomUUID().toString(),
                placeName = label,
                subtitle = "${"%.4f".format(pt.lat)}°, ${"%.4f".format(pt.lon)}°",
                lat = pt.lat,
                lon = pt.lon,
                zoom = 15.5f,
                bearing = pt.bearing,
                timeMs = t,
                holdMs = 700L,
                transition = TransitionStyle.SMOOTH_GLIDE,
                markerStyle = if (idx == count - 1) MarkerStyle.TARGET_RETICLE else MarkerStyle.RADAR_RING,
                accentColorHex = accentHex
            )
        }
    }
}
