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
import androidx.compose.ui.graphics.Brush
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
val LocalLiquidGlassIntensity = compositionLocalOf { 0.65f }
val LocalMaterialGlassEnabled = compositionLocalOf { false }
val LocalMaterialGlassIntensity = compositionLocalOf { 0.70f }

@Composable
fun LiquidNeuralTheme(
    enabled: Boolean,
    glassIntensity: Float,
    materialGlassEnabled: Boolean = false,
    materialGlassIntensity: Float = 0.70f,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalLiquidNeuralEnabled provides enabled,
        LocalLiquidGlassIntensity provides glassIntensity.coerceIn(0f, 1f),
        LocalMaterialGlassEnabled provides materialGlassEnabled,
        LocalMaterialGlassIntensity provides materialGlassIntensity.coerceIn(0f, 1f),
        content = content,
    )
}

/**
 * Adds Compose backdrop blur with MaterialGlass-tuned directional rim lighting and a crisp
 * translucent fallback when unsupported or under battery saver. Legacy Launcher3 views use
 * [app.lawnchair.mochi.blur.MochiGlassRenderer].
 */
@Suppress("ktlint:compose:modifier-composed-check")
fun Modifier.liquidGlassSurface(
    shape: Shape? = null,
): Modifier = composed {
    val liquidNeural = LocalLiquidNeuralEnabled.current
    val materialGlass = LocalMaterialGlassEnabled.current
    if (!liquidNeural && !materialGlass) {
        this
    } else {
        val intensity = if (materialGlass) {
            LocalMaterialGlassIntensity.current
        } else {
            LocalLiquidGlassIntensity.current
        }
        val tintAlpha = if (materialGlass) {
            0.48f + intensity * 0.28f
        } else {
            0.12f + intensity * 0.70f
        }
        val surfaceShape = shape ?: MaterialTheme.shapes.large
        val baseColor = if (materialGlass) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surface
        }
        val tint = baseColor.copy(alpha = tintAlpha.coerceIn(0.12f, 0.88f))
        val blurAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            LocalView.current.isHardwareAccelerated &&
            !GlassPowerSave.isOn(LocalContext.current)
        val surface = if (blurAvailable) {
            clip(surfaceShape)
                .blurSurface {
                    radius = (if (materialGlass) 4f + intensity * 16f else 6f + intensity * 24f).dp
                    tint(tint)
                    cornerRadius(28.dp)
                    glass(
                        refraction = (if (materialGlass) 2f + intensity * 4f else 3f).dp,
                        edgeWidth = (if (materialGlass) 8f + intensity * 8f else 6f).dp,
                        dispersion = if (materialGlass) 0.02f + intensity * 0.04f else 0.03f,
                        highlight = if (materialGlass) 0.14f + intensity * 0.12f else 0.10f,
                        gloss = if (materialGlass) 0.06f + intensity * 0.08f else 0.05f,
                    )
                }
        } else {
            clip(surfaceShape).background(tint, surfaceShape)
        }
        val borderBrush = if (materialGlass) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.28f + intensity * 0.24f),
                    Color.White.copy(alpha = 0.06f),
                    Color.White.copy(alpha = 0.18f + intensity * 0.16f),
                ),
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color.Black.copy(alpha = 0.10f + intensity * 0.08f),
                    Color.Black.copy(alpha = 0.10f + intensity * 0.08f),
                ),
            )
        }
        surface.border(
            width = if (materialGlass) 0.9.dp else 0.75.dp,
            brush = borderBrush,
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
