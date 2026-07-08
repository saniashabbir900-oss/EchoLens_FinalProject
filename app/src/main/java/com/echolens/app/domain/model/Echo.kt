package com.echolens.app.domain.model

data class Echo(
    val id: Long = 0,
    val audioFilePath: String,
    val photoFilePath: String?,
    val timestamp: Long,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val transcription: String = "",
    val title: String,
    val taggedPeople: List<String> = emptyList(),
    val category: EchoCategory = EchoCategory.GENERAL,
    val geofenceId: String? = null,
    val isTranscribed: Boolean = false
)
