package com.jarves.mh.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.jarves.mh.R
import com.jarves.mh.ui.glass.ArtefactWallpaper
import com.jarves.mh.ui.glass.Fluid
import com.jarves.mh.ui.glass.GlassSettings
import com.jarves.mh.ui.glass.LocalBackdrop
import com.jarves.mh.ui.glass.MotionSettings
import com.jarves.mh.ui.glass.ProvideGlassHaptics
import com.jarves.mh.ui.glass.SystemAccessibility
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * Artefact semantic Candy accents (identical in Light and Dark themes).
 * Reserved for primary action pills, active toggles, refraction accents, and status indicators.
 */
object Candy {
    val Sky = Color(0xFF0A84FF)
    val Tomato = Color(0xFFFF5B4F)
    val Lemon = Color(0xFFFFC21A)
    val Lime = Color(0xFF34C759)
    val Mint = Color(0xFF00BFB3)
    val Tangerine = Color(0xFFFF9F0A)
    val Grape = Color(0xFF5E5CE6)
    val Bubblegum = Color(0xFFFF4F8B)
}

// Semantic aliases mapped cleanly onto Artefact Atmospheric Studio + Candy accents
val PocketOrange = Candy.Sky
val PocketBlue = Candy.Grape
val PocketGreen = Candy.Lime
val PocketBackground = Color(0xFF060913)
val PocketSurface = Color(0xFF12192B)
val PocketSurfaceVariant = Color(0xFF1A233A)
val PocketOutline = Color(0xFF334155)

@Immutable
data class CardTone(val top: Color, val bottom: Color, val ink: Color, val accent: Color)

enum class Tone {
    Studio,
    Elevated,
    Sky,
    Mint,
}

@Immutable
data class ClearColors(
    val dark: Boolean,
    val wall: List<Color>,
    val blooms: List<Pair<Color, Float>>,
    val hero: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val line: Color,
    val glass: Color,
    val rim: Color,
    val frost: Color,
    val desk: Color,
    val capsule: Color,
    val tones: Map<Tone, CardTone>,
    val clean: Boolean = false,
) {
    val canvas: Color get() = wall[wall.size / 2]
    val solidPanel: Color get() = frost.copy(alpha = 1f)
    fun tone(t: Tone): CardTone = tones.getValue(t)
}

private val InkLight = Color(0xFF0F172A)
private val InkDark = Color(0xFFF1F5F9)

private val LightTones = mapOf(
    Tone.Studio to CardTone(Color(0xFFFFFFFF).copy(alpha = 0.72f), Color(0xFFF1F5FC).copy(alpha = 0.62f), InkLight, Color(0xFF475569)),
    Tone.Elevated to CardTone(Color(0xFFFFFFFF).copy(alpha = 0.80f), Color(0xFFEEF3FC).copy(alpha = 0.68f), InkLight, Candy.Sky),
    Tone.Sky to CardTone(Color(0xFFF7FBFF).copy(alpha = 0.78f), Color(0xFFE6F0FF).copy(alpha = 0.66f), InkLight, Candy.Sky),
    Tone.Mint to CardTone(Color(0xFFF4FEFC).copy(alpha = 0.78f), Color(0xFFE3F7F3).copy(alpha = 0.66f), InkLight, Candy.Mint),
)

private val DarkTones = mapOf(
    Tone.Studio to CardTone(Color(0xFF161F33).copy(alpha = 0.62f), Color(0xFF0E1424).copy(alpha = 0.56f), InkDark, Color(0xFF94A3B8)),
    Tone.Elevated to CardTone(Color(0xFF1C2740).copy(alpha = 0.68f), Color(0xFF11192B).copy(alpha = 0.60f), InkDark, Candy.Sky),
    Tone.Sky to CardTone(Color(0xFF152540).copy(alpha = 0.68f), Color(0xFF0E182D).copy(alpha = 0.60f), InkDark, Candy.Sky),
    Tone.Mint to CardTone(Color(0xFF11262D).copy(alpha = 0.68f), Color(0xFF0C1A20).copy(alpha = 0.60f), InkDark, Candy.Mint),
)

val LightClear = ClearColors(
    dark = false,
    wall = listOf(Color(0xFFF2F6FC), Color(0xFFE8EFFA), Color(0xFFF3F6FB)),
    blooms = listOf(
        Color(0xFFFFFFFF) to 0.58f,
        Color(0xFF93C5FD) to 0.30f,
        Color(0xFFC4B5FD) to 0.24f,
        Color(0xFF99F6E4) to 0.22f,
        Color(0xFFFFFFFF) to 0.28f,
    ),
    hero = InkLight,
    ink = InkLight,
    inkSoft = InkLight.copy(alpha = 0.66f),
    inkFaint = InkLight.copy(alpha = 0.42f),
    line = InkLight.copy(alpha = 0.09f),
    glass = Color.White.copy(alpha = 0.58f),
    rim = Color.White.copy(alpha = 0.72f),
    frost = Color(0xFFF8FAFC).copy(alpha = 0.88f),
    desk = Color(0xFFF1F5F9),
    capsule = Color(0xFFFFFFFF).copy(alpha = 0.68f),
    tones = LightTones,
)

val DarkClear = ClearColors(
    dark = true,
    wall = listOf(Color(0xFF060913), Color(0xFF0B1224), Color(0xFF070B16)),
    blooms = listOf(
        Color(0xFF2563EB) to 0.26f,
        Color(0xFF0EA5E9) to 0.22f,
        Color(0xFF6366F1) to 0.20f,
        Color(0xFF00BFB3) to 0.18f,
        Color(0xFFE2E8F0) to 0.05f,
    ),
    hero = InkDark,
    ink = InkDark,
    inkSoft = InkDark.copy(alpha = 0.68f),
    inkFaint = InkDark.copy(alpha = 0.44f),
    line = Color.White.copy(alpha = 0.11f),
    glass = Color(0xFFCBD5E1).copy(alpha = 0.10f),
    rim = Color.White.copy(alpha = 0.22f),
    frost = Color(0xFF0E1526).copy(alpha = 0.88f),
    desk = Color(0xFF080B12),
    capsule = Color(0xFF10182B).copy(alpha = 0.62f),
    tones = DarkTones,
)

val LocalClearColors = staticCompositionLocalOf { DarkClear }

val clear: ClearColors
    @Composable get() = LocalClearColors.current

/**
 * Live typography face switcher: Outfit (Artefact default) or device System font.
 */
object AppFont {
    var system by mutableStateOf(false)

    fun load(context: Context) {
        system = context.getSharedPreferences("artefact_app", Context.MODE_PRIVATE).getBoolean("systemFont", false)
    }

    fun update(context: Context, useSystem: Boolean) {
        system = useSystem
        context.getSharedPreferences("artefact_app", Context.MODE_PRIVATE).edit().putBoolean("systemFont", useSystem).apply()
    }
}

/**
 * Live surface mode switcher: Liquid Glass (default) vs Clean (solid calm surfaces).
 */
object ClearAppearance {
    var clean by mutableStateOf(false)

    fun load(context: Context) {
        val prefs = context.getSharedPreferences("artefact_app", Context.MODE_PRIVATE)
        clean = prefs.getBoolean("cleanAppearance", SystemAccessibility.highContrast(context))
    }

    fun update(context: Context, isClean: Boolean) {
        clean = isClean
        context.getSharedPreferences("artefact_app", Context.MODE_PRIVATE).edit().putBoolean("cleanAppearance", isClean).apply()
    }
}

val ExpressiveDisplayFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
)

val ExpressiveBodyFontFamily = ExpressiveDisplayFontFamily

val ExpressiveMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
)

/**
 * Artefact ClearType scale: locked to 5 core visual sizes (26sp, 18sp, 15sp, 13sp, 12sp),
 * slashed zeros + tabular figures ("tnum, zero") on numbers & labels, and Medium (500) weight
 * floor on 12sp-13sp small text.
 */
object ClearType {
    private val face: FontFamily
        get() = if (AppFont.system) FontFamily.Default else ExpressiveDisplayFontFamily

    val Headline: TextStyle
        get() = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp)
    val Title: TextStyle
        get() = TextStyle(fontFamily = face, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp)
    val Number: TextStyle
        get() = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, fontFeatureSettings = "tnum, zero")
    val Body: TextStyle
        get() = TextStyle(fontFamily = face, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
    val BodyStrong: TextStyle
        get() = TextStyle(fontFamily = face, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp)
    val Label: TextStyle
        get() = TextStyle(fontFamily = face, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = "tnum, zero")
    val Caption: TextStyle
        get() = TextStyle(fontFamily = face, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum, zero")
    val Eyebrow: TextStyle
        get() = TextStyle(fontFamily = face, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp, fontFeatureSettings = "tnum, zero")
}

/**
 * Motion facade delegating to Artefact's live-scaled [MotionSettings], [GlassMotion], and [Fluid].
 */
object KintixMotion {
    val SpatialIntOffset
        get() = spring<IntOffset>(
            dampingRatio = MotionSettings.damping(0.84f),
            stiffness = MotionSettings.stiffness(380f),
        )
    val TactileFloat
        get() = spring<Float>(
            dampingRatio = MotionSettings.damping(0.76f),
            stiffness = MotionSettings.stiffness(440f),
        )
    val DropletFloat
        get() = spring<Float>(
            dampingRatio = MotionSettings.damping(0.72f),
            stiffness = MotionSettings.stiffness(360f),
        )
    val SizeSpring
        get() = spring<IntSize>(
            dampingRatio = MotionSettings.damping(0.84f),
            stiffness = MotionSettings.stiffness(380f),
        )

    fun <S> directionalPageTransition(forward: Boolean): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        val enterDir = if (forward) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
        val exitDir = if (forward) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
        (slideIntoContainer(towards = enterDir, animationSpec = SpatialIntOffset) { fullWidth -> (fullWidth * 0.18f).toInt() } +
            scaleIn(initialScale = 0.97f, animationSpec = Fluid.quick()) +
            fadeIn(animationSpec = Fluid.fade()))
            .togetherWith(
                slideOutOfContainer(towards = exitDir, animationSpec = SpatialIntOffset) { fullWidth -> (fullWidth * 0.12f).toInt() } +
                    scaleOut(targetScale = 0.975f, animationSpec = Fluid.dismiss()) +
                    fadeOut(animationSpec = Fluid.fade()),
            )
    }

    fun <S> modalDepthTransition(enteringDetail: Boolean): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        if (enteringDetail) {
            (slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, SpatialIntOffset) { (it * 0.07f).toInt() } +
                scaleIn(initialScale = 0.96f, animationSpec = Fluid.quick()) +
                fadeIn(Fluid.fade()))
                .togetherWith(
                    scaleOut(targetScale = 0.97f, animationSpec = Fluid.dismiss()) +
                        fadeOut(Fluid.fade()),
                )
        } else {
            (scaleIn(initialScale = 0.97f, animationSpec = Fluid.quick()) +
                fadeIn(Fluid.fade()))
                .togetherWith(
                    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, SpatialIntOffset) { (it * 0.07f).toInt() } +
                        scaleOut(targetScale = 0.96f, animationSpec = Fluid.dismiss()) +
                        fadeOut(Fluid.fade()),
                )
        }
    }
}

// Atmospheric Studio Dark — deep midnight indigo-slate + Candy accents
private val DarkColors = darkColorScheme(
    primary = Candy.Sky,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF152C4E),
    onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1A2338),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Candy.Mint,
    onTertiary = Color(0xFF042623),
    tertiaryContainer = Color(0xFF0E2F31),
    onTertiaryContainer = Color(0xFFBDF5F0),
    error = Candy.Tomato,
    onError = Color.White,
    errorContainer = Color(0xFF3E181D),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF060913),
    onBackground = InkDark,
    surface = Color(0xFF0E1526),
    onSurface = InkDark,
    surfaceVariant = Color(0xFF172136),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF060913),
    surfaceContainerLow = Color(0xFF0E1526),
    surfaceContainer = Color(0xFF131C30),
    surfaceContainerHigh = Color(0xFF1A253D),
    surfaceContainerHighest = Color(0xFF23304D),
    outline = Color(0xFF3B4C6B),
    outlineVariant = Color(0xFF25324B),
    scrim = Color(0xFF04060C),
)

// Atmospheric Studio Light — crisp glacier alabaster + Candy accents
private val LightColors = lightColorScheme(
    primary = Candy.Sky,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF082752),
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5EDF9),
    onSecondaryContainer = InkLight,
    tertiary = Candy.Mint,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD2F6F2),
    onTertiaryContainer = Color(0xFF032D2A),
    error = Candy.Tomato,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E2),
    onErrorContainer = Color(0xFF4F100D),
    background = Color(0xFFF2F6FC),
    onBackground = InkLight,
    surface = Color(0xFFFFFFFF),
    onSurface = InkLight,
    surfaceVariant = Color(0xFFE6EDF8),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F9FE),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEEF4FC),
    surfaceContainerHighest = Color(0xFFE2EBF8),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFD2DFEE),
    scrim = Color(0xFF0F172A),
)

internal fun harmonizeDynamicColorScheme(base: ColorScheme, isDark: Boolean): ColorScheme {
    if (!isDark) {
        return base.copy(
            background = if (base.background.luminance() > 0.985f) lerp(base.background, base.primary, 0.03f) else base.background,
            scrim = lerp(base.primaryContainer, Color(0xFF0F172A), 0.7f),
        )
    }
    val slateFloor = lerp(Color(0xFF060913), base.primary, 0.06f)
    fun liftSurface(color: Color, minFactor: Float): Color {
        val floor = lerp(slateFloor, base.surfaceContainerHigh, minFactor * 0.3f)
        return if (color.luminance() < 0.018f) lerp(color, floor, 0.65f) else lerp(color, floor, 0.22f)
    }
    return base.copy(
        background = liftSurface(base.background, 0.15f),
        surface = liftSurface(base.surface, 0.30f),
        surfaceContainerLowest = liftSurface(base.surfaceContainerLowest, 0.10f),
        surfaceContainerLow = liftSurface(base.surfaceContainerLow, 0.25f),
        surfaceContainer = liftSurface(base.surfaceContainer, 0.45f),
        surfaceContainerHigh = liftSurface(base.surfaceContainerHigh, 0.65f),
        surfaceContainerHighest = liftSurface(base.surfaceContainerHighest, 0.85f),
        scrim = Color(0xFF04060C),
    )
}

/**
 * 5-size Typography scale mapped cleanly onto Material 3 roles:
 * 26sp (display/headline), 18sp (title), 15sp (body), 13sp (labelLarge/titleSmall), 12sp (caption/labelSmall).
 * Zero thin weights on small text (Medium 500 minimum on 12sp-13sp) and slashed zeros + tabular figures on labels.
 */
@Composable
private fun rememberStudioTypography(useSystemFont: Boolean): Typography = remember(useSystemFont) {
    val face = if (useSystemFont) FontFamily.Default else ExpressiveDisplayFontFamily
    val headline26 = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp)
    val title18 = TextStyle(fontFamily = face, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp)
    val body15 = TextStyle(fontFamily = face, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
    val label13 = TextStyle(fontFamily = face, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = "tnum, zero")
    val caption12 = TextStyle(fontFamily = face, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum, zero")
    Typography(
        displayLarge = headline26,
        displayMedium = headline26,
        displaySmall = headline26,
        headlineLarge = headline26,
        headlineMedium = headline26,
        headlineSmall = title18.copy(fontWeight = FontWeight.Bold),
        titleLarge = title18.copy(fontWeight = FontWeight.Bold),
        titleMedium = body15.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = label13.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = body15,
        bodyMedium = body15,
        bodySmall = caption12,
        labelLarge = label13.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = caption12.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = caption12.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.25.sp),
    )
}

val ExpressiveTypography: Typography
    get() {
        val face = if (AppFont.system) FontFamily.Default else ExpressiveDisplayFontFamily
        val headline26 = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp)
        val title18 = TextStyle(fontFamily = face, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp)
        val body15 = TextStyle(fontFamily = face, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
        val label13 = TextStyle(fontFamily = face, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = "tnum, zero")
        val caption12 = TextStyle(fontFamily = face, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum, zero")
        return Typography(
            displayLarge = headline26,
            displayMedium = headline26,
            displaySmall = headline26,
            headlineLarge = headline26,
            headlineMedium = headline26,
            headlineSmall = title18.copy(fontWeight = FontWeight.Bold),
            titleLarge = title18.copy(fontWeight = FontWeight.Bold),
            titleMedium = body15.copy(fontWeight = FontWeight.SemiBold),
            titleSmall = label13.copy(fontWeight = FontWeight.SemiBold),
            bodyLarge = body15,
            bodyMedium = body15,
            bodySmall = caption12,
            labelLarge = label13.copy(fontWeight = FontWeight.SemiBold),
            labelMedium = caption12.copy(fontWeight = FontWeight.SemiBold),
            labelSmall = caption12.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.25.sp),
        )
    }

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(26.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

enum class AppThemeMode { SYSTEM, DARK, LIGHT }

@Composable
fun ClearTheme(
    dark: Boolean,
    cleanAppearance: Boolean = ClearAppearance.clean,
    content: @Composable () -> Unit,
) {
    val base = if (dark) DarkClear else LightClear
    val colors = remember(base, cleanAppearance) {
        if (cleanAppearance) {
            val paper = if (dark) Color(0xFF141923) else Color.White
            val canvas = if (dark) Color(0xFF0A0C10) else Color(0xFFF3F5F8)
            val neutral = CardTone(paper, paper, base.ink, base.tone(Tone.Studio).accent)
            base.copy(
                clean = true,
                desk = canvas,
                wall = listOf(canvas, canvas),
                glass = paper,
                frost = paper,
                capsule = paper,
                tones = Tone.entries.associateWith { neutral },
            )
        } else {
            base
        }
    }
    CompositionLocalProvider(LocalClearColors provides colors, content = content)
}

@Composable
fun KintixAmbientCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    Box(modifier = modifier.fillMaxSize()) {
        ArtefactWallpaper(
            wallpaper = GlassSettings.wallpaper,
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(backdrop),
        )
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

@Composable
fun PocketTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val rawScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (isDark) DarkColors else LightColors
    }
    val colorScheme = remember(rawScheme, isDark, dynamicColor) {
        if (dynamicColor) harmonizeDynamicColorScheme(rawScheme, isDark) else rawScheme
    }
    val typography = rememberStudioTypography(AppFont.system)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    // In Liquid Glass mode, make Material 3 background transparent and surface containers translucent
    // glass-tinted layers so EVERY screen (Projects, Agent, Workspace, Terminal, Settings) reveals
    // the live Aurora/Liquid ArtefactWallpaper underneath. In Clean mode, restore crisp solid surfaces.
    val effectiveScheme = remember(colorScheme, ClearAppearance.clean, isDark) {
        if (ClearAppearance.clean) {
            colorScheme
        } else {
            val sAlpha = if (isDark) 0.64f else 0.76f
            val cAlpha = if (isDark) 0.68f else 0.78f
            val hiAlpha = if (isDark) 0.74f else 0.84f
            colorScheme.copy(
                background = Color.Transparent,
                surface = colorScheme.surface.copy(alpha = sAlpha),
                surfaceVariant = colorScheme.surfaceVariant.copy(alpha = sAlpha),
                surfaceContainerLowest = colorScheme.surfaceContainerLowest.copy(alpha = 0.50f),
                surfaceContainerLow = colorScheme.surfaceContainerLow.copy(alpha = sAlpha),
                surfaceContainer = colorScheme.surfaceContainer.copy(alpha = cAlpha),
                surfaceContainerHigh = colorScheme.surfaceContainerHigh.copy(alpha = hiAlpha),
                surfaceContainerHighest = colorScheme.surfaceContainerHighest.copy(alpha = hiAlpha),
                outlineVariant = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.10f),
            )
        }
    }
    ClearTheme(dark = isDark, cleanAppearance = ClearAppearance.clean) {
        ProvideGlassHaptics {
            MaterialTheme(
                colorScheme = effectiveScheme,
                typography = typography,
                shapes = ExpressiveShapes,
            ) {
                KintixAmbientCanvas { content() }
            }
        }
    }
}
