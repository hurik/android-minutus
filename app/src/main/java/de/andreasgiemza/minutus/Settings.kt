package de.andreasgiemza.minutus

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.util.Locale

/**
 * Everything the user can choose.
 *
 * "object" means: there is exactly one of it, and every file can use it,
 * for example with Settings.language.
 *
 * "by mutableStateOf" means: when the value changes, the page updates itself.
 */
object Settings {

    /**
     * The languages of the app: code and name.
     *
     * To add a language: add a line here, copy the folder res/values-de, rename the copy
     * to the new code and translate the texts inside.
     */
    val languages = mapOf(
        "de" to "Deutsch",
        "en" to "English",
        "es" to "Español",
        "fr" to "Français",
        "it" to "Italiano",
        "pt" to "Português",
        "tr" to "Türkçe",
        "ru" to "Русский",
        "ar" to "العربية",
        "hi" to "हिन्दी",
        "zh" to "中文",
        "ja" to "日本語",
    )

    var isTimer by mutableStateOf(true)          // the open tab: true = timer, false = stopwatch
    var showsTimeLeft by mutableStateOf(true)    // the timer shows and says: true = time left, false = elapsed time
    var input by mutableIntStateOf(0)            // the digits typed for the timer: 1000 means 00h 10m 00s
    var speakInterval by mutableIntStateOf(60)   // announce the time every x seconds, 0 = off
    var beepInterval by mutableIntStateOf(0)     // beep every x seconds, 0 = off
    var language by mutableStateOf("en")         // a code from the list above
    var voice by mutableStateOf("")              // the name of the chosen voice, "" = default voice of the phone
    var sound by mutableStateOf(Sound.DING)      // what the beep sounds like
    var hertz by mutableIntStateOf(880)          // how high the beep is, a number from the list "pitches"
    var beepCount by mutableIntStateOf(1)        // how many times it beeps in a row

    /** The shortcuts of the timer, written like [input]: 500 means 5 minutes. Each one keeps its place. */
    var shortcuts by mutableStateOf(listOf(500, 1000, 1500, 2000, 3000))

    /** Saves the typed time in one of the shortcuts. The list itself cannot change, so this makes a new one. */
    fun saveShortcut(place: Int) {
        shortcuts = shortcuts.mapIndexed { index, digits -> if (index == place) input else digits }
    }

    /** How many seconds the timer runs */
    val duration: Int
        get() = seconds(input)

    /** Turns typed digits into seconds. "/" drops the last digits of a number, "%" keeps only the last ones. */
    fun seconds(digits: Int) = digits / 10000 * 3600 + digits / 100 % 100 * 60 + digits % 100

    /** Does the time run backwards? Only in the timer, and only if it shows the time that is left. */
    val isCountdown: Boolean
        get() = isTimer && showsTimeLeft

    /** Reads the saved values. On the very first start the defaults after the comma are used. */
    fun load(context: Context) {
        val storage = storage(context)
        isTimer = storage.getBoolean("isTimer", true)
        showsTimeLeft = storage.getBoolean("showsTimeLeft", true)
        input = storage.getInt("input", 0)
        shortcuts = shortcuts.mapIndexed { place, digits -> storage.getInt("shortcut$place", digits) }
        speakInterval = storage.getInt("speakInterval", 60)
        beepInterval = storage.getInt("beepInterval", 0)
        voice = storage.getString("voice", "")!!
        sound = Sound.entries.find { it.name == storage.getString("sound", "") } ?: Sound.DING
        hertz = storage.getInt("hertz", 880)
        beepCount = storage.getInt("beepCount", 1)

        // The default is the language of the phone, or English if the app does not know it
        val phoneLanguage = Locale.getDefault().language
        val defaultLanguage = if (phoneLanguage in languages) phoneLanguage else "en"
        language = storage.getString("language", defaultLanguage)!!

        // The times are restored as well, so that nothing gets lost during a pause
        TimerService.timerMillis = storage.getLong("timerMillis", 0)
        TimerService.stopwatchMillis = storage.getLong("stopwatchMillis", 0)
    }

    /** Saves everything permanently on the phone. */
    fun save(context: Context) = storage(context).edit {
        putBoolean("isTimer", isTimer)
        putBoolean("showsTimeLeft", showsTimeLeft)
        putInt("input", input)
        shortcuts.forEachIndexed { place, digits -> putInt("shortcut$place", digits) }
        putInt("speakInterval", speakInterval)
        putInt("beepInterval", beepInterval)
        putString("language", language)
        putString("voice", voice)
        putString("sound", sound.name)
        putInt("hertz", hertz)
        putInt("beepCount", beepCount)
        putLong("timerMillis", TimerService.timerMillis)
        putLong("stopwatchMillis", TimerService.stopwatchMillis)
    }

    /** "SharedPreferences" is Android's simple storage for small values. */
    private fun storage(context: Context) =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Returns the texts from strings.xml in the chosen language, not in the language of the phone. */
    fun texts(context: Context): Resources {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(language))
        return context.createConfigurationContext(configuration).resources
    }
}
