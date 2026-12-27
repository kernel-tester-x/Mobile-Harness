package com.jarves.mh.ui.glass

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight

@Immutable
data class ArtefactGlassStyle(
    val blur: Float = 1f,
    val refractionHeight: Float = 1f,
    val refractionAmount: Float = 1f,
    val depthEffect: Boolean = false,
    val chromaticAberration: Boolean = false,
    val saturation: Float = 1.5f,
    val brightness: Float = 0f,
    val tint: Float = 1f,
    val highlight: Float = 1f,
) {
    companion object {
        val Default = ArtefactGlassStyle()
        val Frosted = ArtefactGlassStyle(blur = 2.4f, tint = 1.8f, refractionAmount = 0.7f, saturation = 1.3f)
        val MenuFrost = ArtefactGlassStyle(blur = 1.5f, refractionHeight = 0f, refractionAmount = 0f, tint = 1f, saturation = 1.2f, brightness = 0.08f)
        val MenuFrostDark = MenuFrost.copy(brightness = -0.3f)
        val Crystal = ArtefactGlassStyle(blur = 0.35f, refractionHeight = 1.45f, refractionAmount = 1.55f, depthEffect = true, chromaticAberration = true, tint = 0.65f, saturation = 1.65f)
        val Lite = ArtefactGlassStyle(blur = 0f, refractionHeight = 0f, refractionAmount = 0f, tint = 1.4f)
        val Presets = listOf(Default, Frosted, Crystal, Lite)
        val PresetNames = listOf("Clear", "Frosted", "Crystal", "Lite")
    }
}

enum class Wallpaper {
    Minimal,
    Aurora,
    Liquid,
}

object GlassSettings {
    private const val PREFS = "artefact_glass"

    // Default to Aurora + Crystal so real Kyant lens refraction & chromatic aberration are immediately visible.
    var wallpaper: Wallpaper by mutableStateOf(Wallpaper.Aurora)
    var style: ArtefactGlassStyle by mutableStateOf(ArtefactGlassStyle.Crystal)
    var haptics: Boolean by mutableStateOf(true)
    var reduceTransparency: Boolean by mutableStateOf(false)
        private set

    fun updateWallpaper(context: Context, w: Wallpaper) {
        wallpaper = w
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("wallpaper", w.name).apply()
    }

    fun updateReduceTransparency(context: Context, on: Boolean) {
        reduceTransparency = on
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("reduceTransparency", on).apply()
    }

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val d = ArtefactGlassStyle.Crystal
        style = ArtefactGlassStyle(
            blur = p.getFloat("blur", d.blur),
            refractionHeight = p.getFloat("refractionHeight", d.refractionHeight),
            refractionAmount = p.getFloat("refractionAmount", d.refractionAmount),
            depthEffect = p.getBoolean("depthEffect", d.depthEffect),
            chromaticAberration = p.getBoolean("chromaticAberration", d.chromaticAberration),
            saturation = p.getFloat("saturation", d.saturation),
            brightness = p.getFloat("brightness", d.brightness),
            tint = p.getFloat("tint", d.tint),
            highlight = p.getFloat("highlight", d.highlight),
        )
        haptics = p.getBoolean("haptics", true)
        reduceTransparency = p.getBoolean("reduceTransparency", SystemAccessibility.highContrast(context))
        wallpaper = runCatching {
            Wallpaper.valueOf(p.getString("wallpaper", null) ?: "Aurora")
        }.getOrDefault(Wallpaper.Aurora)
        MotionSettings.load(context)
    }

    fun update(context: Context, s: ArtefactGlassStyle) {
        style = s
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putFloat("blur", s.blur)
            .putFloat("refractionHeight", s.refractionHeight)
            .putFloat("refractionAmount", s.refractionAmount)
            .putBoolean("depthEffect", s.depthEffect)
            .putBoolean("chromaticAberration", s.chromaticAberration)
            .putFloat("saturation", s.saturation)
            .putFloat("brightness", s.brightness)
            .putFloat("tint", s.tint)
            .putFloat("highlight", s.highlight)
            .apply()
    }

    fun updateHaptics(context: Context, on: Boolean) {
        haptics = on
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("haptics", on).apply()
    }
}

fun BackdropEffectScope.glassEffects(
    style: ArtefactGlassStyle,
    blurPx: Float,
    refractionHeightPx: Float,
    refractionAmountPx: Float,
    depthEffect: Boolean = false,
) {
    if (style.saturation == 1.5f && style.brightness == 0f) {
        vibrancy()
    } else {
        colorControls(brightness = style.brightness, saturation = style.saturation)
    }
    if (style.blur > 0f && blurPx > 0f) {
        blur(blurPx * style.blur)
    }
    if (style.refractionHeight > 0f && style.refractionAmount > 0f && refractionHeightPx > 0f) {
        lens(
            refractionHeightPx * style.refractionHeight,
            refractionAmountPx * style.refractionAmount,
            depthEffect = depthEffect || style.depthEffect,
            chromaticAberration = style.chromaticAberration,
        )
    }
}

fun Color.glassTint(style: ArtefactGlassStyle): Color {
    val frost = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 1f + 0.45f * style.blur.coerceIn(0f, 3f) else 1f
    val k = style.tint * frost
    return if (k == 1f) this else copy(alpha = (alpha * k).coerceIn(0f, 1f))
}

fun glassHighlight(style: ArtefactGlassStyle, base: Highlight = Highlight.Default): Highlight? =
    if (style.highlight <= 0f) null else base.copy(alpha = style.highlight.coerceIn(0f, 1f))
