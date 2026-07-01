package com.echolens.app.domain.usecase

import com.echolens.app.domain.repository.EchoRepository
import javax.inject.Inject

class UpdateTranscriptionUseCase @Inject constructor(
    private val repository: EchoRepository
) {
    suspend operator fun invoke(id: Long, text: String, title: String = "") {
        repository.updateTranscription(id, text, title)
    }
}
