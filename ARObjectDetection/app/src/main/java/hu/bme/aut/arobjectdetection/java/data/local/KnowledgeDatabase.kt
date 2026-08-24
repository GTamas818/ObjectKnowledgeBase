/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [KnowledgeObjectEntity::class, DocumentEntity::class, SyncMetadataEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KnowledgeDatabase : RoomDatabase() {

    abstract fun knowledgeDao(): KnowledgeDao

    companion object {
        @Volatile
        private var INSTANCE: KnowledgeDatabase? = null

        fun getDatabase(context: Context): KnowledgeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KnowledgeDatabase::class.java,
                    "knowledge_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
