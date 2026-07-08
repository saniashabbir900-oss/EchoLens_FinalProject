package com.echolens.app.domain.repository

import com.echolens.app.domain.model.Echo
import kotlinx.coroutines.flow.Flow

interface EchoRepository {
    fun getAllEchoes(): Flow<List<Echo>>
    fun observeEchoById(id: Long): Flow<Echo?>
    suspend fun getEchoById(id: Long): Echo?
    suspend fun saveEcho(echo: Echo): Long
    suspend fun updateTranscription(id: Long, text: String, title: String)
    suspend fun updatePeople(id: Long, people: List<String>)
    suspend fun deleteEcho(id: Long)
    fun searchEchoes(query: String): Flow<List<Echo>>
    suspend fun getAllGeofenceIds(): List<String>
    suspend fun deleteAll()
}
