package de.andreasgiemza.minutus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The shortest interval in seconds. All the others have to be multiples of it. */
private const val STEP = 15

/**
 * Counts the time, for the timer as well as for the stopwatch.
 *
 * A "Service" has no page of its own. It keeps running while the screen is off or another app
 * is open. In return, Android requires a visible notification.
 */
class TimerService : Service() {

    /** Everything in the "companion object" exists only once. That makes it easy for the page to use it. */
    companion object {
        // Timer and stopwatch each keep their own time: the milliseconds that have passed since the start
        var timerMillis by mutableLongStateOf(0)
        var stopwatchMillis by mutableLongStateOf(0)

        // The time in the open tab
        private var millis
            get() = if (Settings.isTimer) timerMillis else stopwatchMillis
            set(value) { if (Settings.isTimer) timerMillis = value else stopwatchMillis = value }

        // The moment when the time was at 0. If it already ran before a pause, this moment lies further back.
        private var startTime = 0L

        /** The full seconds that have passed in the open tab. */
        val seconds
            get() = (millis / 1000).toInt()

        /** The seconds to display: the time that is left or the time that has passed. */
        val displayedSeconds
            get() = if (Settings.isCountdown) Settings.duration - seconds else seconds

        /** Has the timer reached its end? The stopwatch never does, it has an open end. */
        val isFinished
            get() = Settings.isTimer && seconds >= Settings.duration

        /** Is the time running right now? Every file may read this, but only this class may change it. */
        var isRunning by mutableStateOf(false)
            private set

        fun start(context: Context) {
            // Start all over after the end, or if less than one second has passed, because that looks like 0
            if (isFinished || seconds == 0) millis = 0
            startTime = SystemClock.elapsedRealtime() - millis
            isRunning = true
            refresh(context)
        }

        /**
         * Starts the service if the time is running. If it is already there, this updates the notification.
         * If Android does not allow it, the time is paused.
         *
         * The page calls this whenever it appears, because Android may have ended the service to save power.
         */
        fun refresh(context: Context) {
            try {
                if (isRunning) context.startService(Intent(context, TimerService::class.java))
            } catch (_: IllegalStateException) {
                pause(context)
            }
        }

        fun pause(context: Context) {
            if (isRunning) readClock()
            isRunning = false
            context.stopService(Intent(context, TimerService::class.java))
        }

        fun reset(context: Context) {
            if (seconds == 0 && !isRunning) Settings.input = 0    // already reset: delete the typed digits
            pause(context)
            millis = 0
        }

        /** Always reads the clock instead of adding 1, so the time never drifts. The timer stops at its end. */
        private fun readClock() {
            millis = SystemClock.elapsedRealtime() - startTime
            if (Settings.isTimer) millis = minOf(millis, Settings.duration * 1000L)
        }
    }

    // The counting runs in here. When the scope is cancelled, the counting stops too.
    private val scope = MainScope()

    // Keeps the processor awake, otherwise the counting would fall asleep while the screen is off.
    // "by lazy" means: it is only created when it is needed for the first time.
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Minutus:count")
    }

    /** The service is being created: get everything going. */
    override fun onCreate() {
        super.onCreate()
        // 5 days at most, in case the stopwatch is forgotten. Even the longest possible timer is shorter.
        wakeLock.acquire(5 * DateUtils.DAY_IN_MILLIS)
        scope.launch { count() }    // counts on the side without blocking the app
    }

    /** The service has been stopped: clean up. */
    override fun onDestroy() {
        scope.cancel()
        if (wakeLock.isHeld) wakeLock.release()    // after the 5 days, Android has already done this
        Settings.save(this)                        // the page may be closed, so it cannot save the time
        super.onDestroy()
    }

    /** Counts as long as the time is running. "suspend" means: this function is allowed to wait. */
    private suspend fun count() {
        while (isRunning) {
            val oldSteps = steps()
            readClock()

            if (isFinished) finish()
            else if (steps() != oldSteps) onNewStep(steps() * STEP)

            delay(1000 - millis % 1000)    // wait for the next full second
        }
    }

    /**
     * The time in steps of 15 seconds. Normally they are rounded down: 1:00 to 1:14 are 4 steps.
     * When the time runs backwards, they are rounded up, so that they change to 4 exactly at 1:00.
     */
    private fun steps() =
        if (Settings.isCountdown) (displayedSeconds + STEP - 1) / STEP else displayedSeconds / STEP

    /** Called every 15 seconds: speak, beep or stay silent. If both are due, only the voice is heard. */
    private fun onNewStep(time: Int) {
        if (isDue(time, Settings.speakInterval)) Speaker.speakTime(this, minutes = time / 60)
        else if (isDue(time, Settings.beepInterval)) Speaker.beep()
        Settings.save(this)    // if the battery runs empty, at most 15 seconds are lost
    }

    /** Is it time for this interval? With "every 5 minutes", so 300 seconds, that is at 300, 600, 900 … */
    private fun isDue(time: Int, interval: Int) = interval > 0 && time % interval == 0

    /**
     * The timer has reached its end: beep three times, then say so, unless the voice is turned off.
     * count() waits here until all of that is done. Then the time is paused, so count() ends as well.
     */
    private suspend fun finish() {
        repeat(3) { delay(Speaker.beep() + 300) }    // wait until the sound is over, then take a short break
        if (Settings.speakInterval > 0) Speaker.speak(this, Settings.texts(this).getString(R.string.finished))
        delay(4000)    // stay awake until the last word has been spoken
        pause(this)
    }

    /** The notification that is visible while the time is running. */
    private fun createNotification(): Notification {
        val title = getString(R.string.app_name)

        // Every notification belongs to a channel. "LOW" means: it appears without a sound.
        val channel = NotificationChannel("timer", title, NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        // Tapping it opens the app
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )

        // It shows a running clock. Android only needs to know the moment when that clock is at 0: the start,
        // or the end if the time runs backwards. "startTime" counts from the moment when the phone was
        // switched on, but here Android wants the normal time of day.
        val start = startTime + System.currentTimeMillis() - SystemClock.elapsedRealtime()
        // One second more for the end, because Android rounds down there while the app rounds up.
        val zero = if (Settings.isCountdown) start + (Settings.duration + 1) * 1000L else start

        return Notification.Builder(this, "timer")
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(title)
            .setUsesChronometer(true)
            .setChronometerCountDown(Settings.isCountdown)
            .setWhen(zero)
            .setContentIntent(openApp)
            .build()
    }

    /** Called after every startService(): shows the notification or replaces the old one. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, createNotification())
        return START_NOT_STICKY    // if Android ever stops the service itself, it should not restart it
    }

    /** Has to be here, but is not needed in this app. */
    override fun onBind(intent: Intent?) = null
}
