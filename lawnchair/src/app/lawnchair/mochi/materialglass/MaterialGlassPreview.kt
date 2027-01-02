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

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.android.launcher3.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan

/**
 * Interactive preview surface demonstrating Rahkeen/MaterialGlass real-time AGSL refraction,
 * smooth-union metaball merging, chromatic aberration, and directional rim lighting over a
 * theme-tinted dot grid.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialGlassPreviewCard(
    enabled: Boolean,
    intensity: Float,
    modifier: Modifier = Modifier,
) {
    val appearance = remember(intensity) {
        GlassAppearance.fromIntensity(intensity, blurRadiusDp = 1.5f + intensity * 2.5f).sizedFor(56.dp)
    }
    val group = remember { GlassGroup(mergeRadius = 18.dp) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val containerTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (enabled) 0.52f else 0.92f)
    val accentTint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.72f else 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(24.dp)),
    ) {
        GlassScope(
            modifier = Modifier.fillMaxSize(),
            appearance = appearance,
            enabled = enabled,
        ) {
            // Dot grid + vibrant theme gradient backdrop so refraction is clearly visible
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            Brush.linearGradient(
                                listOf(
                                    surfaceColor,
                                    primaryColor.copy(alpha = 0.28f),
                                    tertiaryColor.copy(alpha = 0.30f),
                                    secondaryColor.copy(alpha = 0.24f),
                                ),
                            ),
                        )
                        val step = 18.dp.toPx()
                        val dotRadius = 2.dp.toPx()
                        val startX = (size.width / 2f) % step
                        val startY = (size.height / 2f) % step
                        var y = startY
                        while (y < size.height) {
                            var x = startX
                            while (x < size.width) {
                                drawCircle(
                                    color = primaryColor.copy(alpha = 0.55f),
                                    radius = dotRadius,
                                    center = Offset(x, y),
                                )
                                x += step
                            }
                            y += step
                        }
                    },
            ) {
                Image(
                    painter = painterResource(R.drawable.mochi_mascot_kawaii),
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 18.dp, top = 8.dp)
                        .size(84.dp),
                )
                Text(
                    text = if (enabled) "MaterialGlass" else "Standard M3",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp, top = 16.dp),
                )
            }

            // Floating interactive glass pill group
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val items = listOf(
                    Icons.Rounded.Home,
                    Icons.Rounded.AutoAwesome,
                    Icons.Rounded.Favorite,
                )
                items.forEachIndexed { index, icon ->
                    GlassPreviewButton(
                        icon = icon,
                        selected = selectedTab == index,
                        tint = if (selectedTab == index) accentTint else containerTint,
                        contentColor = if (selectedTab == index) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        group = group,
                        appearance = appearance,
                        onClick = { selectedTab = index },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GlassScope.GlassPreviewButton(
    icon: ImageVector,
    selected: Boolean,
    tint: Color,
    contentColor: Color,
    group: GlassGroup,
    appearance: GlassAppearance,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val press = remember { Animatable(0f) }
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(interactionSource, spatialSpec) {
        interactionSource.interactions
            .scan(emptySet<PressInteraction.Press>()) { presses, interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses + interaction
                    is PressInteraction.Release -> presses - interaction.press
                    is PressInteraction.Cancel -> presses - interaction.press
                    else -> presses
                }
            }
            .map { it.isNotEmpty() }
            .distinctUntilChanged()
            .collectLatest { isPressed ->
                press.animateTo(if (isPressed) 1f else 0f, spatialSpec)
            }
    }

    val p = press.value.coerceAtLeast(0f)
    val width = if (selected) 72.dp else 56.dp
    val corner = (28f - 12f * p).dp
    val scale = 1f + 0.12f * p
    val mergeReach = (4f * p * (1f - p) * 20f).dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = width, height = 56.dp)
            .glass(
                cornerRadius = corner,
                tint = tint,
                group = group,
                scale = scale,
                appearance = appearance,
                mergeRadius = mergeReach,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
    }
}
