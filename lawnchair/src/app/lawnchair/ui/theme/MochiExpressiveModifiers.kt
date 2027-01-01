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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Neural Expressive Ombre gradient brush derived from the active [MaterialTheme.colorScheme]
 * (works seamlessly with both Monet Dynamic and Kawaii Pastel presets).
 */
@Composable
fun rememberOmbreBrush(alpha: Float = 0.55f): Brush {
    val primary = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
    val secondary = MaterialTheme.colorScheme.secondary.copy(alpha = alpha)
    val tertiary = MaterialTheme.colorScheme.tertiary.copy(alpha = alpha)
    return remember(primary, secondary, tertiary) {
        Brush.horizontalGradient(listOf(primary, secondary, tertiary))
    }
}

/**
 * Adds a delicate Material 3 Expressive Ombre border without changing layout bounds.
 */
fun Modifier.mochiOmbreBorder(
    shape: Shape,
    width: Dp = 1.dp,
    alpha: Float = 0.45f,
): Modifier = composed {
    this.border(
        border = BorderStroke(width, rememberOmbreBrush(alpha = alpha)),
        shape = shape,
    )
}

/**
 * Expressive bouncy press-scale interaction using [MaterialTheme.motionScheme].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.mochiBouncyClick(
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "mochiBouncyScale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        )
}

@Composable
fun MochiExpressivePillBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Surface(
        modifier = modifier.mochiOmbreBorder(CircleShape, width = 1.dp, alpha = 0.4f),
        shape = CircleShape,
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
