package com.objectknowledgebase.backend.repository

import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.entity.KnowledgeObject
import org.springframework.data.jpa.repository.JpaRepository

interface DocumentRepository : JpaRepository<Document, Long> {

    fun findAllByKnowledgeObject(
        knowledgeObject: KnowledgeObject
    ): List<Document>

    fun findAllByKnowledgeObjectId(
        knowledgeObjectId: Long
    ): List<Document>

    fun findTop5ByOrderByUploadedAtDesc(): List<Document>

    fun existsByKnowledgeObjectAndOriginalFileName(
        knowledgeObject: KnowledgeObject,
        originalFileName: String
    ): Boolean
}