/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/**
 * Manages Speech-to-Text (STT) and Text-to-Speech (TTS) functionality.
 */
class SpeechManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isTtsInitialized = false
    private var onSpeechStateChange: ((String?, Boolean) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = Locale.getDefault()
                val result = tts?.setLanguage(locale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e("SpeechManager", "TTS language not supported: $locale")
                } else {
                    isTtsInitialized = true
                    setupTtsListener()
                }
            } else {
                Log.e("SpeechManager", "TTS initialization failed")
            }
        }
    }

    private fun setupTtsListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onSpeechStateChange?.invoke(utteranceId, true)
            }

            override fun onDone(utteranceId: String?) {
                onSpeechStateChange?.invoke(utteranceId, false)
            }

            override fun onError(utteranceId: String?) {
                onSpeechStateChange?.invoke(utteranceId, false)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?, errorCode: Int) {
                onSpeechStateChange?.invoke(utteranceId, false)
            }
        })
    }

    /**
     * Sets a callback for speech state changes (start/stop reading).
     */
    fun setSpeechStateListener(listener: (String?, Boolean) -> Unit) {
        onSpeechStateChange = listener
    }

    /**
     * Reads the provided text aloud.
     */
    fun speak(text: String, utteranceId: String) {
        if (isTtsInitialized) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    /**
     * Stops the current speech.
     */
    fun stopSpeaking() {
        tts?.stop()
    }

    /**
     * Starts listening for voice input.
     */
    fun startListening(onResult: (String) -> Unit, onError: (Int) -> Unit, onStateChange: (Boolean) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError(SpeechRecognizer.ERROR_CLIENT)
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onStateChange(true)
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    onStateChange(false)
                }
                override fun onError(error: Int) {
                    onStateChange(false)
                    onError(error)
                }
                override fun onResults(results: Bundle?) {
                    val data = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!data.isNullOrEmpty()) {
                        onResult(data[0])
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }
        speechRecognizer?.startListening(intent)
    }

    /**
     * Stops listening for voice input.
     */
    fun stopListening() {
        speechRecognizer?.stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    /**
     * Shuts down resources.
     */
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
    }
}
