package com.echolens.app.data.datasource

import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class LocationDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    @Suppress("MissingPermission")
    suspend fun getCurrentLocation(): Pair<Double, Double>? = runCatching {
        val cts = CancellationTokenSource()
        val location = fusedLocationClient
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .await()
        location?.let { Pair(it.latitude, it.longitude) }
    }.getOrNull()

    suspend fun reverseGeocode(latitude: Double, longitude: Double): String {
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                        val address = addresses.firstOrNull()
                        cont.resume(address?.let { formatAddress(it) } ?: formatCoords(latitude, longitude))
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                val address = addresses?.firstOrNull()
                address?.let { formatAddress(it) } ?: formatCoords(latitude, longitude)
            }
        }.getOrDefault(formatCoords(latitude, longitude))
    }

    private fun formatAddress(address: android.location.Address): String {
        val parts = mutableListOf<String>()
        address.featureName?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        address.thoroughfare?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        address.locality?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        return if (parts.isNotEmpty()) parts.joinToString(", ") else formatCoords(address.latitude, address.longitude)
    }

    private fun formatCoords(lat: Double, lng: Double): String =
        "%.4f, %.4f".format(lat, lng)
}
