package com.objectknowledgebase.backend.exception

class ModelNotFoundException(
    message: String
): RuntimeException(message) {}