package de.andreasgiemza.minutus

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/*
 * New to Kotlin? This is all you need to read the code:
 *
 *   val / var       a fixed value / a value that can change
 *   { … }           a piece of code that is passed on, for example what a button should do
 *   it              the value such a piece of code receives
 *   "$name"         inserts a value into a text
 *   a ?: b          a, or b if a is missing ("null")
 *   a?.b()          calls b only if a is not missing
 *   by              somebody else takes care of the value, for example "by mutableStateOf"
 *   12.dp, 18.sp    sizes that look alike on every screen (sp also follows the font size setting)
 *   Modifier        describes how an element looks and behaves: size, spacing, clickable …
 */

/** Android starts the app here. An "Activity" is a window that fills the screen, this app only needs one. */
class MainActivity : ComponentActivity() {

    /** The app is being opened. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()          // use the whole screen, even behind the status bar
        setContent { App() }        // from here on, Compose draws everything
    }

    /** The app becomes visible, for example because the user comes back to it. */
    override fun onStart() {
        super.onStart()
        TimerService.refresh(this)
    }

    /** The user is leaving the app. */
    override fun onStop() {
        super.onStop()
        Settings.save(this)
    }
}

/**
 * Everything on the screen: the main page or the info page, in the right language and colors.
 *
 * "@Composable" marks functions that describe a piece of the page. When a value they use changes,
 * Compose calls them again by itself. That keeps the display up to date at all times.
 */
@Composable
fun App() {
    // Texts and reading direction of the chosen language (Arabic runs from right to left)
    val texts = Settings.texts(LocalContext.current)
    val isRightToLeft = texts.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL

    // "rememberSaveable" keeps the value when Compose calls this function again, even if the phone is turned
    var isInfoOpen by rememberSaveable { mutableStateOf(false) }
    // Keeps what the user has typed and scrolled on the main page, while the info page is open
    val pages = rememberSaveableStateHolder()

    CompositionLocalProvider(
        LocalResources provides texts,
        LocalLayoutDirection provides if (isRightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        // Light or dark, as set in Android
        MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColors else lightColors) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.safeDrawingPadding()) {
                    pages.SaveableStateProvider(isInfoOpen) {
                        if (isInfoOpen) InfoPage(onBack = { isInfoOpen = false })
                        else MainPage(onInfo = { isInfoOpen = true })
                    }
                }
            }
        }
    }
}

/** The main page: tabs, time and buttons at the top, the settings at the bottom. */
@Composable
fun MainPage(onInfo: () -> Unit) {
    Tabs(onInfo)
    BoxWithConstraints {
        // This column fills the rest of the screen. If the screen is too small, it scrolls.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            TimeSection()
            SettingsSection()
        }
    }
}

/**
 * The two tabs, and next to them the button for the info page.
 * The tabs are locked while the time is running, so that nobody switches by accident.
 */
@Composable
fun Tabs(onInfo: () -> Unit) {
    val isLocked = TimerService.isRunning
    // The other tab is gray, and even paler while it is locked
    val otherColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isLocked) 0.3f else 0.7f)

    Row(verticalAlignment = Alignment.CenterVertically) {
        PrimaryTabRow(
            selectedTabIndex = if (Settings.isTimer) 0 else 1,
            modifier = Modifier.weight(1f),
            divider = {},    // the line follows below, so that it also reaches under the info button
        ) {
            for (isTimer in listOf(true, false)) {
                Tab(
                    selected = Settings.isTimer == isTimer,
                    enabled = !isLocked,
                    unselectedContentColor = otherColor,
                    onClick = { Settings.isTimer = isTimer },
                    text = { FittingText(stringResource(if (isTimer) R.string.timer else R.string.stopwatch), 14.sp) },
                )
            }
        }
        IconButton(onClick = onInfo) {
            val about = stringResource(R.string.about, stringResource(R.string.app_name))
            Icon(painterResource(R.drawable.ic_info), contentDescription = about)
        }
    }
    HorizontalDivider()
}

/** The time, below it the three buttons and the switch of the timer. */
@Composable
fun TimeSection() {
    val context = LocalContext.current
    val isRunning = TimerService.isRunning
    val isReset = !isRunning && TimerService.seconds == 0

    // Asks whether the app may show notifications. Afterwards the time starts, no matter what
    // the answer is. Android only shows the question once and remembers the answer.
    val askThenStart = rememberLauncherForActivityResult(RequestPermission()) {
        TimerService.start(context)
    }
    // Only Android 13 and newer (SDK 33) want us to ask
    val start = {
        if (Build.VERSION.SDK_INT >= 33) askThenStart.launch(Manifest.permission.POST_NOTIFICATIONS)
        else TimerService.start(context)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // The same height for both, so that the buttons below do not move. Only very large fonts need more.
        Box(Modifier.fillMaxWidth().heightIn(min = 300.dp), contentAlignment = Alignment.Center) {
            if (Settings.isTimer && isReset) NumberPad(start) else Clock()
        }

        // Buttons that make no sense at the moment are gray
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigButton(R.string.start, enabled = !isRunning && (!Settings.isTimer || Settings.duration > 0)) {
                start()
            }
            BigButton(R.string.pause, enabled = isRunning) {
                TimerService.pause(context)
            }
            BigButton(R.string.reset, enabled = !isReset || (Settings.isTimer && Settings.input > 0)) {
                TimerService.reset(context)
            }
        }

        if (Settings.isTimer) TimeSwitch()
    }
}

/** One of the three buttons. "RowScope" means: it only works inside a Row, which shares out the width. */
@Composable
fun RowScope.BigButton(text: Int, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.weight(1f).height(56.dp),
        contentPadding = PaddingValues(8.dp),
    ) {
        FittingText(stringResource(text), maxSize = 18.sp)
    }
}

/** Only for the timer: should it show and say the time that is left or the elapsed time? */
@Composable
fun TimeSwitch() {
    val context = LocalContext.current

    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        for (showsTimeLeft in listOf(true, false)) {
            SegmentedButton(
                selected = Settings.showsTimeLeft == showsTimeLeft,
                shape = SegmentedButtonDefaults.itemShape(index = if (showsTimeLeft) 0 else 1, count = 2),
                icon = {},    // the color is enough to see what is chosen
                onClick = {
                    Settings.showsTimeLeft = showsTimeLeft
                    TimerService.refresh(context)
                },
            ) {
                FittingText(stringResource(if (showsTimeLeft) R.string.time_left else R.string.elapsed_time), 14.sp)
            }
        }
    }
}

/** A line of text that shrinks if it would be too long. */
@Composable
fun FittingText(text: String, maxSize: TextUnit, color: Color = Color.Unspecified) {
    Text(
        text = text,
        modifier = Modifier.wrapContentHeight(),    // stays in the middle if there is more space
        color = color,
        maxLines = 1,
        lineHeight = 1.2.em,    // 1.2 times the size of the letters, so the line shrinks as well
        autoSize = TextAutoSize.StepBased(minFontSize = 5.sp, maxFontSize = maxSize),
    )
}

/** The time in large digits. In the timer, the ring around it shows the same time as a part of the whole. */
@Composable
fun Clock() {
    Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        if (Settings.isTimer) {
            CircularProgressIndicator(
                progress = { TimerService.displayedSeconds.toFloat() / Settings.duration },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 12.dp,
            )
        }
        Box(Modifier.padding(horizontal = 32.dp)) {
            FittingText(DateUtils.formatElapsedTime(TimerService.displayedSeconds.toLong()), maxSize = 72.sp)
        }
    }
}

/** Sets the timer like in Android's own clock app: the digits move in from the right. */
@Composable
fun NumberPad(onStart: () -> Unit) {
    val input = Settings.input
    val delete = stringResource(R.string.delete)

    // The last duration stays, ready for another start. The first digit that is typed replaces it.
    var isFirstKey by rememberSaveable { mutableStateOf(true) }

    // Number pads run from left to right in every language
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // 1000 becomes 00h 10m 00s
            val time = "%02dh %02dm %02ds".format(input / 10000, input / 100 % 100, input % 100)
            Box(Modifier.width(280.dp), contentAlignment = Alignment.Center) { FittingText(time, maxSize = 44.sp) }

            Shortcuts(onStart)

            listOf("1 2 3", "4 5 6", "7 8 9", "00 0 ⌫").forEach { row ->
                Row(Modifier.width(280.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.split(" ").forEach { key ->
                        TextButton(
                            modifier = Modifier.weight(1f).height(48.dp),
                            contentPadding = PaddingValues(0.dp),    // leaves enough space for large fonts
                            onClick = {
                                Settings.input = when {
                                    key == "⌫" -> input / 10                    // drop the last digit
                                    isFirstKey -> key.toInt()                   // start a new duration
                                    else -> "$input$key".toInt() % 1_000_000    // append, keep the last six digits
                                }
                                isFirstKey = false
                            },
                        ) {
                            Text(
                                text = key,
                                // Screen readers for blind people cannot pronounce "⌫", so they get a word
                                modifier = Modifier.semantics { if (key == "⌫") contentDescription = delete },
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The shortcuts of the timer. A tap starts the time right away. Holding a button saves the typed time in
 * it, like the station buttons of a car radio. Every button keeps its place.
 */
@Composable
fun Shortcuts(onStart: () -> Unit) {
    Row(Modifier.widthIn(max = 340.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Settings.shortcuts.forEachIndexed { place, digits ->
            // Compose's own buttons cannot be held, so this is a box that looks like a button
            Box(
                modifier = Modifier
                    .weight(1f)    // "weight" shares out the width equally
                    .height(36.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .combinedClickable(
                        role = Role.Button,
                        onLongClick = { if (Settings.duration > 0) Settings.saveShortcut(place) },
                        onClick = { Settings.input = digits; onStart() },
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                val seconds = Settings.seconds(digits)
                val time = when (seconds % 60) {
                    0 -> "${seconds / 60} min"                               // for example "5 min"
                    else -> DateUtils.formatElapsedTime(seconds.toLong())    // for example "01:30"
                }
                FittingText(time, maxSize = 14.sp, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    val hint = stringResource(R.string.shortcut_hint)
    FittingText(hint, maxSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The settings. Each one is a row with a menu. */
@Composable
fun SettingsSection() {
    val context = LocalContext.current

    // The choices in seconds, 0 = off. "associateWith" turns every number into a pair: the number and its text.
    // Want other intervals? Just add them to the list, but only multiples of 15 seconds.
    val intervals = listOf(0, 15, 30, 60, 5 * 60, 15 * 60, 60 * 60).associateWith {
        when {
            it == 0 -> stringResource(R.string.off)
            it < 60 -> stringResource(R.string.every_seconds, it)
            it == 60 -> stringResource(R.string.every_minute)
            else -> stringResource(R.string.every_minutes, it / 60)
        }
    }
    // The voice only announces full minutes
    val speakIntervals = intervals.filterKeys { it == 0 || it >= 60 }
    // It beeps in between the announcements, so only shorter intervals make sense. An hour is for the voice.
    val beepIntervals = intervals.filterKeys {
        it < 60 * 60 && (Settings.speakInterval == 0 || it < Settings.speakInterval)
    }
    // Android's names for the voices are cryptic, so the app simply numbers them. "" is the default voice.
    val voiceTitle = stringResource(R.string.voice)
    val voices = mapOf("" to stringResource(R.string.default_voice)) +
        Speaker.voices().mapIndexed { index, voice -> voice.name to "$voiceTitle ${index + 1}" }

    // Announces 5 minutes as a sample, or shows a hint if the phone cannot speak the language
    val testVoice = {
        if (!Speaker.speakTime(context, 5)) {
            Toast.makeText(context, Settings.texts(context).getString(R.string.no_voice), Toast.LENGTH_LONG).show()
        }
    }

    Card(Modifier.padding(top = 12.dp)) {
        SettingRow(R.string.speak, speakIntervals, Settings.speakInterval) { Settings.speakInterval = it }
        SettingRow(R.string.voice, voices, Settings.voice, onTest = testVoice) { Settings.voice = it }

        HorizontalDivider(Modifier.padding(horizontal = 20.dp))
        SettingRow(R.string.beep, beepIntervals, Settings.beepInterval) { Settings.beepInterval = it }
        SettingRow(
            title = R.string.sound,
            options = Sound.entries.associateWith { stringResource(it.title) },
            selected = Settings.sound,
            onTest = { Speaker.beep() },
        ) { Settings.sound = it }
        SettingRow(R.string.pitch, pitches.mapValues { stringResource(it.value) }, Settings.hertz) {
            Settings.hertz = it
            Speaker.beep()
        }
        SettingRow(R.string.count, (1..3).associateWith { "$it×" }, Settings.beepCount) {
            Settings.beepCount = it
            Speaker.beep()
        }

        HorizontalDivider(Modifier.padding(horizontal = 20.dp))
        SettingRow(R.string.language, Settings.languages, Settings.language) {
            Settings.language = it
            Settings.voice = ""    // every language has its own voices
            testVoice()
        }
    }
}

/**
 * One row of the settings: the name on the left, the chosen value on the right. A tap opens the menu.
 * Rows with [onTest] also get a test button, and every new choice can be heard right away.
 *
 * "T" is a placeholder for the kind of value: a number for the seconds, a text for the language.
 */
@Composable
fun <T> SettingRow(
    title: Int,
    options: Map<T, String>,
    selected: T,
    onTest: (() -> Unit)? = null,
    onSelect: (T) -> Unit,
) {
    // "remember" keeps the value when Compose calls this function again
    var isOpen by remember { mutableStateOf(false) }

    // With only one option there is nothing to choose, so the row is locked and gray
    val isEnabled = options.size > 1
    val colors = MaterialTheme.colorScheme
    val color = if (isEnabled) colors.primary else colors.onSurface.copy(alpha = 0.4f)

    // In a FlowRow, the value moves to a second line if both do not fit next to each other
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isEnabled) { isOpen = true }
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .heightIn(min = 36.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title))
            if (onTest != null) {
                OutlinedButton(
                    modifier = Modifier.padding(start = 12.dp).heightIn(min = 32.dp, max = 36.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    onClick = onTest,
                ) {
                    Text(stringResource(R.string.test))
                }
            }
        }
        Box {
            // If the chosen value is not available at the moment, the first option applies
            Text("${options[selected] ?: options.values.first()} ▾", color = color)
            DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
                options.forEach { (value, text) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = { onSelect(value); onTest?.invoke(); isOpen = false },
                    )
                }
            }
        }
    }
}
