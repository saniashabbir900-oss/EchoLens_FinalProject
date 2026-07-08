package com.echolens.app.domain.usecase

import com.echolens.app.domain.model.Echo
import com.echolens.app.domain.repository.EchoRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetEchoesUseCase @Inject constructor(
    private val repository: EchoRepository
) {
    operator fun invoke(): Flow<List<Echo>> = repository.getAllEchoes()
}
