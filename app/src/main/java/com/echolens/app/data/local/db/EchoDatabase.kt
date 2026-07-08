package com.echolens.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.echolens.app.data.local.db.converter.TypeConverters as EchoTypeConverters
import com.echolens.app.data.local.db.entity.EchoEntity
import com.echolens.app.data.local.db.entity.EchoFtsEntity

@Database(
    entities = [EchoEntity::class, EchoFtsEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(EchoTypeConverters::class)
abstract class EchoDatabase : RoomDatabase() {
    abstract fun echoDao(): EchoDao

    companion object {
        const val DATABASE_NAME = "echolens.db"
    }
}
