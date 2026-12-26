package com.jarves.mh.ui.glass

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.shapes.RoundedCornerStyle

val Capsule = com.kyant.shapes.Capsule(RoundedCornerStyle.Circular)
val ChromeCapsule = com.kyant.shapes.Capsule
fun RoundedRectangle(radius: Dp) = com.kyant.shapes.RoundedRectangle(radius, RoundedCornerStyle.Circular)
fun Squircle(radius: Dp) = com.kyant.shapes.RoundedRectangle(radius, RoundedCornerStyle.Continuous)

/**
 * 3-step concentric border-radius rule (anti-slop-web-polish-v2):
 * 1. Count outer border width + padding (d = borderWidth + padding).
 * 2. Respect the half-radius floor (never collapse below 0.5 * R at moderate paddings).
 * 3. Ease smoothly back from 0.5 * R to ownRadius once d > R, reaching ownRadius at d >= 2 * R.
 */
fun concentricRadius(
    outerRadius: Dp,
    padding: Dp,
    borderWidth: Dp = 1.dp,
    ownRadius: Dp = outerRadius,
): Dp {
    val r = outerRadius.value
    val d = (borderWidth + padding).value
    val own = ownRadius.value
    val half = r * 0.5f
    val floor = minOf(half, own)
    val result = when {
        d <= half -> maxOf(floor, r - d)
        d <= r -> floor
        d < r * 2f -> {
            val t = (d - r) / r
            floor + (own - floor) * t
        }
        else -> own
    }
    return result.coerceAtLeast(0f).dp
}
