package de.andreasgiemza.minutus

import android.content.Context
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Everything you can hear: the voice and the beep. */
object Speaker {

    // Android's built-in speech output. "lateinit" means: the value follows later, in connect().
    private lateinit var tts: TextToSpeech

    // All voices of the phone. The list fills up as soon as the connection is ready.
    private var allVoices by mutableStateOf(emptyList<Voice>())

    /** Connects the app to the speech output. This takes a moment, so it happens right at the start. */
    fun connect(context: Context) {
        if (::tts.isInitialized) tts.shutdown()    // close the old connection, if there is one
        tts = TextToSpeech(context.applicationContext) {
            // If this fails on an unusual phone, there is simply no choice of voices
            allVoices = runCatching { tts.voices.toList() }.getOrDefault(emptyList())
        }
    }

    /** The voices for the chosen language that are installed and work without internet. */
    fun voices(): List<Voice> {
        val language = Locale.forLanguageTag(Settings.language)
        return allVoices
            // Depending on the phone, a voice uses the short code of the language (de) or the long one (deu)
            .filter { it.locale.language == language.language || it.locale.language == language.isO3Language }
            .filter { !it.isNetworkConnectionRequired }
            .filter { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() }
            .filter { !it.name.endsWith("-language") }    // only Google's second name for the default voice
            .sortedBy { it.name }
    }

    /** Announces a time, for example "5 minutes", "2 hours", "one hour and 15 minutes" or "5 minutes left". */
    fun speakTime(context: Context, minutes: Int): Boolean {
        val texts = Settings.texts(context)
        // "Quantity" picks the right form: "one hour", but "2 hours"
        val hourText = texts.getQuantityString(R.plurals.hours, minutes / 60, minutes / 60)
        val minuteText = texts.getQuantityString(R.plurals.minutes, minutes % 60, minutes % 60)
        val time = when {
            minutes < 60 -> minuteText
            minutes % 60 == 0 -> hourText
            else -> texts.getString(R.string.hours_and_minutes, hourText, minuteText)
        }
        return speak(context, if (Settings.isCountdown) texts.getString(R.string.left, time) else time)
    }

    /**
     * Speaks a text in the chosen language and with the chosen voice.
     * Returns false if the phone cannot speak this language. In that case it beeps instead.
     */
    fun speak(context: Context, text: String): Boolean {
        // The language comes first, because it also sets the default voice. The chosen voice then replaces it.
        val knowsLanguage =
            tts.setLanguage(Locale.forLanguageTag(Settings.language)) >= TextToSpeech.LANG_AVAILABLE
        voices().find { it.name == Settings.voice }?.let { tts.voice = it }

        val success = knowsLanguage &&
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "time") == TextToSpeech.SUCCESS
        if (!success) {
            beep()
            connect(context)    // the connection may be lost, so there is a fresh one for the next time
        }
        return success
    }

    /** Beeps with the chosen sound. Returns how long it lasts, in milliseconds. */
    fun beep(): Long {
        val wave = Settings.sound.wave(Settings.hertz, Settings.beepCount)
        val length = wave.size * 1000L / SAMPLE_RATE
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)    // every number of the wave has 16 bits = 2 bytes
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        // If the sound system of the phone fails, the beep stays silent, but the time has to go on
        try {
            val track = AudioTrack.Builder()
                .setAudioFormat(format)
                .setBufferSizeInBytes(wave.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)    // the whole sound is handed over at once
                .build()
            track.write(wave, 0, wave.size)
            track.play()
            // Tidy up one second after the end of the sound
            Handler(Looper.getMainLooper()).postDelayed({ track.release() }, length + 1000)
        } catch (e: RuntimeException) {
            Log.w("Minutus", "The beep failed", e)
        }
        return length
    }
}
