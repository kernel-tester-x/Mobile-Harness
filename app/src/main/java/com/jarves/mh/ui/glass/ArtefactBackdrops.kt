package com.jarves.mh.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarves.mh.ui.theme.Candy
import com.jarves.mh.ui.theme.clear
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

val LocalBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

/**
 * Artefact GlassStage:
 * 1. Wallpaper layer (recorded into wallBackdrop)
 * 2. Screen content layer (recorded into contentBackdrop)
 * 3. Floating chrome layer sampling combined(wallBackdrop, contentBackdrop)
 */
@Composable
fun GlassStage(
    modifier: Modifier = Modifier,
    wallpaper: Wallpaper = GlassSettings.wallpaper,
    content: @Composable BoxScope.() -> Unit,
    chrome: @Composable BoxScope.() -> Unit,
) {
    val wallBackdrop = rememberLayerBackdrop()
    val contentBackdrop = rememberLayerBackdrop()
    val combined = rememberCombinedBackdrop(wallBackdrop, contentBackdrop)

    Box(modifier.fillMaxSize()) {
        ArtefactWallpaper(
            wallpaper = wallpaper,
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(wallBackdrop),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(contentBackdrop),
            content = content,
        )
        CompositionLocalProvider(LocalBackdrop provides combined) {
            Box(
                modifier = Modifier.matchParentSize(),
                content = chrome,
            )
        }
    }
}

/**
 * Procedural Artefact backdrop supporting Minimal (default), Aurora, and Liquid wallpapers,
 * plus instant flat fallback in Clean mode. All radial glows use eased 5-stop alpha ramps
 * (1.00, 0.72, 0.34, 0.09, 0.00) so no hard Mach bands ever appear.
 */
@Composable
fun ArtefactWallpaper(
    modifier: Modifier = Modifier,
    wallpaper: Wallpaper = GlassSettings.wallpaper,
) {
    val c = clear
    if (c.clean) {
        Spacer(modifier.fillMaxSize().background(c.desk))
        return
    }
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val baseBrush = Brush.verticalGradient(c.wall)
                val w = size.width
                val h = size.height
                val minDim = minOf(w, h).coerceAtLeast(1f)

                fun easedRadial(color: Color, peakAlpha: Float, center: Offset, radius: Float): Brush =
                    Brush.radialGradient(
                        0.00f to color.copy(alpha = peakAlpha),
                        0.28f to color.copy(alpha = peakAlpha * 0.72f),
                        0.56f to color.copy(alpha = peakAlpha * 0.34f),
                        0.80f to color.copy(alpha = peakAlpha * 0.09f),
                        1.00f to Color.Transparent,
                        center = center,
                        radius = radius.coerceAtLeast(1f),
                    )

                val overlays: List<Brush> = when (wallpaper) {
                    Wallpaper.Minimal -> {
                        val glowColor = if (c.dark) Color(0xFF94A3B8) else Color.White
                        val peak = if (c.dark) 0.06f else 0.48f
                        listOf(
                            easedRadial(
                                color = glowColor,
                                peakAlpha = peak,
                                center = Offset(w * 0.50f, h * 0.06f),
                                radius = minDim * 0.95f,
                            ),
                        )
                    }
                    Wallpaper.Aurora -> {
                        val centers = listOf(
                            Offset(w * 0.08f, h * 0.14f),
                            Offset(w * 0.92f, h * 0.24f),
                            Offset(w * 0.16f, h * 0.64f),
                            Offset(w * 0.84f, h * 0.76f),
                            Offset(w * 0.50f, h * 0.44f),
                        )
                        c.blooms.take(centers.size).mapIndexed { i, (col, alpha) ->
                            easedRadial(col, alpha, centers[i], minDim * 0.78f)
                        }
                    }
                    Wallpaper.Liquid -> {
                        val orbAlpha = if (c.dark) 0.16f else 0.14f
                        listOf(
                            easedRadial(Candy.Sky, orbAlpha, Offset(w * 0.18f, h * 0.18f), minDim * 0.72f),
                            easedRadial(Candy.Grape, orbAlpha * 0.85f, Offset(w * 0.86f, h * 0.32f), minDim * 0.76f),
                            easedRadial(Candy.Mint, orbAlpha * 0.75f, Offset(w * 0.24f, h * 0.82f), minDim * 0.78f),
                        )
                    }
                }

                onDrawBehind {
                    drawRect(baseBrush)
                    overlays.forEach { drawRect(it) }
                }
            },
    )
}

/**
 * Eased 5-stop top scroll scrim over statusBarsPadding() so scrolled content fades smoothly
 * before reaching the status bar clock or camera cutout without hard edges.
 */
@Composable
fun EasedTopScrim(
    modifier: Modifier = Modifier,
    extraHeight: Dp = 20.dp,
) {
    val base = clear.wall.first()
    val brush = remember(base) {
        Brush.verticalGradient(
            0.00f to base.copy(alpha = 0.94f),
            0.28f to base.copy(alpha = 0.72f),
            0.56f to base.copy(alpha = 0.34f),
            0.80f to base.copy(alpha = 0.09f),
            1.00f to Color.Transparent,
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(brush)
            .statusBarsPadding()
            .height(extraHeight),
    )
}
