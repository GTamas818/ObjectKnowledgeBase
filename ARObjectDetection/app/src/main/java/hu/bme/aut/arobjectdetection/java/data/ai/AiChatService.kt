/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.compose.ui.res.stringResource
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import hu.bme.aut.arobjectdetection.ml.BuildConfig
import hu.bme.aut.arobjectdetection.ml.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Service to handle AI interactions using Google Gemini (Cloud) and local Gemma (Offline Fallback).
 */
class AiChatService(private val context: Context) {

    private val apiKey = BuildConfig.GEMINI_API_KEY
    private var llmInference: LlmInference? = null

    init {
        // Initialize PDFBox for Android
        PDFBoxResourceLoader.init(context)
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = (context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager) ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        Log.d("AiChatService", "isNetworkAvailable: $hasInternet")
        return hasInternet
    }

    private fun getLlmInference(): LlmInference? {
        if (llmInference == null) {
            try {
                val modelFile = File(context.filesDir, "Gemma3-1B-IT_multi-prefill-seq_q4_block128_ekv4096.task")
                val activeFile = if (modelFile.exists()) {
                    modelFile
                } else {
                    File(context.getExternalFilesDir(null), "Gemma3-1B-IT_multi-prefill-seq_q4_block128_ekv4096.task")
                }
                
                if (activeFile.exists()) {
                    val options = LlmInference.LlmInferenceOptions.builder()
                        .setModelPath(activeFile.absolutePath)
                        .setMaxTokens(4096)
                        .build()
                    llmInference = LlmInference.createFromOptions(context, options)
                    Log.d("AiChatService", "Local Gemma model loaded successfully from ${activeFile.absolutePath}")
                } else {
                    Log.w("AiChatService", "Local Gemma model file not found on device.")
                }
            } catch (e: Exception) {
                Log.e("AiChatService", "Error initializing local Gemma model", e)
            }
        }
        return llmInference
    }

    /**
     * Creates a GenerativeModel with a specific system instruction.
     */
    private fun createModel(systemInstruction: String): GenerativeModel {
        return GenerativeModel(
            modelName = "gemini-3.6-flash",
            apiKey = apiKey,
            systemInstruction = content { 
                text(systemInstruction) 
            }
        )
    }

    /**
     * Sends a message using Gemini cloud if online, with fallback to local Gemma (offline).
     */
    suspend fun getResponse(
        message: String, 
        history: List<ChatMessage>, 
        contextText: String,
        aiMode: String = "AUTO"
    ): AiResponse = withContext(Dispatchers.IO) {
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

        // 1. Try Gemini Cloud if online AND aiMode is "AUTO"
        if (aiMode == "AUTO" && isNetworkAvailable()) {
            try {
                val model = createModel(systemInstruction)
                val chat = model.startChat(
                    history = history.map { 
                        content(it.role) { text(it.text) }
                    }
                )
                
                val response = chat.sendMessage(message)
                val textResponse = response.text ?: context.getString(R.string.ai_chat_error_no_response)
                return@withContext AiResponse(textResponse, "Gemini (Cloud)")
            } catch (e: Exception) {
                Log.w("AiChatService", "Gemini cloud call failed, falling back to local Gemma", e)
            }
        } else {
            Log.d("AiChatService", "AI mode is $aiMode or device is offline. Using local Gemma.")
        }

        // 2. Fallback to Local Gemma
        try {
            val inference = getLlmInference()
            if (inference != null) {
                val prompt = buildString {
                    append("System:\n").append(systemInstruction).append("\n\n")
                    history.forEach { msg ->
                        append(if (msg.role == "user") "User: " else "Assistant: ").append(msg.text).append("\n")
                    }
                    append("User: ").append(message).append("\nAssistant:")
                }
                
                // Pre-check token count or prompt length to prevent native crash (SIGABRT) when input is too long
                val tokenCount = try {
                    inference.sizeInTokens(prompt)
                } catch (_: Exception) {
                    prompt.length / 3
                }

                if (tokenCount > 4096 || prompt.length > 15000) {
                    Log.w("AiChatService", "Context too large for local Gemma: tokens=$tokenCount, length=${prompt.length}")
                    return@withContext AiResponse(context.getString(R.string.ai_chat_context_overflow), "Error")
                }

                val localResponse = inference.generateResponse(prompt)
                if (!localResponse.isNullOrBlank()) {
                    return@withContext AiResponse(localResponse, "Gemma (Offline)")
                }
            }
            
            // If local model is not available or returned blank
            val fallbackMsg = if (isNetworkAvailable()) {
                context.getString(R.string.ai_chat_error_no_response)
            } else {
                "Offline: Local Gemma model is not found on device storage."
            }
            AiResponse(fallbackMsg, "Offline (No Model)")
        } catch (e: Exception) {
            Log.e("AiChatService", "Local Gemma inference error", e)
            AiResponse("Error executing local model: ${e.localizedMessage}", "Error")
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
 * Data class representing AI response text and its source.
 */
data class AiResponse(
    val text: String,
    val source: String
)

/**
 * Simple data class for chat messages.
 */
data class ChatMessage(
    val text: String,
    val role: String, // "user" or "model"
    val timestamp: Long = System.currentTimeMillis(),
    val source: String = "Gemini (Cloud)"
)
