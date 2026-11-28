package com.jarves.mh.ui

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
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
import com.jarves.mh.ui.theme.KintixMotion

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
 * Kintix Studio Google-style glowing gradient circular brand badge matching the adaptive icon.
 */
@Composable
fun KintixBrandBadge(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    ) {
        Image(
            painter = painterResource(R.drawable.kintix_logo_foreground_1795892423802),
            contentDescription = "Kintix Studio",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().padding(3.dp).clip(CircleShape),
        )
    }
}

/**
 * True optical Liquid Glass surface:
 * - Sibling backdrop blur layer using hardware RenderEffect on Android 12-17 (API 31+) so
 *   foreground icons and labels remain razor-sharp.
 * - Multi-stop Fresnel specular border + top catchlight rim + subtle inner radial refraction sheen.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(32.dp),
    shadowElevation: Dp = 18.dp,
    tintAlpha: Float? = null,
    highlightBorder: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.35f
    val glassAlpha = tintAlpha ?: if (isDark) 0.72f else 0.78f

    val borderBrush = remember(scheme, isDark, highlightBorder) {
        Brush.verticalGradient(
            colors = listOf(
                if (highlightBorder) scheme.primary.copy(alpha = 0.72f)
                else Color.White.copy(alpha = if (isDark) 0.32f else 0.85f),
                scheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.36f),
                if (highlightBorder) scheme.tertiary.copy(alpha = 0.45f)
                else scheme.primary.copy(alpha = if (isDark) 0.22f else 0.20f),
            ),
        )
    }
    val glassBodyBrush = remember(scheme, isDark, glassAlpha) {
        Brush.verticalGradient(
            colors = listOf(
                scheme.surfaceContainerHighest.copy(alpha = (glassAlpha + 0.08f).coerceAtMost(0.94f)),
                scheme.surfaceContainerHigh.copy(alpha = glassAlpha),
                scheme.surfaceContainer.copy(alpha = (glassAlpha + 0.05f).coerceAtMost(0.92f)),
            ),
        )
    }
    val innerSheen = remember(scheme, isDark) {
        Brush.horizontalGradient(
            colors = listOf(
                scheme.primary.copy(alpha = if (isDark) 0.09f else 0.06f),
                Color.White.copy(alpha = if (isDark) 0.05f else 0.22f),
                scheme.secondary.copy(alpha = if (isDark) 0.08f else 0.05f),
            ),
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = scheme.primary.copy(alpha = if (isDark) 0.25f else 0.14f),
                spotColor = scheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
            )
            .clip(shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
    ) {
        // Dedicated refractive backdrop sibling blurred at GPU level (API 31+); content above remains crisp.
        val blurModifier = remember {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.graphicsLayer {
                    renderEffect = AndroidRenderEffect.createBlurEffect(
                        24f,
                        24f,
                        Shader.TileMode.CLAMP,
                    ).asComposeRenderEffect()
                }
            } else {
                Modifier
            }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(blurModifier)
                .background(glassBodyBrush)
                .background(innerSheen),
        )
        // Top optical catchlight hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (isDark) 0.28f else 0.72f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        content()
    }
}

/**
 * Adaptive Material 3 Expressive + Optical Liquid Glass navigation shell:
 * - Compact (< 600.dp): Floating Liquid Glass dock with spring-gliding refractive droplet pill lens.
 * - Medium/Expanded (>= 600.dp): Left NavigationRail with pill selection indicators.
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
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isExpanded = maxWidth >= 600.dp
        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    header = railHeader?.let { header -> { Box(Modifier.padding(vertical = 12.dp)) { header() } } },
                ) {
                    Spacer(Modifier.height(8.dp))
                    destinations.forEach { dest ->
                        val isSelected = dest.key == selected
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { onSelect(dest.key) },
                            icon = {
                                BadgedBox(badge = { if (dest.showBadge) Badge() }) {
                                    Icon(dest.icon, contentDescription = dest.label)
                                }
                            },
                            label = {
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    CompositionLocalProvider(LocalExpressiveBottomInset provides 16.dp) {
                        content(PaddingValues(0.dp))
                    }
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
                }
            }
        } else {
            val bottomSpace = if (hideBottomBar) 0.dp else 90.dp
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalExpressiveBottomInset provides bottomSpace) {
                    content(PaddingValues(0.dp))
                }
                if (floatingActionButton != null && !hideBottomBar) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 18.dp, bottom = 92.dp),
                    ) {
                        floatingActionButton()
                    }
                }
                if (!hideBottomBar) {
                    FloatingLiquidGlassNavBar(
                        destinations = destinations,
                        selected = selected,
                        onSelect = onSelect,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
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
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.35f

    LiquidGlassSurface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(34.dp),
        shadowElevation = 20.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            val slotWidth = maxWidth / count
            val lensOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = 0.80f,
                    stiffness = 380f,
                ),
                label = "liquidLensOffset",
            )
            // Sliding refractive droplet lens pill behind the active destination
            val lensBrush = remember(scheme, isDark) {
                Brush.verticalGradient(
                    colors = listOf(
                        if (isDark) scheme.primaryContainer.copy(alpha = 0.78f)
                        else Color.White.copy(alpha = 0.92f),
                        if (isDark) scheme.surfaceContainerHighest.copy(alpha = 0.72f)
                        else scheme.primaryContainer.copy(alpha = 0.52f),
                    ),
                )
            }
            val lensRim = remember(scheme, isDark) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.36f else 0.95f),
                        scheme.primary.copy(alpha = if (isDark) 0.32f else 0.25f),
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .offset(x = lensOffset)
                    .width(slotWidth)
                    .height(54.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(lensBrush)
                    .border(1.dp, lensRim, RoundedCornerShape(28.dp)),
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.92f
            selected -> 1.03f
            else -> 1f
        },
        animationSpec = KintixMotion.DropletFloat,
        label = "navScale",
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "navTint",
    )

    Box(
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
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
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tactile expressive hero surface with subtle diagonal tonal sheen and 28.dp corners.
 */
@Composable
fun ExpressiveHeroCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit,
) {
    val animatedAccent by animateColorAsState(
        targetValue = accent,
        animationSpec = tween(260),
        label = "heroAccent",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, animatedAccent.copy(alpha = 0.28f)),
        tonalElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = listOf(
                        animatedAccent.copy(alpha = 0.14f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                ),
            ),
        ) {
            content()
        }
    }
}

/**
 * Expressive live status capsule pill with animated indicator dot and optional pulse.
 */
@Composable
fun ExpressiveStatusPill(
    label: String,
    dotColor: Color,
    containerColor: Color = dotColor.copy(alpha = 0.14f),
    pulse: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val animatedDot by animateColorAsState(dotColor, animationSpec = tween(220), label = "pillDot")
    val animatedContainer by animateColorAsState(containerColor, animationSpec = tween(220), label = "pillBg")
    val pulseScale = if (pulse) {
        val transition = rememberInfiniteTransition(label = "pillPulse")
        val value by transition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.28f,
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

    val pillModifier = if (onClick != null) {
        modifier.clip(CircleShape).clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = pillModifier,
        shape = CircleShape,
        color = animatedContainer,
        border = BorderStroke(1.dp, animatedDot.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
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
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = animatedDot,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) trailing()
        }
    }
}

/**
 * Tactile M3 Expressive card with smooth ColorOS-like press-scale physics.
 */
@Composable
fun ExpressiveTonalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
    cornerRadius: Dp = 28.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.982f else 1f,
        animationSpec = KintixMotion.TactileFloat,
        label = "cardScale",
    )
    val corner by animateDpAsState(
        targetValue = if (onClick != null && pressed) (cornerRadius - 4.dp).coerceAtLeast(16.dp) else cornerRadius,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 400f),
        label = "cardCorner",
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(corner))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(corner),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        content()
    }
}

/**
 * Directional spatial AnimatedContent wrapper for ColorOS-smooth tab and workspace switching.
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
