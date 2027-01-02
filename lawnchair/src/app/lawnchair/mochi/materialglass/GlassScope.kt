/*
 * MIT License
 *
 * Copyright (c) 2026 Rikin Marfatia (Rahkeen/MaterialGlass)
 * Modifications Copyright (c) 2026 Mochi Launcher Contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package app.lawnchair.mochi.materialglass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** True when the full AGSL MaterialGlass shader pipeline is supported on this Android version. */
val isMaterialGlassShaderSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * Receiver scope of [GlassScope]. When MaterialGlass is enabled and supported (API 33+),
 * glass declared with [glass] is lifted into an overlay that refracts the backdrop behind it.
 * When disabled or on older API levels, [glass] cleanly falls back to a crisp translucent surface.
 */
@Stable
sealed interface GlassScope {
    fun Modifier.glass(
        corners: GlassCorners,
        tint: Color = Color.Transparent,
        group: GlassGroup? = null,
        scale: Float = 1f,
        appearance: GlassAppearance? = null,
        mergeRadius: Dp = 0.dp,
    ): Modifier

    fun Modifier.glass(
        cornerRadius: Dp,
        tint: Color = Color.Transparent,
        group: GlassGroup? = null,
        scale: Float = 1f,
        appearance: GlassAppearance? = null,
        mergeRadius: Dp = 0.dp,
    ): Modifier = glass(GlassCorners(cornerRadius), tint, group, scale, appearance, mergeRadius)
}

@Stable
class GlassGroup(mergeRadius: Dp = 24.dp) {
    var mergeRadius: Dp by mutableStateOf(mergeRadius)
}

/**
 * Hosts MaterialGlass: draws [content] as the backdrop, then renders every [GlassScope.glass]
 * element above it through the AGSL smooth-union refraction shader when [enabled] is true
 * and the device runs Android 13+ (API 33+). Otherwise falls back cleanly with zero shader cost.
 */
@Composable
fun GlassScope(
    modifier: Modifier = Modifier,
    appearance: GlassAppearance = GlassAppearance(),
    enabled: Boolean = true,
    content: @Composable GlassScope.() -> Unit,
) {
    val useShader = enabled && isMaterialGlassShaderSupported
    if (useShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val scope = remember { GlassScopeImpl() }
        Box(modifier = modifier.then(GlassScopeElement(scope, appearance))) {
            scope.content()
        }
    } else {
        val fallbackScope = remember(enabled) { FallbackGlassScopeImpl(tintedFallback = enabled) }
        Box(modifier = modifier) {
            fallbackScope.content()
        }
    }
}

internal class GlassScopeImpl : GlassScope {
    internal val elements = mutableListOf<GlassElementNode>()
    internal var root: GlassScopeNode? = null

    internal fun register(element: GlassElementNode) {
        if (element !in elements) elements += element
        invalidate()
    }

    internal fun unregister(element: GlassElementNode) {
        if (elements.remove(element)) invalidate()
    }

    internal fun invalidate() {
        root?.takeIf { it.isAttached }?.invalidateDraw()
    }

    override fun Modifier.glass(
        corners: GlassCorners,
        tint: Color,
        group: GlassGroup?,
        scale: Float,
        appearance: GlassAppearance?,
        mergeRadius: Dp,
    ): Modifier = this then GlassElement(this@GlassScopeImpl, corners, tint, group, scale, appearance, mergeRadius)
}

private class FallbackGlassScopeImpl(
    private val tintedFallback: Boolean,
) : GlassScope {
    override fun Modifier.glass(
        corners: GlassCorners,
        tint: Color,
        group: GlassGroup?,
        scale: Float,
        appearance: GlassAppearance?,
        mergeRadius: Dp,
    ): Modifier {
        val shape = RoundedCornerShape(
            topStart = corners.topStart,
            topEnd = corners.topEnd,
            bottomEnd = corners.bottomEnd,
            bottomStart = corners.bottomStart,
        )
        val fill = if (tintedFallback) {
            tint.copy(alpha = tint.alpha.coerceAtLeast(0.72f))
        } else {
            tint.copy(alpha = 0.92f)
        }
        val rimBrush = if (tintedFallback) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.35f),
                ),
            )
        } else {
            Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        }
        return this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(color = fill, shape = shape)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
    }
}
