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

import android.graphics.RenderEffect
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntRect

internal interface GlassBackdrop {
    fun ContentDrawScope.drawScopeContent()

    fun createSurface(): Surface

    fun release()

    interface Surface {
        fun DrawScope.draw(bounds: IntRect, effect: RenderEffect)

        fun release()
    }
}

@RequiresApi(Build.VERSION_CODES.S)
internal fun createGlassBackdrop(graphicsContext: GraphicsContext): GlassBackdrop = CapturedGlassBackdrop(graphicsContext)

@RequiresApi(Build.VERSION_CODES.S)
private class CapturedGlassBackdrop(
    private val graphicsContext: GraphicsContext,
) : GlassBackdrop {
    private val contentLayer = graphicsContext.createGraphicsLayer()

    override fun ContentDrawScope.drawScopeContent() {
        contentLayer.record { this@drawScopeContent.drawContent() }
        drawLayer(contentLayer)
    }

    override fun createSurface(): GlassBackdrop.Surface = object : GlassBackdrop.Surface {
        private val layer = graphicsContext.createGraphicsLayer()

        override fun DrawScope.draw(bounds: IntRect, effect: RenderEffect) {
            val left = bounds.left.toFloat()
            val top = bounds.top.toFloat()
            layer.record(size = bounds.size) {
                translate(-left, -top) { drawLayer(contentLayer) }
            }
            layer.renderEffect = effect.asComposeRenderEffect()
            translate(left, top) { drawLayer(layer) }
        }

        override fun release() = graphicsContext.releaseGraphicsLayer(layer)
    }

    override fun release() = graphicsContext.releaseGraphicsLayer(contentLayer)
}
