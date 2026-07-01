package com.echolens.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "echoes")
data class EchoEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "audio_file_path")
    val audioFilePath: String,

    @ColumnInfo(name = "photo_file_path")
    val photoFilePath: String?,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @ColumnInfo(name = "latitude")
    val latitude: Double,

    @ColumnInfo(name = "longitude")
    val longitude: Double,

    @ColumnInfo(name = "address")
    val address: String,

    @ColumnInfo(name = "transcription")
    val transcription: String = "",

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "tagged_people")
    val taggedPeople: String = "[]",

    @ColumnInfo(name = "category")
    val category: String = "GENERAL",

    @ColumnInfo(name = "geofence_id")
    val geofenceId: String? = null,

    @ColumnInfo(name = "is_transcribed")
    val isTranscribed: Boolean = false
)
