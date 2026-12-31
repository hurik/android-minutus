package de.andreasgiemza.minutus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Who made the app, how, and where to find its code. The symbol next to the tabs opens this page. */
@Composable
fun InfoPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val name = stringResource(R.string.app_name)
    val repository = stringResource(R.string.repository)
    // For example "1.0.0". It is set in app/build.gradle.kts.
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""

    // Android's own back gesture also leads to the main page. Without this line it would close the app.
    BackHandler(onBack = onBack)

    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back))
        }
        Text(stringResource(R.string.about, name), style = MaterialTheme.typography.titleLarge)
    }

    // If the screen is too small, this part scrolls. "textAlign" is for large fonts that need more than one line.
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // This looks like the app icon: the symbol on a white circle
        Image(
            painter = painterResource(R.drawable.ic_timer),
            contentDescription = null,
            modifier = Modifier.size(112.dp).background(Color.White, CircleShape).padding(12.dp),
        )
        Text(name, style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.version, version))

        Text(
            text = stringResource(R.string.made_by, stringResource(R.string.author)),
            modifier = Modifier.padding(top = 16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(stringResource(R.string.made_with_ai), textAlign = TextAlign.Center)
        TextButton(
            onClick = {
                // On a phone without a browser this fails. Then simply nothing happens.
                try { browser.openUri(repository) } catch (_: IllegalArgumentException) {}
            },
        ) {
            Text(repository.removePrefix("https://"), textAlign = TextAlign.Center)
        }
        Text(
            text = stringResource(R.string.license),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
