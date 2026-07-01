package com.echolens.app.domain.usecase

import com.echolens.app.domain.model.Echo
import com.echolens.app.domain.repository.EchoRepository
import com.echolens.app.domain.repository.GeofenceRepository
import javax.inject.Inject

class SaveEchoUseCase @Inject constructor(
    private val echoRepository: EchoRepository,
    private val geofenceRepository: GeofenceRepository
) {
    suspend operator fun invoke(echo: Echo): Long {
        val geofenceId = "echo_${echo.timestamp}"
        val echoWithGeofence = echo.copy(geofenceId = geofenceId)
        val id = echoRepository.saveEcho(echoWithGeofence)
        runCatching {
            geofenceRepository.register(geofenceId, echo.latitude, echo.longitude)
        }
        return id
    }
}
