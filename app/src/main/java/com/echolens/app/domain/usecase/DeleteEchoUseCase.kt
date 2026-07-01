package com.echolens.app.domain.usecase

import com.echolens.app.domain.repository.EchoRepository
import com.echolens.app.domain.repository.GeofenceRepository
import javax.inject.Inject

class DeleteEchoUseCase @Inject constructor(
    private val echoRepository: EchoRepository,
    private val geofenceRepository: GeofenceRepository
) {
    suspend operator fun invoke(id: Long) {
        val echo = echoRepository.getEchoById(id) ?: return
        echoRepository.deleteEcho(id)
        echo.geofenceId?.let { runCatching { geofenceRepository.remove(it) } }
    }
}
