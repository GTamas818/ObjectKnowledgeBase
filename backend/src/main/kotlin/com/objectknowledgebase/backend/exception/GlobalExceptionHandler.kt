package com.objectknowledgebase.backend.exception

import com.objectknowledgebase.backend.storage.StorageErrorType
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

        val status = when (e.type) {
            StorageErrorType.NOT_FOUND ->
                HttpStatus.NOT_FOUND

            StorageErrorType.UNSUPPORTED_MEDIA_TYPE ->
                HttpStatus.UNSUPPORTED_MEDIA_TYPE

            StorageErrorType.BAD_REQUEST ->
                HttpStatus.BAD_REQUEST

            StorageErrorType.CONFLICT ->
                HttpStatus.CONFLICT

            StorageErrorType.INSUFFICIENT_STORAGE ->
                HttpStatus.INSUFFICIENT_STORAGE

            StorageErrorType.IO_ERROR ->
                HttpStatus.INTERNAL_SERVER_ERROR

            StorageErrorType.INTERNAL_SERVER_ERROR ->
                HttpStatus.INTERNAL_SERVER_ERROR
        }

        return ResponseEntity
            .status(status)
            .body(
                ApiError(
                    timestamp = OffsetDateTime.now(),
                    status = status.value(),
                    error = status.reasonPhrase,
                    message = e.message ?: "Storage operation error"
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

    @ExceptionHandler(DocumentConflictException::class)
    fun handleDocumentConflictException(
        e: DocumentConflictException
    ): ResponseEntity<ApiError> {
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(
                ApiError(
                    timestamp = OffsetDateTime.now(),
                    status = 409,
                    error = "Conflict",
                    message = e.message ?: "Duplicate file names"
                )
            )
    }
}