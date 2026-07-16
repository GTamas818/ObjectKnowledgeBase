package com.objectknowledgebase.backend.entity

import jakarta.persistence.*
import java.time.OffsetDateTime

@Entity
@Table(name = "document")
class Document(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "knowledge_object_id", nullable = false)
    val knowledgeObject: KnowledgeObject,

    @Column(name = "original_file_name", nullable = false, length = 255)
    val originalFileName: String,

    @Column(name = "stored_file_name", nullable = false, length = 255)
    val storedFileName: String,

    @Column(name = "content_type", nullable = false, length = 100)
    val contentType: String,

    @Column(name = "file_size", nullable = false)
    val fileSize: Long,

    @Column(nullable = false)
    val uploadedAt: OffsetDateTime = OffsetDateTime.now()
)