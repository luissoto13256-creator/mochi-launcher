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

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/**
 * Per-corner radii of a glass rounded rect, relative to layout direction like
 * [androidx.compose.foundation.shape.RoundedCornerShape]: start/end flip in
 * RTL. A radius past half the shape's shortest side clamps, so a large value
 * gives a stadium edge.
 */
@Immutable
data class GlassCorners(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomEnd: Dp,
    val bottomStart: Dp,
) {
    constructor(all: Dp) : this(all, all, all, all)
}

/**
 * [GlassCorners] resolved to physical corners in px, in the order the shader
 * takes them: top-left, top-right, bottom-right, bottom-left.
 */
internal data class GlassCornerRadii(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float,
) {
    operator fun times(scale: Float) = GlassCornerRadii(
        topLeft = topLeft * scale,
        topRight = topRight * scale,
        bottomRight = bottomRight * scale,
        bottomLeft = bottomLeft * scale,
    )
}

internal fun GlassCorners.resolve(
    layoutDirection: LayoutDirection,
    toPx: (Dp) -> Float,
): GlassCornerRadii {
    val ltr = layoutDirection == LayoutDirection.Ltr
    return GlassCornerRadii(
        topLeft = toPx(if (ltr) topStart else topEnd),
        topRight = toPx(if (ltr) topEnd else topStart),
        bottomRight = toPx(if (ltr) bottomEnd else bottomStart),
        bottomLeft = toPx(if (ltr) bottomStart else bottomEnd),
    )
}
