package com.jarves.mh.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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

// Semantic brand & status accents (preserved names for cross-screen compatibility)
val PocketOrange = Color(0xFF93B8FF)
val PocketBlue = Color(0xFFC5C4FF)
val PocketGreen = Color(0xFF7ED9A4)
val PocketBackground = Color(0xFF151824)
val PocketSurface = Color(0xFF1B1F2E)
val PocketSurfaceVariant = Color(0xFF242A3E)
val PocketOutline = Color(0xFF3A435E)

val ExpressiveDisplayFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
)

val ExpressiveBodyFontFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold),
)

val ExpressiveMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
)

/**
 * Shared ColorOS-inspired motion curves: fluid, zero-harshness springs with gentle settle
 * and spatial continuity across tabs, sheets, folders, and cards.
 */
object KintixMotion {
    val SpatialIntOffset = spring<IntOffset>(
        dampingRatio = 0.88f,
        stiffness = 380f,
    )
    val TactileFloat = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 440f,
    )
    val DropletFloat = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 340f,
    )
    val SizeSpring = spring<IntSize>(
        dampingRatio = 0.86f,
        stiffness = 380f,
    )

    fun <S> directionalPageTransition(forward: Boolean): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        val enterDir = if (forward) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
        val exitDir = if (forward) AnimatedContentTransitionScope.SlideDirection.Start else AnimatedContentTransitionScope.SlideDirection.End
        (slideIntoContainer(towards = enterDir, animationSpec = SpatialIntOffset) { fullWidth -> (fullWidth * 0.22f).toInt() } +
            scaleIn(initialScale = 0.965f, animationSpec = tween(240)) +
            fadeIn(animationSpec = tween(220)))
            .togetherWith(
                slideOutOfContainer(towards = exitDir, animationSpec = SpatialIntOffset) { fullWidth -> (fullWidth * 0.14f).toInt() } +
                    scaleOut(targetScale = 0.97f, animationSpec = tween(180)) +
                    fadeOut(animationSpec = tween(160)),
            )
    }

    fun <S> modalDepthTransition(enteringDetail: Boolean): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        if (enteringDetail) {
            (slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, SpatialIntOffset) { (it * 0.08f).toInt() } +
                scaleIn(initialScale = 0.95f, animationSpec = tween(240)) +
                fadeIn(tween(220)))
                .togetherWith(
                    scaleOut(targetScale = 0.96f, animationSpec = tween(200)) +
                        fadeOut(tween(170)),
                )
        } else {
            (scaleIn(initialScale = 0.96f, animationSpec = tween(240)) +
                fadeIn(tween(220)))
                .togetherWith(
                    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, SpatialIntOffset) { (it * 0.08f).toInt() } +
                        scaleOut(targetScale = 0.96f, animationSpec = tween(190)) +
                        fadeOut(tween(170)),
                )
        }
    }
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFF96BCFF),
    onPrimary = Color(0xFF0A2A66),
    primaryContainer = Color(0xFF21458E),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFFC8C2FF),
    onSecondary = Color(0xFF242162),
    secondaryContainer = Color(0xFF343178),
    onSecondaryContainer = Color(0xFFE6E4FF),
    tertiary = Color(0xFF82DFA9),
    onTertiary = Color(0xFF043820),
    tertiaryContainer = Color(0xFF145234),
    onTertiaryContainer = Color(0xFFB4F8CF),
    error = Color(0xFFFF8F88),
    onError = Color(0xFF5D1513),
    errorContainer = Color(0xFF582220),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF151824),
    onBackground = Color(0xFFEEF1F8),
    surface = Color(0xFF1B1F2E),
    onSurface = Color(0xFFEEF1F8),
    surfaceVariant = Color(0xFF242A3E),
    onSurfaceVariant = Color(0xFFAEB6CA),
    surfaceContainerLowest = Color(0xFF131622),
    surfaceContainerLow = Color(0xFF181C2B),
    surfaceContainer = Color(0xFF1E2335),
    surfaceContainerHigh = Color(0xFF262C42),
    surfaceContainerHighest = Color(0xFF2F3650),
    outline = Color(0xFF4B5572),
    outlineVariant = Color(0xFF333B52),
    scrim = Color(0xFF0E1220),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF235CE0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF071D52),
    secondary = Color(0xFF5350A8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E4FF),
    onSecondaryContainer = Color(0xFF181652),
    tertiary = Color(0xFF147E4E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB0F4CA),
    onTertiaryContainer = Color(0xFF002111),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3F6FC),
    onBackground = Color(0xFF181C27),
    surface = Color(0xFFFCFDFF),
    onSurface = Color(0xFF181C27),
    surfaceVariant = Color(0xFFE7ECF7),
    onSurfaceVariant = Color(0xFF50596E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF1FA),
    surfaceContainer = Color(0xFFE6EBF7),
    surfaceContainerHigh = Color(0xFFDEE4F2),
    surfaceContainerHighest = Color(0xFFD4DCEC),
    outline = Color(0xFF7B859D),
    outlineVariant = Color(0xFFCBD3E4),
    scrim = Color(0xFF1A2236),
)

/**
 * Prevents Android 12-17 wallpaper dynamic dark schemes from collapsing into pure pitch black
 * by gently lifting near-black surface tiers onto a harmonious, primary-tinted slate floor.
 */
internal fun harmonizeDynamicColorScheme(base: ColorScheme, isDark: Boolean): ColorScheme {
    if (!isDark) {
        return base.copy(
            background = if (base.background.luminance() > 0.985f) lerp(base.background, base.primary, 0.03f) else base.background,
            scrim = lerp(base.primaryContainer, Color(0xFF1B2338), 0.7f),
        )
    }
    val slateFloor = lerp(Color(0xFF151824), base.primary, 0.07f)
    fun liftSurface(color: Color, minFactor: Float): Color {
        val floor = lerp(slateFloor, base.surfaceContainerHigh, minFactor * 0.35f)
        return if (color.luminance() < 0.022f) lerp(color, floor, 0.72f) else lerp(color, floor, 0.25f)
    }
    return base.copy(
        background = liftSurface(base.background, 0.2f),
        surface = liftSurface(base.surface, 0.35f),
        surfaceContainerLowest = liftSurface(base.surfaceContainerLowest, 0.1f),
        surfaceContainerLow = liftSurface(base.surfaceContainerLow, 0.3f),
        surfaceContainer = liftSurface(base.surfaceContainer, 0.55f),
        surfaceContainerHigh = liftSurface(base.surfaceContainerHigh, 0.75f),
        surfaceContainerHighest = liftSurface(base.surfaceContainerHighest, 0.95f),
        scrim = lerp(slateFloor, Color(0xFF0E1324), 0.45f),
    )
}

val ExpressiveTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ExpressiveDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.5).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = ExpressiveDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = ExpressiveDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = ExpressiveDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = ExpressiveDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.15).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = ExpressiveDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = ExpressiveDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = ExpressiveBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.05.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = ExpressiveBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.05.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = ExpressiveBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = ExpressiveBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = ExpressiveBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = ExpressiveBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = ExpressiveBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = ExpressiveBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.35.sp,
    ),
)

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

enum class AppThemeMode { SYSTEM, DARK, LIGHT }

@Composable
fun KintixAmbientCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val isDark = bg.luminance() < 0.35f
    val topGlow = remember(bg, primary, isDark) {
        Brush.radialGradient(
            colors = listOf(
                primary.copy(alpha = if (isDark) 0.14f else 0.10f),
                secondary.copy(alpha = if (isDark) 0.06f else 0.05f),
                Color.Transparent,
            ),
            center = Offset(180f, 120f),
            radius = 1050f,
        )
    }
    val bottomGlow = remember(bg, tertiary, isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                tertiary.copy(alpha = if (isDark) 0.055f else 0.045f),
                primary.copy(alpha = if (isDark) 0.075f else 0.055f),
            ),
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .background(topGlow)
            .background(bottomGlow),
        content = content,
    )
}

@Composable
fun PocketTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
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
    val colorScheme = remember(rawScheme, isDark) {
        harmonizeDynamicColorScheme(rawScheme, isDark)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ExpressiveTypography,
        shapes = ExpressiveShapes,
        content = content,
    )
}
