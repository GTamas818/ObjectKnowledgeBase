package com.objectknowledgebase.backend.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.LocalDateTime
import java.time.OffsetDateTime

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ModelNotFoundException::class)
    fun handleModelNotFoundException(
        e: ModelNotFoundException
    ): ResponseEntity<ApiError> {
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(
                ApiError(
                    timestamp = OffsetDateTime.now(),
                    status = 404,
                    error = "Not Found",
                    message = e.message ?: "Model not found"
                )
            )
    }

    @ExceptionHandler(KnowledgeObjectNotFoundException::class)
    fun handleKnowledgeObjectNotFoundException(
        e: KnowledgeObjectNotFoundException
    ): ResponseEntity<ApiError> {
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(
                ApiError(
                    timestamp = OffsetDateTime.now(),
                    status = 404,
                    error = "Not Found",
                    message = e.message ?: "KnowledgeObject not found"
                )
            )
    }

    @ExceptionHandler(DuplicateResourceException::class)
    fun handleDuplicateResourceException(
        e: DuplicateResourceException
    ): ResponseEntity<ApiError> {
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(
                ApiError(
                    timestamp = OffsetDateTime.now(),
                    status = 409,
                    error = "Conflict",
                    message = e.message ?: "Duplicate resource"
                )
            )
    }

    @ExceptionHandler(ModelInUseException::class)
    fun handleModelInUseException(
        e: ModelInUseException
    ): ResponseEntity<ApiError> {
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(
                ApiError(
                    timestamp = OffsetDateTime.now(),
                    status = 409,
                    error = "Conflict",
                    message = e.message ?: "Model in use"
                )
            )
    }

    @ExceptionHandler(StorageException::class)
    fun handleStorageException(
        e: StorageException
    ): ResponseEntity<ApiError> {
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(
                ApiError(
                    timestamp = OffsetDateTime.now(),
                    status = 404,
                    error = "Not Found",
                    message = e.message ?: "File not found"
                )
            )
    }

    @ExceptionHandler(DocumentNotFoundException::class)
    fun handleDocumentNotFoundException(
        e: DocumentNotFoundException
    ): ResponseEntity<ApiError> {
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(
                ApiError(
                    timestamp = OffsetDateTime.now(),
                    status = 404,
                    error = "Not Found",
                    message = e.message ?: "Document not found"
                )
            )
    }
}