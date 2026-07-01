package com.echolens.app.domain.repository

interface GeofenceRepository {
    suspend fun register(geofenceId: String, latitude: Double, longitude: Double)
    suspend fun remove(geofenceId: String)
    suspend fun removeAll(geofenceIds: List<String>)
}
