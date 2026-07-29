package com.objectknowledgebase.backend.service

import org.springframework.core.io.Resource
import org.springframework.web.multipart.MultipartFile

interface StorageService {

    fun store(file: MultipartFile): String

    fun load(fileName: String): Resource

    fun delete(fileName: String)

    fun isAvailable(): Boolean
}