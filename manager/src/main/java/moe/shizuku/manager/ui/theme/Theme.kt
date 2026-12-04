package moe.shizuku.manager.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowInsetsControllerCompat
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.utils.EnvironmentUtils

/** Shizuku brand indigo, matching the XML theme's primaryColor. */
private val BrandColor = Color(0xFF3F51B5)

/** Zayu's fallback seed: the pink the palette is generated from before Android 12. */
const val DEFAULT_ACCENT_COLOR = "#FF9CA8"

/** The mask-style look: one green, taken from KernelSU and not changeable. */
private val KsuSeed = Color(0xFF4CAF50)

/** The mask-style corners: a little tighter than Zayu's, as theirs are. */
private val KsuShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/** KSU light palette: Catppuccin blue accent on a light grouped background with white cards. */
private val IosLightScheme = lightColorScheme(
    // Material 3 baseline: the lavender primary the design language ships with.
    primary = Color(0xFF6750A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8E4),
    onTertiaryContainer = Color(0xFF31111D),
    background = Color(0xFFFFFBFE),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFBFE),
    onSurface = Color(0xFF1C1B1F),
    onSurfaceVariant = Color(0xFF49454F),
    surfaceVariant = Color(0xFFE7E0EC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0E9),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

/** KSU dark palette: Catppuccin sky/pink accents on raised grey-blue surfaces. */
private val IosDarkScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    background = Color(0xFF1C1B1F),
    onBackground = Color(0xFFE6E1E5),
    surface = Color(0xFF1C1B1F),
    onSurface = Color(0xFFE6E1E5),
    onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1C1B1F),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2930),
    surfaceContainerHighest = Color(0xFF36343B),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

/** Zayu's corner radii: rounder than the Material defaults, same ladder. */
private val IosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * True while the pure black (AMOLED) scheme is in use. Cards and the page are the
 * same colour in that scheme, so surfaces need something else to stay visible see
 * [moe.shizuku.manager.ui.component.SegmentedColumn].
 */
val LocalAmoledTheme = staticCompositionLocalOf { false }

/**
 * True on a television. A TV is driven by a remote's D-pad rather than a finger, so the few
 * places that lay themselves out for a thumb - the floating tab bar above all - read this and
 * do something a remote can reach instead. Everything else is the phone layout as it is.
 */
/**
 * True while the mask style is the chosen look. The pages keep one layout, but the two looks are
 * not the same app: the mask one is the one a root manager ships - a title that reads as a page
 * heading, a bar that always names its tabs, tight corners - and this is what tells them apart
 * without threading a preference through every screen.
 */
val LocalKsuStyle = staticCompositionLocalOf { false }

val LocalTelevision = staticCompositionLocalOf { false }

/**
 * True on a watch. The app is a phone layout, and a watch is roughly 226dp square, so this is
 * also what tells the theme to scale the whole Compose tree down instead of letting the fixed
 * bars and five tabs take more width than the display has. Screens can read it for the few
 * places that need a smaller title or action row.
 */
val LocalWatch = staticCompositionLocalOf { false }

/** The logical width a phone layout is written for. A watch is below it, so it is scaled. */
private const val WatchTargetWidthDp = 350f

/** Do not shrink so far that text stops being readable on the smallest watch. */
private const val WatchMinScale = 0.65f

/**
 * The state layers on a TV. With a remote, focus is the only cursor there is, and the stock
 * focused layer - a tenth of the content colour - is close to invisible from a sofa: on a
 * black page the focused button was a shade of grey away from the rest. Pressed and dragged
 * stay as they are; only focus is raised to something that can be seen across a room.
 */
private val TelevisionRipple = RippleConfiguration(
    rippleAlpha = RippleAlpha(
        draggedAlpha = 0.16f,
        focusedAlpha = 0.32f,
        hoveredAlpha = 0.08f,
        pressedAlpha = 0.10f
    )
)

/** Bumped when a theme preference changes so the theme re-reads the prefs. */
object ThemeState {
    var version by mutableIntStateOf(0)
        private set

    fun refresh() {
        version++
    }
}

@Composable
fun ShizukuTheme(content: @Composable () -> Unit) {
    // Read the counter so theme changes recompose the tree.
    ThemeState.version

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val inheritedDensity = LocalDensity.current
    val alreadyWatch = LocalWatch.current
    val watch = remember { EnvironmentUtils.isWatch() }
    val densityScale = if (watch && !alreadyWatch && configuration.screenWidthDp > 0) {
        (configuration.screenWidthDp / WatchTargetWidthDp).coerceIn(WatchMinScale, 1f)
    } else {
        1f
    }
    // ShizukuTheme is wrapped around the setup screen and again around the main app. Scaling the
    // second one too would make the watch UI 0.56x instead of 0.75x, so LocalWatch doubles as the
    // marker that this tree has already been scaled.
    val density = if (densityScale == 1f) {
        inheritedDensity
    } else {
        Density(inheritedDensity.density * densityScale, inheritedDensity.fontScale)
    }
    val prefs = ShizukuSettings.getPreferences()

    val darkTheme = when (ShizukuSettings.getNightMode()) {
        AppCompatDelegate.MODE_NIGHT_NO -> false
        AppCompatDelegate.MODE_NIGHT_YES -> true
        else -> isSystemInDarkTheme()
    }

    // On by default: the system palette is the one another app can replace, and replacing it is
    // the whole point of ColorBlendr and the apps like it - they push an overlay that rewrites
    // the system's own colour roles, and a screen that reads those roles follows.
    // Two looks, one switch: the Zayu/Material 3 one this app is drawn in, and the mask-style
    // green. The second has no seed of its own to pick, which is the point of choosing it.
    val uiStyle = remember(ThemeState.version) { ShizukuSettings.getUiStyle() }
    val ksuStyle = uiStyle == "ksu"
    val useSystemColor = !ksuStyle && prefs.getBoolean(ShizukuSettings.Keys.KEY_USE_SYSTEM_COLOR, true) &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val amoled = darkTheme && prefs.getBoolean(ShizukuSettings.Keys.KEY_BLACK_NIGHT_THEME, false)
    // The switch above can either black every surface or only the page behind the cards. The
    // second is what the appearance request asked for: a black page, with dialogs and menus
    // still reading as raised surfaces instead of disappearing into it.
    val amoledBackgroundOnly = amoled &&
        prefs.getBoolean(ShizukuSettings.Keys.KEY_AMOLED_BACKGROUND_ONLY, false)
    val highContrast = prefs.getBoolean(ShizukuSettings.Keys.KEY_HIGH_CONTRAST, false)
    val accentHex = prefs.getString(
        ShizukuSettings.Keys.KEY_ACCENT_COLOR,
        DEFAULT_ACCENT_COLOR
    ) ?: DEFAULT_ACCENT_COLOR
    val accentColor = remember(accentHex) { parseAccentColor(accentHex) }
    val paletteStyleName = prefs.getString(
        ShizukuSettings.Keys.KEY_PALETTE_STYLE,
        PaletteStyle.TonalSpot.name
    ) ?: PaletteStyle.TonalSpot.name
    val paletteStyle = remember(paletteStyleName) {
        runCatching { PaletteStyle.valueOf(paletteStyleName) }
            .getOrDefault(PaletteStyle.TonalSpot)
    }

    // The system's scheme taken whole, not re-derived from one of its colours.
    //
    // This was `seed = dynamicScheme(context).primary` fed back into material-kolor, which is a
    // Material 3 palette but not the one the system is showing: it regenerates from a single
    // seed and throws away the secondary, the tertiary, the neutral tones and every per-shade
    // override - exactly the parts a ColorBlendr theme sets. Reading the roles themselves is
    // what makes the app match the colours the user picked rather than merely resemble them.
    val baseScheme = if (ksuStyle) {
        // Fixed seed, fixed contrast: the mask style is one look, not a palette to tune.
        rememberDynamicColorScheme(
            seedColor = KsuSeed,
            isDark = darkTheme,
            isAmoled = amoled && !amoledBackgroundOnly,
            style = PaletteStyle.TonalSpot,
            contrastLevel = Contrast.Default.value,
            specVersion = ColorSpec.SpecVersion.SPEC_2021,
        )
    } else if (useSystemColor) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        // The brand seed, for when the system palette is not wanted: a fixed seed avoids a
        // washed-out grey palette on a desaturated wallpaper.
        rememberDynamicColorScheme(
            seedColor = accentColor,
            isDark = darkTheme,
            // material-kolor's AMOLED option blacks every surface. Background-only asked for
            // the page black and the containers left alone, so only the full mode gets it.
            isAmoled = amoled && !amoledBackgroundOnly,
            style = paletteStyle,
            contrastLevel = if (highContrast) Contrast.High.value else Contrast.Default.value,
            specVersion = ColorSpec.SpecVersion.SPEC_2021,
        )
    }

    // Stellar ships with an iOS-style palette: iOS blue accent over light grouped backgrounds
    // (white cards) or near-black raised surfaces in dark mode, regardless of system color.
    val colorScheme = baseScheme

    // Match the status/navigation bar icons to the app's theme, not the system's;
    // otherwise a white in-app theme gets light icons on a white bar (invisible).
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(darkTheme) {
            val window = view.context.findActivity()?.window ?: return@LaunchedEffect
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val television = remember { EnvironmentUtils.isTelevision() }

    CompositionLocalProvider(
        LocalDensity provides density,
        LocalWatch provides (alreadyWatch || watch),
        LocalAmoledTheme provides amoled,
        LocalTelevision provides television,
        LocalKsuStyle provides ksuStyle,
        LocalRippleConfiguration provides
            if (television) TelevisionRipple else LocalRippleConfiguration.current
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = if (ksuStyle) KsuShapes else IosShapes,
            motionScheme = MotionScheme.expressive(),
            content = content
        )
    }
}

/** The strongest text and outline roles, for the high contrast switch. */
private fun ColorScheme.withHighContrast(dark: Boolean): ColorScheme {
    val foreground = if (dark) Color.White else Color.Black
    return copy(
        onBackground = foreground,
        onSurface = foreground,
        onSurfaceVariant = if (dark) Color(0xFFE6E6E6) else Color(0xFF1A1A1A),
        outline = if (dark) Color(0xFFBDBDBD) else Color(0xFF3A3A3A),
        outlineVariant = if (dark) Color(0xFF8C8C8C) else Color(0xFF6B6B6B),
    )
}

/** The stored #RRGGBB accent, or the brand colour when it cannot be read. */
private fun parseAccentColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(BrandColor)

private fun Context.findActivity(): Activity? {
    var context: Context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return context as? Activity
}
