/*
 * Adapted from AndroidLiquidGlass by kyant0.
 * Source: https://github.com/Kyant0/AndroidLiquidGlass
 * Licensed under the Apache License, Version 2.0.
 */

package com.kyant.backdrop

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi

sealed interface RuntimeShaderCache {

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun obtainRuntimeShader(
        key: String,
        string: String
    ): RuntimeShader
}

private val sharedRuntimeShaders = HashMap<String, RuntimeShader>()

internal class RuntimeShaderCacheImpl : RuntimeShaderCache {

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun obtainRuntimeShader(key: String, string: String): RuntimeShader {
        return sharedRuntimeShaders.getOrPut(key) { RuntimeShader(string) }
    }
}

object GlassShaderWarmup {
    private var step = 0

    @Suppress("NewApi")
    fun next(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val cache = RuntimeShaderCacheImpl()
        when (step++) {
            0 -> cache.obtainRuntimeShader("Refraction", RoundedRectRefractionShaderString)
            1 -> cache.obtainRuntimeShader("RefractionWithDispersion", RoundedRectRefractionWithDispersionShaderString)
            2 -> cache.obtainRuntimeShader("Default", DefaultHighlightShaderString)
            3 -> cache.obtainRuntimeShader("Ambient", AmbientHighlightShaderString)
            else -> return false
        }
        return step < 4
    }
}
