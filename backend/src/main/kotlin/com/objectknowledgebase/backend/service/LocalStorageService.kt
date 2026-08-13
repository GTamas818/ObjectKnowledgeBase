package com.objectknowledgebase.backend.service

import com.objectknowledgebase.backend.exception.StorageException
import com.objectknowledgebase.backend.storage.StorageErrorType
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.FileSystemResource
import org.springframework.core.io.Resource
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.*

@Service
class LocalStorageService(
    @Value("\${storage.upload-dir:uploads}")
    private val uploadDir: String
) : StorageService {

    private val uploadPath: Path = Paths.get(uploadDir).toAbsolutePath()

    init {
        Files.createDirectories(uploadPath)
    }

    override fun store(file: MultipartFile): String {
        if (file.isEmpty) {
            throw StorageException(
                type = StorageErrorType.BAD_REQUEST,
                "Cannot store empty file."
            )
        }

        val originalFileName =
            Paths.get(file.originalFilename ?: "unknown")
                .fileName
                .toString()

        val storedFileName =
            "${UUID.randomUUID()}_$originalFileName"

        val targetPath = uploadPath.resolve(storedFileName)

        try {
            file.inputStream.use { input ->
                Files.copy(input, targetPath, StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: IOException) {
            throw StorageException(
                type = StorageErrorType.IO_ERROR,
                message = "Could not store file.",
                cause = e
            )
        }

        return storedFileName
    }

    override fun load(fileName: String): Resource {
        val targetPath = uploadPath.resolve(fileName)   //.normalize()

        if (!targetPath.toAbsolutePath().startsWith(uploadPath.toAbsolutePath())) {
            throw StorageException(
                type = StorageErrorType.BAD_REQUEST,
                "Cannot read file outside upload directory."
            )
        }

        if (!Files.exists(targetPath)) {
            throw StorageException(
                type = StorageErrorType.NOT_FOUND,
                "File not found: $fileName."
            )
        }

        return FileSystemResource(targetPath)
    }

    override fun delete(fileName: String) {
        val targetPath = uploadPath.resolve(fileName)   //.normalize()

        if (!targetPath.toAbsolutePath().startsWith(uploadPath.toAbsolutePath())) {
            throw StorageException(
                type = StorageErrorType.BAD_REQUEST,
                "Cannot delete file outside upload directory."
            )
        }

        Files.deleteIfExists(targetPath)
    }

    override fun isAvailable(): Boolean {
        return Files.exists(uploadPath)
                && Files.isDirectory(uploadPath)
                && Files.isWritable(uploadPath)
    }
}
