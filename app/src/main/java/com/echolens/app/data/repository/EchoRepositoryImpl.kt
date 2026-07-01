package com.echolens.app.data.repository

import android.util.Log
import com.echolens.app.data.local.db.EchoDao
import com.echolens.app.data.local.db.converter.TypeConverters
import com.echolens.app.data.mapper.EchoMapper
import com.echolens.app.domain.model.Echo
import com.echolens.app.domain.repository.EchoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "EchoRepository"

@Singleton
class EchoRepositoryImpl @Inject constructor(
    private val dao: EchoDao,
    private val mapper: EchoMapper
) : EchoRepository {

    override fun getAllEchoes(): Flow<List<Echo>> =
        dao.getAllEchoes().map { list -> list.map(mapper::toDomain) }

    override fun observeEchoById(id: Long): Flow<Echo?> =
        dao.observeById(id).map { it?.let(mapper::toDomain) }

    override suspend fun getEchoById(id: Long): Echo? =
        dao.getById(id)?.let(mapper::toDomain)

    override suspend fun saveEcho(echo: Echo): Long {
        val entity = mapper.toEntity(echo)
        val id = dao.insert(entity)
        dao.insertFts(mapper.toFtsEntity(echo.title, echo.transcription, echo.address))
        return id
    }

    override suspend fun updateTranscription(id: Long, text: String, title: String) {
        Log.d(TAG, "updateTranscription: id=$id textLength=${text.length} title=$title")
        dao.updateTranscription(id, text)
        Log.d(TAG, "updateTranscription: dao.updateTranscription done")
        if (title.isNotBlank()) {
            dao.updateTitle(id, title)
            Log.d(TAG, "updateTranscription: dao.updateTitle done")
        }
        val echo = dao.getById(id) ?: run {
            Log.e(TAG, "updateTranscription: getById($id) returned null — cannot update FTS")
            return
        }
        Log.d(TAG, "updateTranscription: echo from DB isTranscribed=${echo.isTranscribed} transcription=${echo.transcription.take(50)}")
        if (text.isNotBlank()) {
            dao.deleteFts(id)
            dao.insertFts(mapper.toFtsEntity(echo.title, text, echo.address))
            Log.d(TAG, "updateTranscription: FTS updated successfully")
        } else {
            Log.d(TAG, "updateTranscription: blank transcription — skipping FTS update")
        }
    }

    override suspend fun updatePeople(id: Long, people: List<String>) {
        dao.updateTaggedPeople(id, TypeConverters().fromList(people))
    }

    override suspend fun deleteEcho(id: Long) {
        dao.delete(id)
        dao.deleteFts(id)
    }

    override fun searchEchoes(query: String): Flow<List<Echo>> =
        dao.search(query).map { list -> list.map(mapper::toDomain) }

    override suspend fun getAllGeofenceIds(): List<String> = dao.getAllGeofenceIds()

    override suspend fun deleteAll() {
        dao.deleteAll()
        dao.deleteAllFts()
    }
}
