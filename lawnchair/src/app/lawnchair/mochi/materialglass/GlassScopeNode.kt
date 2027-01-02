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

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor

internal data class GlassBounds(
    val center: Offset,
    val halfSize: Size,
    val cornerRadii: GlassCornerRadii,
    val tint: Color = Color.Transparent,
    val mergeRadius: Float = 0f,
)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal data class GlassScopeElement(
    val scope: GlassScopeImpl,
    val appearance: GlassAppearance,
) : ModifierNodeElement<GlassScopeNode>() {
    override fun create() = GlassScopeNode(scope, appearance)

    override fun update(node: GlassScopeNode) = node.update(scope, appearance)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class GlassScopeNode(
    private var scope: GlassScopeImpl,
    private var appearance: GlassAppearance,
) : Modifier.Node(),
    DrawModifierNode,
    LayoutAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    private var coordinates: LayoutCoordinates? = null
    private var backdrop: GlassBackdrop? = null
    private val renderers = mutableMapOf<Any, GlassBatchRenderer>()

    override fun onAttach() {
        scope.root = this
    }

    override fun onDetach() {
        if (scope.root === this) scope.root = null
        coordinates = null
        renderers.values.forEach { it.release() }
        renderers.clear()
        backdrop?.release()
        backdrop = null
    }

    fun update(scope: GlassScopeImpl, appearance: GlassAppearance) {
        if (scope !== this.scope) {
            if (this.scope.root === this) this.scope.root = null
            this.scope = scope
            scope.root = this
        }
        this.appearance = appearance
        invalidateDraw()
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
    }

    override fun ContentDrawScope.draw() {
        val activeBackdrop = backdrop
            ?: createGlassBackdrop(currentValueOf(LocalGraphicsContext)).also { backdrop = it }
        with(activeBackdrop) { drawScopeContent() }

        val root = coordinates?.takeIf { it.isAttached } ?: return
        val batches = batchElements(root)
        val scopeBounds = IntRect(0, 0, ceil(size.width).toInt(), ceil(size.height).toInt())

        for (batch in batches) {
            val renderer = renderers.getOrPut(batch.key) { GlassBatchRenderer(activeBackdrop.createSurface()) }
            val batchAppearance = batch.members.first().node.appearance ?: appearance
            with(renderer) { draw(batch, batchAppearance, scopeBounds) }
            for (member in batch.members) {
                val content = member.node.contentLayer ?: continue
                content.alpha = member.shrink.coerceIn(0f, 1f)
                translate(member.topLeft.x, member.topLeft.y) {
                    scale(member.shrink, pivot = Offset.Zero) { drawLayer(content) }
                }
            }
        }

        val live = batches.mapTo(HashSet()) { it.key }
        renderers.entries.removeAll { (key, renderer) ->
            (key !in live).also { stale -> if (stale) renderer.release() }
        }
    }

    private fun DrawScope.batchElements(root: LayoutCoordinates): List<GlassBatch> {
        val grouped = LinkedHashMap<Any, MutableList<GlassMember>>()
        for (node in scope.elements) {
            val member = node.memberIn(root, this) ?: continue
            grouped.getOrPut(node.group ?: node) { mutableListOf() } += member
        }
        return buildList {
            for ((key, members) in grouped) {
                val mergeRadius = (key as? GlassGroup)?.mergeRadius ?: 0.dp
                add(GlassBatch(key, mergeRadius, members.take(MAX_GLASS_SHAPES)))
                members.drop(MAX_GLASS_SHAPES).forEach { add(GlassBatch(it.node, 0.dp, listOf(it))) }
            }
        }
    }
}

private class GlassMember(
    val node: GlassElementNode,
    val topLeft: Offset,
    val shrink: Float,
    val bounds: GlassBounds,
)

private class GlassBatch(
    val key: Any,
    val mergeRadius: Dp,
    val members: List<GlassMember>,
)

private fun GlassElementNode.memberIn(root: LayoutCoordinates, density: Density): GlassMember? {
    val coords = coordinates?.takeIf { it.isAttached } ?: return null
    val topLeft = root.localPositionOf(coords, Offset.Zero)
    val width = coords.size.width.toFloat()
    val height = coords.size.height.toFloat()
    val center = topLeft + Offset(width / 2f, height / 2f)
    val shrink = glassShrink(root, center)
    if (shrink.scale <= 0f) return null
    val glassScale = scale * shrink.scale
    val radii = corners.resolve(currentValueOf(LocalLayoutDirection)) { with(density) { it.toPx() } }
    return GlassMember(
        node = this,
        topLeft = shrink.apply(topLeft),
        shrink = shrink.scale,
        bounds = GlassBounds(
            center = shrink.apply(center),
            halfSize = Size(width / 2f * glassScale, height / 2f * glassScale),
            cornerRadii = radii * glassScale,
            tint = tint,
            mergeRadius = with(density) { mergeRadius.toPx() },
        ),
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class GlassBatchRenderer(private val surface: GlassBackdrop.Surface) {
    private val shader: RuntimeShader? = try {
        RuntimeShader(GlassShaderSource)
    } catch (_: Throwable) {
        null
    }

    fun DrawScope.draw(batch: GlassBatch, appearance: GlassAppearance, scopeBounds: IntRect) {
        val activeShader = shader ?: return
        val groupMergePx = batch.mergeRadius.toPx()
        val shapes = batch.members.map { it.bounds.copy(mergeRadius = maxOf(it.bounds.mergeRadius, groupMergePx)) }
        val blurRadiusPx = appearance.blurRadius.toPx()
        val reach = glassSampleReach(appearance, shapes.maxOf { it.mergeRadius }, blurRadiusPx)
        val bounds = shapes
            .map { Rect(it.center - Offset(it.halfSize.width, it.halfSize.height), it.halfSize * 2f) }
            .reduce(Rect::union)
            .inflate(reach)
            .roundOut()
            .intersect(scopeBounds)
        if (bounds.isEmpty) return

        activeShader.setGlassAppearanceUniforms(this, appearance)
        activeShader.setGlassGeometryUniforms(shapes, Offset(bounds.left.toFloat(), bounds.top.toFloat()))
        with(surface) { draw(bounds, glassRenderEffect(activeShader, blurRadiusPx)) }
    }

    fun release() = surface.release()
}

private fun Rect.union(other: Rect) = Rect(
    left = minOf(left, other.left),
    top = minOf(top, other.top),
    right = maxOf(right, other.right),
    bottom = maxOf(bottom, other.bottom),
)

private fun Rect.roundOut() = IntRect(
    left = floor(left).toInt(),
    top = floor(top).toInt(),
    right = ceil(right).toInt(),
    bottom = ceil(bottom).toInt(),
)
