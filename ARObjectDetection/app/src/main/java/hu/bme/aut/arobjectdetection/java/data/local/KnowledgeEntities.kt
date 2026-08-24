/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.Embedded

@Entity(tableName = "knowledge_objects")
data class KnowledgeObjectEntity(
    @PrimaryKey
    val label: String,
    val displayName: String,
    val description: String?
)

@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = KnowledgeObjectEntity::class,
            parentColumns = ["label"],
            childColumns = ["objectLabel"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["objectLabel"])]
)
data class DocumentEntity(
    @PrimaryKey
    val id: Long,
    val objectLabel: String,
    val fileName: String,
    val downloadUrl: String
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey
    val id: Int,
    val modelName: String,
    val modelVersion: String,
    val lastSyncTimestamp: Long = 0
)

data class KnowledgeWithDocuments(
    @Embedded
    val knowledgeObject: KnowledgeObjectEntity,
    @Relation(
        parentColumn = "label",
        entityColumn = "objectLabel"
    )
    val documents: List<DocumentEntity>
)
