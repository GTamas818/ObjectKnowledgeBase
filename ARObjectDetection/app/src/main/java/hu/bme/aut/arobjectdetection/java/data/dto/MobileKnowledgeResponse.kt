/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.dto

data class MobileKnowledgeResponse(
    val label: String,
    val displayName: String,
    val description: String?,
    val documents: List<MobileDocumentResponse>
)