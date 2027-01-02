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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.traverseAncestors

fun Modifier.glassShrink(aboutEachCenter: Boolean = false, scale: () -> Float): Modifier = this then GlassShrinkElement(aboutEachCenter, scale)

private data class GlassShrinkElement(
    val aboutEachCenter: Boolean,
    val scale: () -> Float,
) : ModifierNodeElement<GlassShrinkNode>() {
    override fun create() = GlassShrinkNode(aboutEachCenter, scale)

    override fun update(node: GlassShrinkNode) {
        node.aboutEachCenter = aboutEachCenter
        node.scale = scale
    }
}

private object GlassShrinkKey

internal class GlassShrinkNode(
    var aboutEachCenter: Boolean,
    var scale: () -> Float,
) : Modifier.Node(),
    TraversableNode,
    LayoutAwareModifierNode {
    override val traverseKey: Any = GlassShrinkKey

    var coordinates: LayoutCoordinates? = null
        private set

    override fun onPlaced(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
    }
}

internal class GlassShrink(val scale: Float, val offset: Offset) {
    fun apply(point: Offset) = point * scale + offset

    companion object {
        val None = GlassShrink(1f, Offset.Zero)
    }
}

internal fun DelegatableNode.glassShrink(root: LayoutCoordinates, center: Offset): GlassShrink {
    var scale = 1f
    var offset = Offset.Zero
    traverseAncestors(GlassShrinkKey) { node ->
        node as GlassShrinkNode
        val s = node.scale()
        val pivot = if (node.aboutEachCenter) {
            center * scale + offset
        } else {
            val coords = node.coordinates?.takeIf { it.isAttached }
            if (coords == null) {
                center
            } else {
                val size = coords.size
                root.localPositionOf(coords, Offset(size.width / 2f, size.height / 2f))
            }
        }
        scale *= s
        offset = offset * s + pivot * (1f - s)
        true
    }
    return if (scale == 1f && offset == Offset.Zero) GlassShrink.None else GlassShrink(scale, offset)
}
