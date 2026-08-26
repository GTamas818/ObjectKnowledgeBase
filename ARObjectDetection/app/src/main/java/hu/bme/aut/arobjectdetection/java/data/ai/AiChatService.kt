/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.ai

import android.content.Context
import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import hu.bme.aut.arobjectdetection.ml.BuildConfig
import hu.bme.aut.arobjectdetection.ml.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Service to handle AI interactions using Google Gemini and document processing.
 */
class AiChatService(private val context: Context) {

    private val apiKey = BuildConfig.GEMINI_API_KEY

    init {
        // Initialize PDFBox for Android
        PDFBoxResourceLoader.init(context)
    }

    /**
     * Creates a GenerativeModel with a specific system instruction.
     */
    private fun createModel(systemInstruction: String): GenerativeModel {
        return GenerativeModel(
            modelName = "gemini-3.6-flash",
            apiKey = apiKey,
            systemInstruction = content { text(systemInstruction) }
        )
    }

    /**
     * Sends a message to Gemini using a chat session initialized with context.
     * The history should NOT contain the system instruction as it's now in the model definition.
     */
    suspend fun getResponse(
        message: String, 
        history: List<ChatMessage>, 
        contextText: String
    ): String = withContext(Dispatchers.IO) {
        val systemInstruction = """
            You are an AI Expert Assistant for an Augmented Reality application.
            Your goal is to help users understand detected objects using the provided technical documentation.
            
            GUIDELINES:
            1. Use ONLY the provided CONTEXT to answer the user's question.
            2. If the context doesn't contain the answer, politely state that the information is not available in the documents.
            3. Be concise and professional.
            4. If the user asks about the object's maintenance or safety, prioritize that information.
            
            CONTEXT:
            $contextText
        """.trimIndent()

        try {
            val model = createModel(systemInstruction)
            val chat = model.startChat(
                history = history.map { 
                    content(it.role) { text(it.text) }
                }
            )
            
            val response = chat.sendMessage(message)
            response.text ?: context.getString(R.string.ai_chat_error_no_response)
        } catch (e: Exception) {
            Log.e("AiChatService", "Gemini error", e)
            context.getString(R.string.ai_chat_error_communication, e.localizedMessage)
        }
    }

    /**
     * Extracts text from a local PDF or TXT file.
     */
    suspend fun extractTextFromFile(file: File): String = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext ""
        
        return@withContext try {
            when (file.extension.lowercase()) {
                "pdf" -> {
                    val document = PDDocument.load(file)
                    val stripper = PDFTextStripper()
                    val text = stripper.getText(document)
                    document.close()
                    text
                }
                "txt" -> file.readText()
                else -> ""
            }
        } catch (e: Exception) {
            Log.e("AiChatService", "Extraction error for ${file.name}", e)
            ""
        }
    }
}

/**
 * Simple data class for chat messages.
 */
data class ChatMessage(
    val text: String,
    val role: String, // "user" or "model"
    val timestamp: Long = System.currentTimeMillis()
)
