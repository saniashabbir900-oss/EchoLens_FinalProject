package com.echolens.app.domain.usecase

import com.echolens.app.domain.repository.EchoRepository
import com.echolens.app.domain.repository.GeofenceRepository
import javax.inject.Inject

class DeleteAllEchoesUseCase @Inject constructor(
    private val echoRepository: EchoRepository,
    private val geofenceRepository: GeofenceRepository
) {
    suspend operator fun invoke() {
        val geofenceIds = echoRepository.getAllGeofenceIds()
        echoRepository.deleteAll()
        runCatching { geofenceRepository.removeAll(geofenceIds) }
    }
}
