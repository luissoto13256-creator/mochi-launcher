/*
 * Copyright 2026 Mochi Launcher Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package app.lawnchair.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import app.lawnchair.blur.GlassPowerSave
import dev.blurengine.mrsluffy.compose.blurSurface

val LocalLiquidNeuralEnabled = compositionLocalOf { false }
val LocalLiquidGlassIntensity = compositionLocalOf { 0.5f }

@Composable
fun LiquidNeuralTheme(
    enabled: Boolean,
    glassIntensity: Float,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalLiquidNeuralEnabled provides enabled,
        LocalLiquidGlassIntensity provides glassIntensity.coerceIn(0f, 1f),
        content = content,
    )
}

/**
 * Adds Compose backdrop blur with a translucent fallback and quiet dark edge; the view renderer
 * handles legacy Launcher3 surfaces.
 */
@Suppress("ktlint:compose:modifier-composed-check")
fun Modifier.liquidGlassSurface(
    shape: Shape? = null,
): Modifier = composed {
    if (!LocalLiquidNeuralEnabled.current) {
        this
    } else {
        val intensity = LocalLiquidGlassIntensity.current
        val tintAlpha = 0.12f + intensity * 0.70f
        val surfaceShape = shape ?: MaterialTheme.shapes.large
        val tint = MaterialTheme.colorScheme.surface.copy(alpha = tintAlpha)
        val blurAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            LocalView.current.isHardwareAccelerated &&
            !GlassPowerSave.isOn(LocalContext.current)
        val surface = if (blurAvailable) {
            clip(surfaceShape)
                .blurSurface {
                    radius = (6f + intensity * 24f).dp
                    tint(tint)
                    cornerRadius(28.dp)
                    glass(
                        refraction = 3.dp,
                        edgeWidth = 6.dp,
                        dispersion = 0.03f,
                        highlight = 0.10f,
                        gloss = 0.05f,
                    )
                }
        } else {
            clip(surfaceShape).background(tint, surfaceShape)
        }
        surface
            .border(
                width = 0.75.dp,
                color = Color.Black.copy(alpha = 0.12f + intensity * 0.08f),
                shape = surfaceShape,
            )
    }
}

/** Applies a wallpaper-derived Ombre brush to a text-only composable when the mode is active. */
@Suppress("ktlint:compose:modifier-composed-check")
fun Modifier.ombreText(): Modifier = composed {
    if (!LocalLiquidNeuralEnabled.current) {
        this
    } else {
        val brush = rememberOmbreBrush(alpha = 0.92f)
        graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = brush, blendMode = BlendMode.SrcIn)
                }
            }
    }
}
