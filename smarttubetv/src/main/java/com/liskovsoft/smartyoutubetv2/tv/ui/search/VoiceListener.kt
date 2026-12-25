package com.liskovsoft.smartyoutubetv2.tv.ui.search

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * YouNew: listens with the device's own speech service and reports the words while they are spoken.
 * Needs the microphone permission first.
 * @param onHeard the words so far ("" = ready, nothing heard yet)
 * @param onDone the final words, or null when nothing was understood
 */
class VoiceListener(private val context: Context, private val onHeard: (String) -> Unit, private val onDone: (String?) -> Unit) : RecognitionListener {
    private var recognizer: SpeechRecognizer? = null
    val isListening: Boolean get() = recognizer != null

    /** Starts listening for words in this language. */
    fun start(language: String) {
        stop()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        val newRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = newRecognizer
        newRecognizer.setRecognitionListener(this)
        newRecognizer.startListening(intent)
        onHeard("")
    }

    /** Stops without a result. */
    fun stop() {
        val old = recognizer ?: return
        recognizer = null
        try {
            old.destroy()
        } catch (e: IllegalArgumentException) {
            // "Service not registered" on some devices: it is gone already
        }
    }

    /** Ends the listening and reports the result once. */
    private fun finish(words: String?) {
        if (isListening) {
            stop()
            onDone(words)
        }
    }

    /** The best guess in a report of the speech service. */
    private fun words(results: Bundle?): String? =
        results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }

    override fun onPartialResults(partialResults: Bundle?) {
        if (isListening) {
            words(partialResults)?.let(onHeard)
        }
    }

    override fun onResults(results: Bundle?) = finish(words(results))

    override fun onError(error: Int) = finish(null)

    override fun onReadyForSpeech(params: Bundle?) = Unit

    override fun onBeginningOfSpeech() = Unit

    override fun onRmsChanged(rmsdB: Float) = Unit

    override fun onBufferReceived(buffer: ByteArray?) = Unit

    override fun onEndOfSpeech() = Unit

    override fun onEvent(eventType: Int, params: Bundle?) = Unit
}
