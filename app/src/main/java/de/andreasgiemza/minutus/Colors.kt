package de.andreasgiemza.minutus

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * The colors of the app, the same as in Turnus. They were generated from the blue #2F5D8C.
 *
 * Compose gives every color a role. Only the roles that this app uses are set here. "on" means:
 * the text on top of it, for example "onPrimary" for the text on a "primary" button.
 */

val lightColors = lightColorScheme(
    primary = Color(0xFF36618E),                    // buttons, ring, open tab, chosen values
    onPrimary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7E3F8),         // rest of the ring, chosen half of the switch
    onSecondaryContainer = Color(0xFF3B4858),
    surface = Color(0xFFF8F9FF),                    // the page itself
    onSurface = Color(0xFF191C20),
    onSurfaceVariant = Color(0xFF43474E),           // less important text
    outline = Color(0xFF73777F),                    // border of the switch
    outlineVariant = Color(0xFFC3C6CF),             // lines and borders of buttons
    surfaceContainer = Color(0xFFECEEF4),           // open menus
    surfaceContainerHighest = Color(0xFFE1E2E8),    // the card with the settings
)

val darkColors = darkColorScheme(
    primary = Color(0xFFA0CAFD),
    onPrimary = Color(0xFF003258),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F8),
    surface = Color(0xFF111418),
    onSurface = Color(0xFFE1E2E8),
    onSurfaceVariant = Color(0xFFC3C6CF),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF43474E),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHighest = Color(0xFF32353A),
)
