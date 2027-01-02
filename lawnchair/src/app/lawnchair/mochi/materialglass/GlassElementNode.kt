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

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Dp

internal data class GlassElement(
    val scope: GlassScopeImpl,
    val corners: GlassCorners,
    val tint: Color,
    val group: GlassGroup?,
    val scale: Float,
    val appearance: GlassAppearance?,
    val mergeRadius: Dp,
) : ModifierNodeElement<GlassElementNode>() {
    override fun create() = GlassElementNode(scope, corners, tint, group, scale, appearance, mergeRadius)

    override fun update(node: GlassElementNode) = node.update(scope, corners, tint, group, scale, appearance, mergeRadius)
}

internal class GlassElementNode(
    scope: GlassScopeImpl,
    corners: GlassCorners,
    tint: Color,
    group: GlassGroup?,
    scale: Float,
    appearance: GlassAppearance?,
    mergeRadius: Dp,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    var scope: GlassScopeImpl = scope
        private set
    var corners: GlassCorners = corners
        private set
    var tint: Color = tint
        private set
    var group: GlassGroup? = group
        private set
    var scale: Float = scale
        private set
    var appearance: GlassAppearance? = appearance
        private set
    var mergeRadius: Dp = mergeRadius
        private set

    var coordinates: LayoutCoordinates? = null
        private set
    var contentLayer: GraphicsLayer? = null
        private set

    override fun onAttach() {
        scope.register(this)
    }

    override fun onDetach() {
        scope.unregister(this)
        coordinates = null
        contentLayer?.let { currentValueOf(LocalGraphicsContext).releaseGraphicsLayer(it) }
        contentLayer = null
    }

    fun update(
        scope: GlassScopeImpl,
        corners: GlassCorners,
        tint: Color,
        group: GlassGroup?,
        scale: Float,
        appearance: GlassAppearance?,
        mergeRadius: Dp,
    ) {
        if (scope !== this.scope) {
            this.scope.unregister(this)
            this.scope = scope
            scope.register(this)
        }
        this.corners = corners
        this.tint = tint
        this.group = group
        this.scale = scale
        this.appearance = appearance
        this.mergeRadius = mergeRadius
        scope.invalidate()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        scope.invalidate()
    }

    override fun ContentDrawScope.draw() {
        val layer = contentLayer
            ?: currentValueOf(LocalGraphicsContext).createGraphicsLayer().also { contentLayer = it }
        layer.record { this@draw.drawContent() }
    }
}
