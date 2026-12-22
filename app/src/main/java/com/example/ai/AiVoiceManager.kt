package com.example.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * On-device SpeechRecognizer and TextToSpeech controller for optional voice input/output.
 * Only activates listening when the user explicitly taps the mic button and grants RECORD_AUDIO.
 */
class AiVoiceManager(context: Context) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    val isRecognitionAvailable: Boolean
        get() = try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }

    fun startListening(
        languageTag: String = "en-US",
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onListeningChanged: (Boolean) -> Unit,
    ) {
        if (!isRecognitionAvailable) {
            onError("Voice input isn't available on this device.")
            return
        }
        try {
            speechRecognizer?.destroy()
            val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onListeningChanged(true)
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() = onListeningChanged(false)
                override fun onError(error: Int) {
                    onListeningChanged(false)
                    onError(
                        when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try speaking again."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed for voice input."
                            else -> "Couldn't finish voice input."
                        },
                    )
                }

                override fun onResults(results: Bundle?) {
                    onListeningChanged(false)
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) onResult(text)
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            }
            speechRecognizer = sr
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.w("AiVoiceManager", "SpeechRecognizer failed", e)
            onListeningChanged(false)
            onError("Couldn't start voice input.")
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    fun speak(text: String, preferredLanguage: String = "en") {
        val clean = text.trim().take(2000)
        if (clean.isEmpty()) return
        if (tts == null) {
            tts = TextToSpeech(appContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) applyLanguageAndSpeak(clean, preferredLanguage)
            }
        } else if (ttsReady) {
            applyLanguageAndSpeak(clean, preferredLanguage)
        }
    }

    private fun applyLanguageAndSpeak(text: String, lang: String) {
        val locale = when (lang) {
            "si" -> Locale("si", "LK")
            "ja" -> Locale.JAPAN
            else -> Locale.ENGLISH
        }
        val engine = tts ?: return
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.ENGLISH)
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ai_reply_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
            tts?.stop()
            tts?.shutdown()
            tts = null
            ttsReady = false
        } catch (_: Exception) {
        }
    }
}
