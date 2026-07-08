package com.echolens.app.data.repository

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.echolens.app.domain.repository.GeofenceRepository
import com.echolens.app.service.geofence.GeofenceBroadcastReceiver
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeofenceRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val geofencingClient: GeofencingClient
) : GeofenceRepository {

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java).apply {
            action = "com.echolens.app.ACTION_GEOFENCE_EVENT"
        }
        PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    override suspend fun register(geofenceId: String, latitude: Double, longitude: Double) {
        val geofence = Geofence.Builder()
            .setRequestId(geofenceId)
            .setCircularRegion(latitude, longitude, GEOFENCE_RADIUS_METERS)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .setLoiteringDelay(LOITERING_DELAY_MS)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        runCatching { geofencingClient.addGeofences(request, geofencePendingIntent).await() }
    }

    override suspend fun remove(geofenceId: String) {
        runCatching { geofencingClient.removeGeofences(listOf(geofenceId)).await() }
    }

    override suspend fun removeAll(geofenceIds: List<String>) {
        if (geofenceIds.isEmpty()) return
        runCatching { geofencingClient.removeGeofences(geofenceIds).await() }
    }

    companion object {
        private const val GEOFENCE_RADIUS_METERS = 100f
        private const val LOITERING_DELAY_MS = 60_000
    }
}
