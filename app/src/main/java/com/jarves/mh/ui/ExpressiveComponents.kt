package com.jarves.mh.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jarves.mh.R
import com.jarves.mh.ui.glass.Capsule
import com.jarves.mh.ui.glass.EasedTopScrim
import com.jarves.mh.ui.glass.Feel
import com.jarves.mh.ui.glass.Fluid
import com.jarves.mh.ui.glass.GlassMotion
import com.jarves.mh.ui.glass.GlassStage
import com.jarves.mh.ui.glass.MotionSettings
import com.jarves.mh.ui.glass.Squircle
import com.jarves.mh.ui.glass.artefactGlass
import com.jarves.mh.ui.glass.concentricRadius
import com.jarves.mh.ui.glass.rememberFeel
import com.jarves.mh.ui.glass.solidGlass
import com.jarves.mh.ui.theme.Candy
import com.jarves.mh.ui.theme.ClearType
import com.jarves.mh.ui.theme.KintixMotion
import com.jarves.mh.ui.theme.Tone
import com.jarves.mh.ui.theme.clear

/**
 * Extra bottom padding so scrollable lists stay clear of the floating Liquid Glass dock
 * on compact screens without adding dead whitespace on tablet rail layouts.
 */
val LocalExpressiveBottomInset = compositionLocalOf { 0.dp }

data class ExpressiveNavDestination<T>(
    val key: T,
    val label: String,
    val icon: ImageVector,
    val showBadge: Boolean = false,
)

/**
 * Increments immediately whenever the host Lifecycle hits ON_RESUME (e.g. returning from Android
 * system Settings), allowing permission and runtime cards to refresh instantaneously.
 */
@Composable
fun rememberOnResumeTick(): Int {
    val lifecycleOwner = LocalLifecycleOwner.current
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                tick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return tick
}

/**
 * Refractive Artefact Glass brand medallion.
 */
@Composable
fun KintixBrandBadge(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val c = clear
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (solidGlass) 2.dp else 8.dp,
                shape = CircleShape,
                ambientColor = Candy.Sky.copy(alpha = 0.25f),
                spotColor = Candy.Sky.copy(alpha = 0.22f),
            )
            .artefactGlass(
                shape = CircleShape,
                wash = if (c.dark) c.capsule else c.glass,
                blur = 10.dp,
                lensHeight = 10.dp,
                lensAmount = 14.dp,
                rimColor = c.rim,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.kintix_logo_foreground_1795892423802),
            contentDescription = "Mobile Harness",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(CircleShape),
        )
    }
}

/**
 * Artefact Liquid Glass surface powered by real Kyant Backdrop refraction + continuous superellipse
 * shapes, Fresnel highlight rim, and automatic Clean / Reduce Transparency fallback.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = Squircle(32.dp),
    shadowElevation: Dp = 18.dp,
    tintAlpha: Float? = null,
    highlightBorder: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = clear
    val tone = c.tone(Tone.Elevated)
    val wash = if (tintAlpha != null) {
        c.capsule.copy(alpha = tintAlpha.coerceIn(0f, 1f))
    } else {
        if (c.dark) c.capsule else c.glass
    }
    val rimColor = if (highlightBorder) {
        Candy.Sky.copy(alpha = 0.62f)
    } else {
        c.rim
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (solidGlass) 6.dp else shadowElevation,
                shape = shape,
                ambientColor = tone.accent.copy(alpha = if (c.dark) 0.26f else 0.14f),
                spotColor = tone.accent.copy(alpha = if (c.dark) 0.22f else 0.12f),
            )
            .artefactGlass(
                shape = shape,
                wash = wash,
                blur = 14.dp,
                lensHeight = 16.dp,
                lensAmount = 22.dp,
                rimColor = rimColor,
            ),
    ) {
        if (!solidGlass) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            0.00f to Color.Transparent,
                            0.22f to Color.White.copy(alpha = if (c.dark) 0.18f else 0.45f),
                            0.50f to Color.White.copy(alpha = if (c.dark) 0.38f else 0.85f),
                            0.78f to Color.White.copy(alpha = if (c.dark) 0.18f else 0.45f),
                            1.00f to Color.Transparent,
                        ),
                    ),
            )
        }
        content()
    }
}

/**
 * Adaptive Artefact Liquid Glass navigation shell:
 * - Wraps the entire screen in a real 3-layer [GlassStage] (Wallpaper -> Content -> Chrome)
 *   so in-content cards refract the wallpaper and floating docks/pills refract live scrolling content.
 * - Compact (< 600.dp): Floating Liquid Glass capsule dock with concentric Candy-lit lens pill.
 * - Expanded (>= 600.dp): Left frosted NavigationRail.
 */
@Composable
fun <T> ExpressiveNavigationShell(
    destinations: List<ExpressiveNavDestination<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    hideBottomBar: Boolean = false,
    floatingActionButton: (@Composable () -> Unit)? = null,
    railHeader: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val feel = rememberFeel()
    val c = clear

    GlassStage(
        content = {
            EasedTopScrim(modifier = Modifier.align(Alignment.TopCenter))
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isExpanded = maxWidth >= 600.dp
                if (isExpanded) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = c.frost,
                            contentColor = c.ink,
                            header = railHeader?.let { header -> { Box(Modifier.padding(vertical = 12.dp)) { header() } } },
                        ) {
                            Spacer(Modifier.height(8.dp))
                            destinations.forEach { dest ->
                                val isSelected = dest.key == selected
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = {
                                        if (!isSelected) feel(Feel.Tick)
                                        onSelect(dest.key)
                                    },
                                    icon = {
                                        BadgedBox(badge = { if (dest.showBadge) Badge() }) {
                                            Icon(dest.icon, contentDescription = dest.label)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = ClearType.Caption,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = c.ink,
                                        indicatorColor = Candy.Sky,
                                        unselectedIconColor = c.inkSoft,
                                        unselectedTextColor = c.inkSoft,
                                    ),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            CompositionLocalProvider(LocalExpressiveBottomInset provides 20.dp) {
                                content(PaddingValues(0.dp))
                            }
                        }
                    }
                } else {
                    val bottomSpace = if (hideBottomBar) 0.dp else 108.dp
                    CompositionLocalProvider(LocalExpressiveBottomInset provides bottomSpace) {
                        content(PaddingValues(0.dp))
                    }
                }
            }
        },
        chrome = {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isExpanded = maxWidth >= 600.dp
                if (isExpanded) {
                    if (floatingActionButton != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(20.dp),
                        ) {
                            floatingActionButton()
                        }
                    }
                } else {
                    if (floatingActionButton != null && !hideBottomBar) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(end = 20.dp, bottom = 94.dp),
                        ) {
                            floatingActionButton()
                        }
                    }
                    if (!hideBottomBar) {
                        FloatingLiquidGlassNavBar(
                            destinations = destinations,
                            selected = selected,
                            onSelect = { target ->
                                if (target != selected) feel(Feel.Tick)
                                onSelect(target)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun <T> FloatingLiquidGlassNavBar(
    destinations: List<ExpressiveNavDestination<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = destinations.indexOfFirst { it.key == selected }.coerceAtLeast(0)
    val count = destinations.size.coerceAtLeast(1)
    val c = clear
    val solid = solidGlass
    // 3-step concentric geometry: 34.dp outer capsule, 1.dp border, 6.dp inner padding -> 27.dp inner pill
    val outerRadius = 34.dp
    val dockPadding = 6.dp
    val innerRadius = remember { concentricRadius(outerRadius = outerRadius, padding = dockPadding, borderWidth = 1.dp) }
    val innerShape = remember(innerRadius) { Squircle(innerRadius) }

    LiquidGlassSurface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
        shape = Capsule,
        shadowElevation = 22.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dockPadding),
        ) {
            val slotWidth = maxWidth / count
            val lensOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = MotionSettings.damping(0.74f),
                    stiffness = MotionSettings.stiffness(380f),
                ),
                label = "liquidLensOffset",
            )
            // Luminous Candy.Sky Liquid Lens indicator in Glass mode; monochrome pill in Clean mode (zero glass-on-glass)
            val lensBrush = remember(solid, c.dark) {
                if (solid) {
                    val flat = if (c.dark) Color(0xFFE2E8F0) else Color(0xFF0F172A)
                    Brush.verticalGradient(listOf(flat, flat))
                } else {
                    Brush.verticalGradient(
                        0.00f to Candy.Sky,
                        0.55f to lerp(Candy.Sky, Candy.Grape, 0.28f),
                        1.00f to lerp(Candy.Sky, Candy.Grape, 0.45f),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .offset(x = lensOffset)
                    .width(slotWidth)
                    .height(52.dp)
                    .shadow(
                        elevation = if (solid) 0.dp else 10.dp,
                        shape = innerShape,
                        ambientColor = Candy.Sky.copy(alpha = 0.42f),
                        spotColor = Candy.Sky.copy(alpha = 0.36f),
                    )
                    .clip(innerShape)
                    .background(lensBrush)
                    .then(
                        if (!solid) {
                            Modifier.border(0.75.dp, Color.White.copy(alpha = 0.36f), innerShape)
                        } else {
                            Modifier
                        },
                    ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { dest ->
                    val isSelected = dest.key == selected
                    FloatingNavItem(
                        destination = dest,
                        selected = isSelected,
                        solidMode = solid,
                        onClick = { onSelect(dest.key) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> FloatingNavItem(
    destination: ExpressiveNavDestination<T>,
    selected: Boolean,
    solidMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = clear
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.92f
            selected -> 1.03f
            else -> 1f
        },
        animationSpec = GlassMotion.shape(),
        label = "navScale",
    )
    val selectedInk = when {
        !solidMode -> Color.White
        c.dark -> Color(0xFF0F172A)
        else -> Color.White
    }
    val contentTint by animateColorAsState(
        targetValue = if (selected) selectedInk else c.inkSoft,
        animationSpec = Fluid.quick(),
        label = "navTint",
    )

    Box(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .clip(Capsule)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BadgedBox(badge = { if (destination.showBadge) Badge() }) {
                Icon(
                    imageVector = destination.icon,
                    contentDescription = destination.label,
                    tint = contentTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = destination.label,
                style = ClearType.Caption,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentTint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Refractive Artefact Liquid Glass Hero Card:
 * - Real Kyant Backdrop lens refraction (`artefactGlass`) over the live Aurora/Liquid wallpaper.
 * - Soft luminous Candy top sheen + crisp specular catchlight + tinted ambient shadow.
 * - Automatic Clean / Reduce Transparency solid fallback.
 */
@Composable
fun ExpressiveHeroCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit,
) {
    val c = clear
    val solid = solidGlass
    val tone = c.tone(Tone.Elevated)
    val shape = remember { Squircle(28.dp) }
    val animatedAccent by animateColorAsState(
        targetValue = accent,
        animationSpec = Fluid.quick(),
        label = "heroAccent",
    )
    val subtleAccentGlow = remember(animatedAccent, c.dark, solid) {
        val peak = if (solid) 0.06f else if (c.dark) 0.18f else 0.12f
        Brush.verticalGradient(
            0.00f to animatedAccent.copy(alpha = peak),
            0.35f to animatedAccent.copy(alpha = peak * 0.42f),
            0.70f to animatedAccent.copy(alpha = peak * 0.10f),
            1.00f to Color.Transparent,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (solid) 4.dp else if (c.dark) 16.dp else 10.dp,
                shape = shape,
                ambientColor = animatedAccent.copy(alpha = if (c.dark) 0.24f else 0.12f),
                spotColor = animatedAccent.copy(alpha = if (c.dark) 0.22f else 0.10f),
            )
            .artefactGlass(
                shape = shape,
                wash = if (c.dark) tone.top else c.glass,
                blur = 14.dp,
                lensHeight = 14.dp,
                lensAmount = 20.dp,
                rimColor = if (c.dark) c.rim else c.line,
            )
            .background(subtleAccentGlow),
    ) {
        if (!solid) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            0.00f to Color.Transparent,
                            0.25f to Color.White.copy(alpha = if (c.dark) 0.16f else 0.45f),
                            0.50f to Color.White.copy(alpha = if (c.dark) 0.34f else 0.80f),
                            0.75f to Color.White.copy(alpha = if (c.dark) 0.16f else 0.45f),
                            1.00f to Color.Transparent,
                        ),
                    ),
            )
        }
        content()
    }
}

/**
 * Refractive Artefact Liquid Glass status capsule pill: single-line non-wrapping label,
 * tabular slashed-zero numerals, and motion strictly reserved for active telemetry (`pulse = true`).
 */
@Composable
fun ExpressiveStatusPill(
    label: String,
    dotColor: Color,
    containerColor: Color = dotColor.copy(alpha = 0.16f),
    pulse: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val feel = rememberFeel()
    val animatedDot by animateColorAsState(dotColor, animationSpec = Fluid.quick(), label = "pillDot")
    val animatedContainer by animateColorAsState(containerColor, animationSpec = Fluid.quick(), label = "pillBg")
    val pulseScale = if (pulse) {
        val transition = rememberInfiniteTransition(label = "pillPulse")
        val value by transition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(
                animation = tween(720),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dotPulseScale",
        )
        value
    } else {
        1f
    }

    Box(
        modifier = modifier
            .artefactGlass(
                shape = Capsule,
                wash = animatedContainer,
                blur = 8.dp,
                lensHeight = 8.dp,
                lensAmount = 12.dp,
                rimColor = animatedDot.copy(alpha = 0.42f),
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        feel(Feel.Tap)
                        onClick()
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .background(animatedDot, CircleShape),
            )
            Text(
                text = label,
                style = ClearType.Caption,
                fontWeight = FontWeight.SemiBold,
                color = animatedDot,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) trailing()
        }
    }
}

/**
 * Refractive Artefact Liquid Glass card with continuous Squircle geometry, real Kyant Backdrop
 * refraction, spring press-scale physics, and tactile haptic click feedback.
 */
@Composable
fun ExpressiveTonalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
    cornerRadius: Dp = 26.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val feel = rememberFeel()
    val c = clear
    val solid = solidGlass
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.98f else 1f,
        animationSpec = GlassMotion.shape(),
        label = "cardScale",
    )
    val corner by animateDpAsState(
        targetValue = if (onClick != null && pressed) (cornerRadius - 3.dp).coerceAtLeast(14.dp) else cornerRadius,
        animationSpec = spring(
            dampingRatio = MotionSettings.damping(0.82f),
            stiffness = MotionSettings.stiffness(400f),
        ),
        label = "cardCorner",
    )
    val shape = Squircle(corner)
    val isDefaultSurface = containerColor == MaterialTheme.colorScheme.surfaceContainer
    val tone = c.tone(Tone.Studio)
    val wash = if (isDefaultSurface) {
        if (c.dark) tone.top else c.glass
    } else {
        if (solid) containerColor else containerColor.copy(alpha = containerColor.alpha.coerceAtMost(0.76f))
    }
    val rim = if (isDefaultSurface) {
        if (c.dark) c.rim else c.line
    } else {
        borderColor
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (solid) 3.dp else if (c.dark) 10.dp else 6.dp,
                shape = shape,
                ambientColor = tone.accent.copy(alpha = if (c.dark) 0.16f else 0.08f),
                spotColor = tone.accent.copy(alpha = if (c.dark) 0.14f else 0.06f),
            )
            .artefactGlass(
                shape = shape,
                wash = wash,
                blur = 12.dp,
                lensHeight = 10.dp,
                lensAmount = 14.dp,
                rimColor = rim,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = {
                            feel(Feel.Tap)
                            onClick()
                        },
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        content()
    }
}

/**
 * Directional spatial AnimatedContent wrapper powered by Artefact [KintixMotion].
 */
@Composable
fun <S> KintixDirectionalContent(
    targetState: S,
    orderOf: (S) -> Int,
    modifier: Modifier = Modifier,
    label: String = "kintixSpatialContent",
    content: @Composable (S) -> Unit,
) {
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            val forward = orderOf(targetState) >= orderOf(initialState)
            KintixMotion.directionalPageTransition<S>(forward).invoke(this)
        },
        label = label,
    ) { screen ->
        content(screen)
    }
}
