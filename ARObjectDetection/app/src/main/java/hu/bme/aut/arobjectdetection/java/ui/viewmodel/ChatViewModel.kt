/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import hu.bme.aut.arobjectdetection.java.data.ai.AiChatService
import hu.bme.aut.arobjectdetection.java.data.ai.ChatMessage
import hu.bme.aut.arobjectdetection.ml.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel for the AI Chat screen.
 * Handles document context extraction and message flow.
 */
class ChatViewModel(
    private val aiChatService: AiChatService,
    val displayName: String,
    private val description: String?,
    private val documentPaths: List<String>,
    private val context: Context
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _isLoading = MutableStateFlow(value = false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    private val _isExtracting = MutableStateFlow(value = true)
    val isExtracting: StateFlow<Boolean> = _isExtracting

    private var contextText: String = ""

    init {
        prepareContext()
    }

    /**
     * Extracts text from all provided document paths to build the AI context.
     */
    private fun prepareContext() {
        viewModelScope.launch {
            _isExtracting.value = true
            val sb = StringBuilder()
            sb.append(context.getString(R.string.ai_chat_context_object, displayName)).append("\n")
            sb.append(context.getString(R.string.ai_chat_context_description, description ?: context.getString(R.string.ai_chat_context_no_description))).append("\n\n")
            
            documentPaths.forEach { path ->
                val file = File(path)
                if (file.exists()) {
                    Log.d("ChatViewModel", "Extracting text from: ${file.name}")
                    val text = aiChatService.extractTextFromFile(file)
                    if (text.isNotBlank()) {
                        Log.d("ChatViewModel", "Successfully extracted ${text.length} chars from ${file.name}")
                        sb.append(context.getString(R.string.ai_chat_context_doc_header, file.name)).append("\n")
                        sb.append(text).append("\n\n")
                    } else {
                        Log.w("ChatViewModel", "Extracted text is blank for ${file.name}")
                    }
                } else {
                    Log.e("ChatViewModel", "File does not exist: $path")
                }
            }
            
            contextText = sb.toString()
            _isExtracting.value = false
            
            // Add a welcoming message from the AI
            _messages.value = listOf(
                ChatMessage(context.getString(R.string.ai_chat_welcome_message, displayName), "model")
            )
        }
    }

    /**
     * Sends a user message and gets a response from Gemini.
     */
    fun sendMessage(text: String) {
        if (text.isBlank() || _isLoading.value || _isExtracting.value) return

        val userMessage = ChatMessage(text, "user")
        _messages.value += userMessage
        
        _isLoading.value = true
        viewModelScope.launch {
            // History is passed as is, AiChatService will now handle the context via systemInstruction
            val responseText = aiChatService.getResponse(text, _messages.value.dropLast(1), contextText)
            val aiMessage = ChatMessage(responseText, "model")
            _messages.value += aiMessage
            _isLoading.value = false
        }
    }
}

/**
 * Factory for ChatViewModel to inject parameters.
 */
class ChatViewModelFactory(
    private val aiChatService: AiChatService,
    private val displayName: String,
    private val description: String?,
    private val documentPaths: List<String>,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatViewModel(aiChatService, displayName, description, documentPaths, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
