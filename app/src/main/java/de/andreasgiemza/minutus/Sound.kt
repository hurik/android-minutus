package de.andreasgiemza.minutus

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** Sound is a wave, and the phone wants to know its height 44,100 times per second. */
const val SAMPLE_RATE = 44_100

/** The pitches to choose from, in vibrations per second (hertz): the more, the higher the tone. */
val pitches = mapOf(
    440 to R.string.pitch_very_low,
    660 to R.string.pitch_low,
    880 to R.string.pitch_medium,
    1320 to R.string.pitch_high,
    1760 to R.string.pitch_very_high,
)

/**
 * The sounds of the beep. No audio files needed, the app calculates them itself.
 *
 * Every sound is a mixture of pure tones, called overtones. The mixture decides whether it sounds like
 * a bell or like a piece of wood. Want another sound? Add it to this list, and its name to the texts.
 *
 * "enum" means: a fixed list to choose from. "vararg" means: as many overtones as you like.
 * [seconds] is the length of a single beep.
 */
enum class Sound(val title: Int, val seconds: Double, vararg val overtones: Overtone) {
    BEEP(
        R.string.sound_beep, 0.2,
        Overtone(1.0, 1.0),
    ),
    BELL(
        R.string.sound_bell, 1.5,
        Overtone(1.0, 1.0, 0.35), Overtone(2.76, 0.45, 0.12), Overtone(5.4, 0.25, 0.05),
    ),
    DING(
        R.string.sound_ding, 1.2,
        Overtone(1.0, 1.0, 0.25), Overtone(2.0, 0.5, 0.18), Overtone(3.0, 0.25, 0.12), Overtone(4.0, 0.12, 0.08),
    ),
    WOOD(
        R.string.sound_wood, 0.5,
        Overtone(1.0, 1.0, 0.09), Overtone(4.0, 0.35, 0.03), Overtone(9.2, 0.12, 0.01),
    ),
    DIGITAL(
        R.string.sound_digital, 0.12,
        Overtone(1.0, 1.0), Overtone(3.0, 0.33), Overtone(5.0, 0.2), Overtone(7.0, 0.14), Overtone(9.0, 0.11),
    );

    /** Calculates the wave: [count] beeps in a row with a pitch of [hertz]. */
    fun wave(hertz: Int, count: Int): ShortArray {
        // First a single beep, one height after the other
        val single = DoubleArray((seconds * SAMPLE_RATE).toInt()) { index ->
            val time = index / SAMPLE_RATE.toDouble()    // in seconds since the start of the beep
            // Fade in and out within 5 milliseconds, because a sudden start or end would crackle
            val fade = minOf(time, seconds - time, 0.005) / 0.005
            fade * overtones.sumOf {
                it.loudness * exp(-time / it.ringing) * sin(2 * PI * hertz * it.height * time)
            }
        }

        // Then all of them in a row. A new one starts every 0.3 seconds, while the others are still ringing.
        // It begins with 0.1 seconds of silence, so that the loudspeaker has time to wake up.
        val silence = SAMPLE_RATE / 10
        val distance = SAMPLE_RATE * 3 / 10
        val all = DoubleArray(silence + distance * (count - 1) + single.size) { index ->
            (0 until count).sumOf { number -> single.getOrElse(index - silence - distance * number) { 0.0 } }
        }

        // Make it as loud as possible. The phone expects whole numbers from -32,767 to 32,767.
        val loudest = all.maxOf { abs(it) }
        return ShortArray(all.size) { (all[it] / loudest * Short.MAX_VALUE).toInt().toShort() }
    }
}

/**
 * One tone in the mixture of a sound.
 *
 * [height]: how many times higher it is than the chosen pitch.
 * [loudness]: from 0 (silent) to 1 (loud).
 * [ringing]: after this many seconds only a third of the loudness is left. Without it, the tone stays loud.
 */
class Overtone(val height: Double, val loudness: Double, val ringing: Double = Double.POSITIVE_INFINITY)
