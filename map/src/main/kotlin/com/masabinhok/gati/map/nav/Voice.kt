package com.masabinhok.gati.map.nav

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Spoken turn prompts using the phone's own text-to-speech (works offline once
 * the English voice is installed, which Samsung phones have by default).
 * Music is lowered ("ducked") while a prompt plays, then comes back.
 */
@Singleton
class Voice @Inject constructor(@ApplicationContext private val context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()

    fun start() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            ready = status == TextToSpeech.SUCCESS
            tts?.apply {
                language = if (isLanguageAvailable(Locale.UK) >= 0) Locale.UK else Locale.US
                setAudioAttributes(attributes)
                setSpeechRate(1.0f)
                setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit
                    override fun onDone(id: String?) { audio.abandonAudioFocusRequest(focus) }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { audio.abandonAudioFocusRequest(focus) }
                })
            }
        }
    }

    fun say(text: String) {
        val engine = tts ?: return
        if (!ready) return
        audio.requestAudioFocus(focus)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "gati-${System.nanoTime()}")
    }

    fun stop() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        audio.abandonAudioFocusRequest(focus)
    }
}
