# Minutus

A talking timer and stopwatch for Android. It announces the minutes, even while the screen is off, so you
never have to look at the phone. The name comes from the Latin word *minutus*, the origin of "minute".

The **timer** says how much time is left, the **stopwatch** how much time has passed. In between, the app
can beep.

<p>
  <img src="docs/input.png" width="24%" alt="Setting the timer on the number pad">
  <img src="docs/timer.png" width="24%" alt="Running timer with the time left">
  <img src="docs/stopwatch.png" width="24%" alt="Running stopwatch">
  <img src="docs/dark.png" width="24%" alt="Running timer in dark colors">
</p>

## Features

- **Timer** with a number pad. At the end it beeps three times and says that the time is up. After a reset the
  duration stays, ready for another start
- **Five shortcuts** that start the timer right away. You can change each of them, like the station buttons of a car
  radio: type a time, then hold the button
- **Time left or elapsed time:** a switch changes what the timer shows and says ("5 minutes left" or "5 minutes")
- **Stopwatch** that counts up with an open end
- **Voice** every minute, every 5, 15 or 60 minutes, or not at all. You can choose from the voices of your phone
- **Beep** every 15 or 30 seconds, every minute, or every 5 or 15 minutes. One to three times in a row, with five
  sounds and five pitches
- 12 languages for the page and the voice, light and dark, Android 8.0 and newer

Everything stays on your phone. There is no account, no server, no advertising, and the app does not even have
the permission to use the internet. If you have turned on the Android backup, your settings are part of it.

## Good to know

- **Voice and beep use the media volume.**
- **The voices belong to Android, not to the app.** If there is none for a language, the app beeps instead. You
  can install more voices in the Android settings: search for "text-to-speech".
- **Some manufacturers stop apps in the background** to save battery. If the app goes silent while the screen is
  off, have a look at [dontkillmyapp.com](https://dontkillmyapp.com).

### Which beep goes with which announcement

| Announce time | Beep every 15 or 30 seconds | Beep every minute | Beep every 5 minutes | Beep every 15 minutes |
| --- | :---: | :---: | :---: | :---: |
| Off | ✓ | ✓ | ✓ | ✓ |
| Every minute | ✓ | – | – | – |
| Every 5 minutes | ✓ | ✓ | – | – |
| Every 15 minutes | ✓ | ✓ | ✓ | – |
| Every 60 minutes | ✓ | ✓ | ✓ | ✓ |

The beep can always be turned off, and it never sounds together with an announcement. Example: with an announcement
every minute and a beep every 15 seconds, it beeps after 15, 30 and 45 seconds. After one minute the voice speaks.

### Permissions

| Permission | What the app needs it for |
| --- | --- |
| `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep counting, speaking and beeping in the background |
| `WAKE_LOCK` | Keep the phone awake while the time is running, even if the screen is off |
| `POST_NOTIFICATIONS` | Show the running time as a notification |

Android only asks for the last one, on Android 13 and newer. If you say no, everything else still works.

## Contributing

Everybody is welcome to help, also with small things such as a better text or a new language. The translations
were made with AI, so corrections from native speakers are especially useful.

### Build the app

Open this folder in [Android Studio](https://developer.android.com/studio) (Rabbit 2 | 2026.2.2 or newer) and
press *Run*. Or use the command line, with Java 17 or newer and the Android SDK:

```
./gradlew assembleDebug   # builds app/build/outputs/apk/debug/app-debug.apk
```

### Find your way around

The code is in `app/src/main/java/de/andreasgiemza/minutus`. If Kotlin or Android is new to you, start with
`MainActivity.kt`, its comments explain the basics.

| File | What it does |
| --- | --- |
| `MainActivity.kt` | The main page: tabs, time, buttons, number pad and settings |
| `InfoPage.kt` | The info page: who made the app, and where to find its code |
| `TimerService.kt` | Counts in the background and decides when to speak or beep |
| `Speaker.kt` | Voice and beep |
| `Sound.kt` | The sounds and pitches of the beep. The app calculates them, there are no audio files |
| `Settings.kt` | Everything the user can choose, the list of languages, saving and loading |
| `Colors.kt` | The colors for light and dark |
| `TimerApp.kt` | Prepares everything when the app starts |

The way through the code is always the same: a tap on the page changes a value in `Settings` or starts, pauses or
resets the `TimerService`. When a value changes, the page updates itself.

The texts are in `app/src/main/res/values/strings.xml`, also the author and the link of the info page.

### Add a language

1. Add a line to the list `languages` in `Settings.kt`.
2. Copy `app/src/main/res/values-de` to a new folder, for example `values-nl` for Dutch.
3. Translate the texts.

### Add a sound

1. Add a line to the list in `Sound.kt`. The comment above it explains how a sound is made.
2. Add its name to all `strings.xml` files.

## License

Copyright (C) 2026 Andreas Giemza

Minutus is free software under the [GNU General Public License 3.0](LICENSE). You may use, share and change it.
If you publish a changed version, it has to be under the same license.

It uses [Jetpack Compose and other AndroidX libraries](https://developer.android.com/jetpack/androidx) and
[Kotlin](https://kotlinlang.org), all under the Apache License 2.0.

## Made with Claude

This app was made with [Claude](https://claude.ai), the AI assistant from Anthropic.
