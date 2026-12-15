package com.btremote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.btremote.app.ui.theme.synth

/**
 * Glassmorphism card — adaptive translucent frosted-glass surface with top specular sheen
 * and crisp hairline rim for both Dark ("SoulExtender Synth") and Light ("Porcelain Studio") themes.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderWidth: Dp = 1.dp,
    glowColor: Color = Color.Transparent,
    glowAlpha: Float = 0f,
    innerPadding: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = MaterialTheme.synth
    val borderColor = if (glowAlpha > 0f)
        glowColor.copy(alpha = glowAlpha)
    else
        palette.glassBorder

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.glassTopSheen,
                        palette.glassFill,
                        palette.glassBottomSheen
                    )
                )
            )
            .border(borderWidth, borderColor, shape)
            .padding(innerPadding),
        content = content
    )
}

/**
 * Neon-glow divider line.
 */
@Composable
fun NeonDivider(
    color: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 0.4f
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        color.copy(alpha = alpha),
                        Color.Transparent
                    )
                )
            )
            .padding(vertical = 0.5.dp)
    )
}
