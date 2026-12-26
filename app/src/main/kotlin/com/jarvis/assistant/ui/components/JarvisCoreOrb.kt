package com.jarvis.assistant.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.core.domain.model.BrainMode
import com.jarvis.assistant.ui.theme.JarvisColors

@Composable
fun JarvisCoreOrb(
    isThinking: Boolean,
    isOnline: Boolean,
    brainMode: BrainMode,
    assistantName: String,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp,
    onClick: () -> Unit = {}
) {
    val transition = rememberInfiniteTransition(label = "jarvis_core")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 2400 else 9000, easing = LinearEasing)
        ),
        label = "outer_angle"
    )
    val innerAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 1800 else 6500, easing = LinearEasing)
        ),
        label = "inner_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 650 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val coreColor = when {
        isThinking -> JarvisColors.CyanGlow
        brainMode == BrainMode.OFFLINE_ONLY || !isOnline -> JarvisColors.SkyAccent
        else -> JarvisColors.CyanGlow
    }
    val secondaryRing = when {
        brainMode == BrainMode.OFFLINE_ONLY -> JarvisColors.AmberWarn
        isOnline -> JarvisColors.ElectricBlue
        else -> JarvisColors.BorderBright
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "$assistantName Core status indicator" }
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.28f * pulse),
                        secondaryRing.copy(alpha = 0.08f * pulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = minDim * 0.52f
                ),
                radius = minDim * 0.52f,
                center = center
            )

            // Outer segmented HUD ring
            val outerPad = minDim * 0.08f
            val outerSize = Size(minDim - outerPad * 2f, minDim - outerPad * 2f)
            val outerTL = Offset(outerPad, outerPad)
            listOf(0f, 110f, 220f).forEach { offsetDeg ->
                drawArc(
                    color = coreColor.copy(alpha = 0.85f),
                    startAngle = outerAngle + offsetDeg,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = outerTL,
                    size = outerSize,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating mid ring
            val midPad = minDim * 0.17f
            val midSize = Size(minDim - midPad * 2f, minDim - midPad * 2f)
            val midTL = Offset(midPad, midPad)
            listOf(25f, 145f, 265f).forEach { offsetDeg ->
                drawArc(
                    color = secondaryRing.copy(alpha = 0.9f),
                    startAngle = innerAngle + offsetDeg,
                    sweepAngle = 68f,
                    useCenter = false,
                    topLeft = midTL,
                    size = midSize,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Inner reactor ring
            drawCircle(
                color = coreColor.copy(alpha = 0.45f + 0.35f * pulse),
                radius = minDim * 0.24f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = JarvisColors.CardNavy.copy(alpha = 0.92f),
                radius = minDim * 0.225f,
                center = center
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isThinking) "THINKING" else "CORE",
                style = MaterialTheme.typography.labelMedium,
                color = coreColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isOnline) "ONLINE" else "OFFLINE",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOnline) JarvisColors.EmeraldOk else JarvisColors.AmberWarn
            )
        }
    }
}

@Composable
fun HudPanelCard(
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = JarvisColors.CardNavy,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlightBorder) JarvisColors.BorderBright else JarvisColors.BorderCyan
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun StatusBadgeChip(
    label: String,
    accent: Color = JarvisColors.CyanGlow,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
