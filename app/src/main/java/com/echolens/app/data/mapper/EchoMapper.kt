package com.echolens.app.data.mapper

import com.echolens.app.data.local.db.entity.EchoEntity
import com.echolens.app.data.local.db.entity.EchoFtsEntity
import com.echolens.app.domain.model.Echo
import com.echolens.app.domain.model.EchoCategory
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EchoMapper @Inject constructor() {

    private val gson = Gson()

    fun toDomain(entity: EchoEntity): Echo = Echo(
        id = entity.id,
        audioFilePath = entity.audioFilePath,
        photoFilePath = entity.photoFilePath,
        timestamp = entity.timestamp,
        latitude = entity.latitude,
        longitude = entity.longitude,
        address = entity.address,
        transcription = entity.transcription,
        title = entity.title,
        taggedPeople = parseList(entity.taggedPeople),
        category = runCatching { EchoCategory.valueOf(entity.category) }.getOrDefault(EchoCategory.GENERAL),
        geofenceId = entity.geofenceId,
        isTranscribed = entity.isTranscribed
    )

    fun toEntity(domain: Echo): EchoEntity = EchoEntity(
        id = domain.id,
        audioFilePath = domain.audioFilePath,
        photoFilePath = domain.photoFilePath,
        timestamp = domain.timestamp,
        latitude = domain.latitude,
        longitude = domain.longitude,
        address = domain.address,
        transcription = domain.transcription,
        title = domain.title,
        taggedPeople = gson.toJson(domain.taggedPeople),
        category = domain.category.name,
        geofenceId = domain.geofenceId,
        isTranscribed = domain.isTranscribed
    )

    fun toFtsEntity(title: String, transcription: String, address: String): EchoFtsEntity =
        EchoFtsEntity(title = title, transcription = transcription, address = address)

    private fun parseList(json: String): List<String> = runCatching {
        val type = object : TypeToken<List<String>>() {}.type
        gson.fromJson<List<String>>(json, type)
    }.getOrDefault(emptyList())
}
