/*
 * Adapted from AndroidLiquidGlass by kyant0.
 * Source: https://github.com/Kyant0/AndroidLiquidGlass
 * Licensed under the Apache License, Version 2.0.
 */

package com.kyant.backdrop

import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density

interface Backdrop {

    val isCoordinatesDependent: Boolean

    fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)? = null
    )

    fun positionKey(coordinates: LayoutCoordinates): Long = UnknownPosition
}

const val UnknownPosition: Long = Long.MIN_VALUE

fun mixPositionKeys(a: Long, b: Long): Long =
    if (a == UnknownPosition || b == UnknownPosition) UnknownPosition else a * 31 + b
