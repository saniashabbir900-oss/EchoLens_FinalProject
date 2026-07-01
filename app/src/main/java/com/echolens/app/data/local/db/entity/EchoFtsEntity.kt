package com.echolens.app.data.local.db.entity

import androidx.room.Entity
import androidx.room.Fts4

@Fts4(tokenizer = "porter")
@Entity(tableName = "echoes_fts")
data class EchoFtsEntity(
    val title: String = "",
    val transcription: String = "",
    val address: String = ""
)
