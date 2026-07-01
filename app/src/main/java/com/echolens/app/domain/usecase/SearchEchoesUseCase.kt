package com.echolens.app.domain.usecase

import com.echolens.app.domain.model.Echo
import com.echolens.app.domain.repository.EchoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class SearchEchoesUseCase @Inject constructor(
    private val repository: EchoRepository
) {
    operator fun invoke(rawQuery: String): Flow<List<Echo>> {
        if (rawQuery.isBlank()) return flowOf(emptyList())
        val sanitised = rawQuery.trim()
            .replace(Regex("[^a-zA-Z0-9 ]"), "")
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { "$it*" }
        if (sanitised.isBlank()) return flowOf(emptyList())
        return repository.searchEchoes(sanitised)
    }
}
