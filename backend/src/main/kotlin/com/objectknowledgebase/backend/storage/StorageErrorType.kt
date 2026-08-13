package com.objectknowledgebase.backend.storage

enum class StorageErrorType {
    NOT_FOUND,
    UNSUPPORTED_MEDIA_TYPE,
    BAD_REQUEST,
    CONFLICT,
    INSUFFICIENT_STORAGE,
    IO_ERROR,
    INTERNAL_SERVER_ERROR
}