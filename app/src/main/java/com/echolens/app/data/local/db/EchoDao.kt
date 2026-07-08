package com.echolens.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.echolens.app.data.local.db.entity.EchoEntity
import com.echolens.app.data.local.db.entity.EchoFtsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EchoDao {

    @Query("SELECT * FROM echoes ORDER BY timestamp DESC")
    fun getAllEchoes(): Flow<List<EchoEntity>>

    @Query("SELECT * FROM echoes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): EchoEntity?

    @Query("SELECT * FROM echoes WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<EchoEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: EchoEntity): Long

    @Query("UPDATE echoes SET transcription = :text, is_transcribed = 1 WHERE id = :id")
    suspend fun updateTranscription(id: Long, text: String)

    @Query("UPDATE echoes SET title = :title WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String)

    @Query("UPDATE echoes SET tagged_people = :people WHERE id = :id")
    suspend fun updateTaggedPeople(id: Long, people: String)

    @Query("DELETE FROM echoes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM echoes")
    suspend fun deleteAll()

    @Query("SELECT geofence_id FROM echoes WHERE geofence_id IS NOT NULL")
    suspend fun getAllGeofenceIds(): List<String>

    @Query(
        """
        SELECT * FROM echoes
        WHERE id IN (SELECT rowid FROM echoes_fts WHERE echoes_fts MATCH :query)
        ORDER BY timestamp DESC
        """
    )
    fun search(query: String): Flow<List<EchoEntity>>

    // FTS table operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFts(entity: EchoFtsEntity)

    @Query("DELETE FROM echoes_fts WHERE rowid = :id")
    suspend fun deleteFts(id: Long)

    @Query("DELETE FROM echoes_fts")
    suspend fun deleteAllFts()
}
