package hu.bme.aut.arobjectdetection.java.data.dto

data class MobileKnowledgeResponse(
    val displayName: String,
    val description: String?,
    val documents: List<MobileDocumentResponse>
)