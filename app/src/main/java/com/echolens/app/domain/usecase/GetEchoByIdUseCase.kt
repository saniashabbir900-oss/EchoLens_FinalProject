package com.echolens.app.domain.usecase

import com.echolens.app.domain.model.Echo
import com.echolens.app.domain.repository.EchoRepository
import javax.inject.Inject

class GetEchoByIdUseCase @Inject constructor(
    private val repository: EchoRepository
) {
    suspend operator fun invoke(id: Long): Echo? = repository.getEchoById(id)
}
