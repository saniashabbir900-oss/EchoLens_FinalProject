package com.echolens.app.service.geofence

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.echolens.app.EchoLensApp
import com.echolens.app.R
import com.echolens.app.data.local.db.EchoDao
import com.echolens.app.ui.main.MainActivity
import com.google.android.gms.location.GeofencingEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class GeofenceBroadcastReceiver : BroadcastReceiver() {

    @Inject lateinit var echoDao: EchoDao

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        if (geofencingEvent.hasError()) return

        val triggeringGeofences = geofencingEvent.triggeringGeofences ?: return
        if (triggeringGeofences.isEmpty()) return

        val async = goAsync()
        scope.launch {
            try {
                val geofenceIds = triggeringGeofences.map { it.requestId }
                val allGeofenceIds = echoDao.getAllGeofenceIds()
                val matchingIds = geofenceIds.filter { it in allGeofenceIds }

                matchingIds.take(3).forEach { geofenceId ->
                    postGeofenceNotification(context, geofenceId)
                }
            } finally {
                async.finish()
            }
        }
    }

    private fun postGeofenceNotification(context: Context, geofenceId: String) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, geofenceId.hashCode(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, EchoLensApp.CHANNEL_GEOFENCE)
            .setSmallIcon(R.drawable.ic_location)
            .setContentTitle(context.getString(R.string.nearby_memory_title))
            .setContentText(context.getString(R.string.nearby_memory_subtitle))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(geofenceId.hashCode(), notification)
    }
}
