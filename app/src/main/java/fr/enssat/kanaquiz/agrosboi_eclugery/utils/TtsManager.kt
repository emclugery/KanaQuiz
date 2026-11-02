package fr.enssat.kanaquiz.agrosboi_eclugery.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class TtsManager(context: Context) :
    TextToSpeech.OnInitListener {

    private var isReady = false
    private var nextSpeechIsSlow = false

    private val textToSpeech = TextToSpeech(
        context.applicationContext,
        this
    )

    override fun onInit(status: Int) {

        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "Initialisation du TTS impossible")
            return
        }

        val result = textToSpeech.setLanguage(Locale.JAPANESE)

        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            Log.e(TAG, "La langue japonaise n'est pas disponible")
            return
        }

        isReady = true
    }

    fun speak(text: String) {

        if (!isReady || text.isBlank()) {
            return
        }

        val speed = if (nextSpeechIsSlow) 0.5f else 1.0f

        textToSpeech.setSpeechRate(speed)

        textToSpeech.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            UTTERANCE_ID
        )

        nextSpeechIsSlow = !nextSpeechIsSlow
    }

    fun shutdown() {

        isReady = false

        textToSpeech.stop()
        textToSpeech.shutdown()
    }

    private companion object {
        const val TAG = "TtsManager"
        const val UTTERANCE_ID = "kana-quiz-speech"
    }
}