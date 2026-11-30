package com.masabinhok.gati.map.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.masabinhok.gati.core.model.TrackPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * GPS fixes as a Flow, using Google's fused location (GPS + Wi-Fi + sensors).
 * Samsung phones ship Google Play services, so this is the most accurate and
 * battery-friendly option.
 */
@Singleton
class LocationSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** One fresh position (or the last known one), or null without permission / a fix within 15 s. */
    @SuppressLint("MissingPermission")
    suspend fun current(): com.masabinhok.gati.core.model.LatLng? {
        if (!hasPermission()) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        val fresh = kotlinx.coroutines.withTimeoutOrNull(15_000) {
            kotlinx.coroutines.suspendCancellableCoroutine<android.location.Location?> { cont ->
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { cont.resumeWith(Result.success(it)) }
                    .addOnFailureListener { cont.resumeWith(Result.success(null)) }
            }
        }
        val l = fresh ?: kotlinx.coroutines.suspendCancellableCoroutine<android.location.Location?> { cont ->
            client.lastLocation.addOnSuccessListener { cont.resumeWith(Result.success(it)) }.addOnFailureListener { cont.resumeWith(Result.success(null)) }
        }
        return l?.let { com.masabinhok.gati.core.model.LatLng(it.latitude, it.longitude) }
    }

    /** Updates every [intervalMs] while collected. Stops automatically when the collector stops. */
    @SuppressLint("MissingPermission") // callers check hasPermission() first
    fun updates(intervalMs: Long = 1_000): Flow<TrackPoint> = callbackFlow {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .setWaitForAccurateLocation(false)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (l in result.locations) {
                    trySend(
                        TrackPoint(
                            lat = l.latitude, lng = l.longitude, at = Instant.ofEpochMilli(l.time),
                            accuracyM = l.accuracy, speedMps = if (l.hasSpeed()) l.speed else null,
                            bearing = if (l.hasBearing()) l.bearing else null,
                        ),
                    )
                }
            }
        }
        client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        awaitClose { client.removeLocationUpdates(callback) }
    }
}
