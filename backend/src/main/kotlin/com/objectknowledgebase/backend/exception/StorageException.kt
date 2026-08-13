package com.objectknowledgebase.backend.exception

import com.objectknowledgebase.backend.storage.StorageErrorType

class StorageException(
    val type: StorageErrorType,
    message: String,
    cause: Throwable? = null
): RuntimeException(message, cause)