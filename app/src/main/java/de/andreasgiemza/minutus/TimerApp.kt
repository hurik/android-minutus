package de.andreasgiemza.minutus

import android.app.Application

/**
 * Android creates this class exactly once, even before the page appears.
 * This is the place to prepare everything the whole app needs.
 */
class TimerApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Settings.load(this)      // read the saved settings
        Speaker.connect(this)    // start the speech output
    }
}
