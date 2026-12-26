package com.jarves.mh.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarves.mh.ui.theme.Candy
import com.jarves.mh.ui.theme.ClearType
import com.jarves.mh.ui.theme.clear
import com.kyant.backdrop.drawBackdrop
import kotlinx.coroutines.delay

val solidGlass: Boolean
    @Composable get() = clear.clean || GlassSettings.reduceTransparency

/**
 * Real layered refractive glass modifier sampling [LocalBackdrop] via Kyant Backdrop,
 * with automatic Clean / Reduce Transparency solid fallback.
 */
@Composable
fun Modifier.artefactGlass(
    shape: Shape,
    wash: Color = clear.glass,
    blur: Dp = 10.dp,
    lensHeight: Dp = 14.dp,
    lensAmount: Dp = 20.dp,
    styleOverride: ArtefactGlassStyle? = null,
    rimColor: Color = clear.rim,
): Modifier {
    val c = clear
    if (solidGlass) {
        return clip(shape)
            .background(c.solidPanel)
            .border(1.dp, c.line, shape)
    }
    val backdrop = LocalBackdrop.current
    val style = styleOverride ?: GlassSettings.style
    val tintedWash = if (wash.isSpecified) wash.glassTint(style) else Color.Unspecified
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        shadow = null,
        effects = {
            glassEffects(
                style = style,
                blurPx = blur.toPx(),
                refractionHeightPx = lensHeight.toPx(),
                refractionAmountPx = lensAmount.toPx(),
            )
        },
        highlight = { glassHighlight(style) },
        onDrawSurface = {
            if (tintedWash.isSpecified) drawRect(tintedWash)
        },
    ).border(0.75.dp, rimColor, shape)
}

/**
 * Group fade entrance (anti-slop Rule 9): uses CompositingStrategy.Offscreen so overlapping
 * shadows and child layers fade as one crisp group without bleeding through each other.
 */
fun Modifier.riseIn(delayMs: Int = 0, offsetY: Dp = 10.dp): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        progress.animateTo(1f, animationSpec = Fluid.rise())
    }
    val p = progress.value
    graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        alpha = p
        translationY = (1f - p) * offsetY.toPx()
    }
}

/**
 * 44dp tactile refractive circular icon button.
 */
@Composable
fun GlassCircle(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = clear.ink,
    wash: Color = clear.glass,
) {
    val feel = rememberFeel()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = GlassMotion.shape(),
        label = "glassCircleScale",
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .artefactGlass(shape = CircleShape, wash = wash, blur = 8.dp, lensHeight = 10.dp, lensAmount = 16.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    feel(Feel.Tap)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * 48dp capsule CTA button with Candy tint or refractive glass wash, single-line non-wrapping label,
 * and spring press + haptic feedback.
 */
@Composable
fun GlassPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = Color.Unspecified,
    enabled: Boolean = true,
) {
    val feel = rememberFeel()
    val c = clear
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = GlassMotion.shape(),
        label = "glassPillScale",
    )
    val hasTint = tint.isSpecified
    val contentColor = when {
        !hasTint -> c.ink
        tint == Candy.Lemon -> Color(0xFF0F172A)
        else -> Color.White
    }
    val surfaceModifier = if (hasTint) {
        Modifier
            .shadow(
                elevation = 10.dp,
                shape = Capsule,
                ambientColor = tint.copy(alpha = 0.35f),
                spotColor = tint.copy(alpha = 0.30f),
            )
            .clip(Capsule)
            .background(if (enabled) tint else tint.copy(alpha = 0.45f))
            .border(0.75.dp, Color.White.copy(alpha = 0.28f), Capsule)
    } else {
        Modifier.artefactGlass(shape = Capsule, wash = c.glass, blur = 10.dp, lensHeight = 12.dp, lensAmount = 18.dp)
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .then(surfaceModifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    feel(Feel.Tap)
                    onClick()
                },
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                style = ClearType.Label.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * High-contrast monochrome studio filter/preset chip (`DeskChip`):
 * Dark mode active = #E2E8F0 fill / #0F172A ink; Light mode active = #0F172A fill / #FFFFFF ink.
 * Strictly single-line (`maxLines = 1, softWrap = false`) so labels never wrap on narrow phones.
 */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val feel = rememberFeel()
    val c = clear
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = GlassMotion.shape(),
        label = "glassChipScale",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected && c.dark -> Color(0xFFE2E8F0)
            selected && !c.dark -> Color(0xFF0F172A)
            else -> if (c.dark) Color(0xFF171B23) else Color.White.copy(alpha = 0.85f)
        },
        animationSpec = Fluid.quick(),
        label = "glassChipBg",
    )
    val textColor by animateColorAsState(
        targetValue = when {
            selected && c.dark -> Color(0xFF0F172A)
            selected && !c.dark -> Color.White
            else -> c.inkSoft
        },
        animationSpec = Fluid.quick(),
        label = "glassChipInk",
    )
    val borderColor = if (selected) Color.Transparent else c.line

    Box(
        modifier = modifier
            .height(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(Capsule)
            .background(bgColor)
            .border(1.dp, borderColor, Capsule)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = {
                    feel(Feel.Tick)
                    onClick()
                },
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leading != null) leading()
            Text(
                text = label,
                style = ClearType.Label.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tactile Artefact pill switch with spring thumb and detent haptic.
 */
@Composable
fun GlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Candy.Sky,
) {
    val feel = rememberFeel()
    val c = clear
    val trackColor by animateColorAsState(
        targetValue = if (checked) activeColor else if (c.dark) Color(0xFF242A36) else Color(0xFFCBD5E1),
        animationSpec = Fluid.quick(),
        label = "glassToggleTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = MotionSettings.damping(0.66f),
            stiffness = MotionSettings.stiffness(480f),
        ),
        label = "glassToggleThumb",
    )

    Box(
        modifier = modifier
            .width(50.dp)
            .height(30.dp)
            .clip(Capsule)
            .background(trackColor)
            .border(0.75.dp, if (checked) Color.White.copy(alpha = 0.25f) else c.line, Capsule)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = {
                    feel(if (!checked) Feel.ToggleOn else Feel.ToggleOff)
                    onCheckedChange(!checked)
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/**
 * Truncates long filenames, project names, and model IDs in the middle (head…tail)
 * so shared prefixes and version/file extensions remain distinguishable (anti-slop Rule 7).
 */
fun middleTruncate(text: String, maxChars: Int = 28): String {
    if (text.length <= maxChars || maxChars < 7) return text
    val keep = maxChars - 1
    val head = (keep * 3) / 5
    val tail = keep - head
    return text.take(head) + "…" + text.takeLast(tail)
}
