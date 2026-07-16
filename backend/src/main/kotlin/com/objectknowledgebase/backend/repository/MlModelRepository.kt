package com.objectknowledgebase.backend.repository

import com.objectknowledgebase.backend.entity.MlModel
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface MlModelRepository : JpaRepository<MlModel, Long> {

    fun findByNameAndVersion(name: String, version: String): Optional<MlModel>

    fun existsByNameAndVersion(name: String, version: String): Boolean
}