package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.dto.response.DashboardResponse
import com.objectknowledgebase.backend.entity.Document
import com.objectknowledgebase.backend.mapper.DocumentMapper
import com.objectknowledgebase.backend.repository.DocumentRepository
import com.objectknowledgebase.backend.repository.KnowledgeObjectRepository
import com.objectknowledgebase.backend.repository.MlModelRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import javax.sql.DataSource

@Service
class DashboardService(
    private val mlModelRepository: MlModelRepository,
    private val knowledgeObjectRepository: KnowledgeObjectRepository,
    private val documentRepository: DocumentRepository,
    private val documentMapper: DocumentMapper,
    private val storageService: StorageService,
    private val dataSource: DataSource
) {
    @Transactional(readOnly = true)
    fun getDashboard(): DashboardResponse {
        return DashboardResponse(
            mlModelRepository.count(),
            knowledgeObjectRepository.count(),
            documentRepository.count(),
            documentMapper.toResponseList(getRecentDocuments()),
            true,
            isDatabaseAvailable(),
            storageService.isAvailable()
        )
    }

    @Transactional(readOnly = true)
    fun getRecentDocuments(): List<Document> {
        return documentRepository.findTop5ByOrderByUploadedAtDesc()
    }

    @Transactional(readOnly = true)
    fun isDatabaseAvailable(): Boolean {
        try {
            dataSource.connection.use {}
            return true
        } catch (ex: Exception) {
            return false
        }
    }
}