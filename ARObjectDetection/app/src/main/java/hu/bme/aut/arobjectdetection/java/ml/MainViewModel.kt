/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.ml

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import hu.bme.aut.arobjectdetection.java.data.ai.AiChatService
import hu.bme.aut.arobjectdetection.java.data.ai.ChatMessage
import hu.bme.aut.arobjectdetection.java.data.ai.SpeechManager
import hu.bme.aut.arobjectdetection.java.data.dto.MobileKnowledgeResponse
import hu.bme.aut.arobjectdetection.java.data.repository.KnowledgeRepository
import hu.bme.aut.arobjectdetection.java.data.settings.SettingsRepository
import hu.bme.aut.arobjectdetection.java.data.storage.DocumentStorage
import hu.bme.aut.arobjectdetection.ml.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: KnowledgeRepository = KnowledgeRepository.getInstance()
) : ViewModel() {

    var isScanning by mutableStateOf(false)
        private set

    var canReset by mutableStateOf(false)
        private set

    var snackbarMessage by mutableStateOf<String?>(null)
        private set

    var detectedLabels by mutableStateOf(setOf<String>())
        private set

    var displayNameMap by mutableStateOf(mapOf<String, String>())
        private set

    var knowledgeMap by mutableStateOf(mapOf<String, MobileKnowledgeResponse>())
        private set

    var thumbnailMap by mutableStateOf(mapOf<String, Bitmap>())
        private set

    var objectContextMap by mutableStateOf(mapOf<String, String>())
        private set

    var selectedLabel by mutableStateOf<String?>(null)
        private set

    var selectedObjectScreenPosition by mutableStateOf<Offset?>(null)
        private set

    var trackingStable by mutableStateOf(false)
        private set

    // Hand Landmarker State
    var handLandmarkerResult by mutableStateOf<HandLandmarkerResult?>(null)
        private set

    var handImageHeight by mutableStateOf(1)
        private set

    var handImageWidth by mutableStateOf(1)
        private set

    fun updateHandResults(result: HandLandmarkerResult?, height: Int, width: Int) {
        handLandmarkerResult = result
        handImageHeight = height
        handImageWidth = width
    }

    // Voice Assistant State
    var isListening by mutableStateOf(false)
        private set

    var isThinking by mutableStateOf(false)
        private set

    var isSpeaking by mutableStateOf(false)
        private set

    var voiceMessageHistory by mutableStateOf(listOf<ChatMessage>())
        private set

    private var speechManager: SpeechManager? = null
    private var aiChatService: AiChatService? = null

    private var onScanTriggered: (() -> Unit)? = null
    private var onResetTriggered: (() -> Unit)? = null

    fun setOnScanTriggered(action: () -> Unit) {
        onScanTriggered = action
    }

    fun setOnResetTriggered(action: () -> Unit) {
        onResetTriggered = action
    }

    fun triggerScan() {
        if (!isScanning) {
            onScanTriggered?.invoke()
        }
    }

    fun triggerReset() {
        onResetTriggered?.invoke()
        clearDetectedLabels()
    }

    fun addDetectedLabel(label: String) {
        detectedLabels = detectedLabels + label
    }

    fun addThumbnail(label: String, bitmap: Bitmap) {
        thumbnailMap = thumbnailMap + (label to bitmap)
    }

    fun fetchKnowledge(label: String, name: String, version: String) {
        if (knowledgeMap.containsKey(label)) return

        viewModelScope.launch {
            try {
                val result = repository.getKnowledge(name, version, label)
                val response = result.data
                displayNameMap = displayNameMap + (label to response.displayName)
                knowledgeMap = knowledgeMap + (label to response)

                val sb = StringBuilder()
                sb.append("Object: ").append(response.displayName).append("\n")
                sb.append("Description: ").append(response.description ?: "No description").append("\n\n")
                objectContextMap = objectContextMap + (label to sb.toString())
            } catch (e: Exception) {
                // Silently fail, AR will use the raw label
            }
        }
    }

    fun fetchKnowledge(context: Context, label: String, name: String, version: String) {
        if (knowledgeMap.containsKey(label)) {
            if (!objectContextMap.containsKey(label)) {
                // Background download if missing
            }
            return
        }

        viewModelScope.launch {
            try {
                val result = repository.getKnowledge(name, version, label)
                val response = result.data
                displayNameMap = displayNameMap + (label to response.displayName)
                knowledgeMap = knowledgeMap + (label to response)

                val sb = StringBuilder()
                sb.append("Object: ").append(response.displayName).append("\n")
                sb.append("Description: ").append(response.description ?: "No description").append("\n\n")

                val storage = DocumentStorage(context)
                val aiService = AiChatService(context)

                response.documents.forEach { doc ->
                    try {
                        val file = repository.downloadDocument(doc.id, doc.fileName, storage)
                        val text = aiService.extractTextFromFile(file)
                        if (text.isNotBlank()) {
                            sb.append("--- Document: ${doc.fileName} ---\n")
                            sb.append(text).append("\n\n")
                        }
                    } catch (e: Exception) {
                        Log.e("MainViewModel", "Failed to download/extract doc ${doc.fileName}", e)
                    }
                }

                objectContextMap = objectContextMap + (label to sb.toString())
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    fun selectLabel(label: String?) {
        selectedLabel = label
        if (label == null) {
            selectedObjectScreenPosition = null
        }
        stopVoiceAssistant()
        voiceMessageHistory = emptyList()
    }

    fun updateSelectedObjectPosition(position: Offset?) {
        selectedObjectScreenPosition = position
    }

    fun clearDetectedLabels() {
        detectedLabels = emptySet()
        displayNameMap = emptyMap()
        knowledgeMap = emptyMap()
        thumbnailMap = emptyMap()
        objectContextMap = emptyMap()
        selectedLabel = null
        selectedObjectScreenPosition = null
        stopVoiceAssistant()
        voiceMessageHistory = emptyList()
    }

    fun setScanningActive(active: Boolean) {
        isScanning = active
    }

    fun setResetEnabled(enabled: Boolean) {
        canReset = enabled
    }

    fun updateTrackingStability(stable: Boolean) {
        trackingStable = stable
    }

    fun showSnackbar(message: String) {
        snackbarMessage = message
    }

    fun clearSnackbar() {
        snackbarMessage = null
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun startVoiceAssistant(context: Context, label: String) {
        if (isListening || isThinking || isSpeaking) {
            stopVoiceAssistant()
            return
        }

        if (speechManager == null) {
            speechManager = SpeechManager(context)
            speechManager?.setSpeechStateListener { _, speaking ->
                isSpeaking = speaking
            }
        }
        if (aiChatService == null) {
            aiChatService = AiChatService(context)
        }

        val settingsRepo = SettingsRepository(context)

        viewModelScope.launch {
            val aiMode = settingsRepo.aiMode.first()
            val hasInternet = isNetworkAvailable(context)

            if (aiMode == "OFFLINE_ONLY" || !hasInternet) {
                val warningRes = if (aiMode == "OFFLINE_ONLY") {
                    R.string.voice_assistant_offline_warning
                } else {
                    R.string.voice_assistant_no_internet_warning
                }
                val warningText = context.getString(warningRes)
                isSpeaking = true
                speechManager?.speak(warningText, System.currentTimeMillis().toString())
                return@launch
            }

            val displayName = displayNameMap[label] ?: label

            if (voiceMessageHistory.isEmpty()) {
                voiceMessageHistory = listOf(
                    ChatMessage("Hello! I am your AR assistant for $displayName. How can I help you?", "model")
                )
            }

            var recognitionActive = true
            isListening = true
            speechManager?.startListening(
                onResult = { text ->
                    recognitionActive = false
                    isListening = false
                    isThinking = true
                    val userMsg = ChatMessage(text, "user")
                    voiceMessageHistory = voiceMessageHistory + userMsg

                    viewModelScope.launch {
                        // Ensure context includes downloaded and extracted documents
                        var contextText = objectContextMap[label]
                        if (contextText.isNullOrBlank()) {
                            val sb = StringBuilder()
                            sb.append("Object: ").append(displayName).append("\n")
                            sb.append("Description: ").append(knowledgeMap[label]?.description ?: "No description").append("\n\n")

                            val knowledge = knowledgeMap[label]
                            if (knowledge != null && knowledge.documents.isNotEmpty()) {
                                val storage = DocumentStorage(context)
                                val aiServiceInstance = AiChatService(context)
                                knowledge.documents.forEach { doc ->
                                    try {
                                        val file = repository.downloadDocument(doc.id, doc.fileName, storage)
                                        val docText = aiServiceInstance.extractTextFromFile(file)
                                        if (docText.isNotBlank()) {
                                            sb.append("--- Document: ${doc.fileName} ---\n")
                                            sb.append(docText).append("\n\n")
                                        }
                                    } catch (e: Exception) {
                                        Log.e("MainViewModel", "Failed to download/extract doc ${doc.fileName}", e)
                                    }
                                }
                            }
                            contextText = sb.toString()
                            objectContextMap = objectContextMap + (label to contextText)
                        }

                        val response = aiChatService?.getResponse(
                            message = text,
                            history = voiceMessageHistory.dropLast(1),
                            contextText = contextText,
                            aiMode = "AUTO",
                            allowFallback = false
                        )
                        val modelText = response?.text ?: context.getString(R.string.voice_assistant_not_available)
                        val aiMsg = ChatMessage(modelText, "model", source = response?.source ?: "Gemini (Cloud)")
                        voiceMessageHistory = voiceMessageHistory + aiMsg
                        isThinking = false
                        isSpeaking = true
                        speechManager?.speak(modelText, System.currentTimeMillis().toString())
                    }
                },
                onError = { _ ->
                    recognitionActive = false
                    isListening = false
                    isThinking = false
                    isSpeaking = true
                    val errorText = context.getString(R.string.voice_assistant_not_available)
                    speechManager?.speak(errorText, System.currentTimeMillis().toString())
                },
                onStateChange = { active ->
                    if (recognitionActive) {
                        isListening = active
                    }
                }
            )
        }
    }

    fun stopVoiceAssistant() {
        speechManager?.stopListening()
        speechManager?.stopSpeaking()
        isListening = false
        isThinking = false
        isSpeaking = false
    }

    override fun onCleared() {
        super.onCleared()
        speechManager?.shutdown()
    }
}
