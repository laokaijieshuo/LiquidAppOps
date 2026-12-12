package com.smaki.liquidappops.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild
import kotlin.math.cos
import kotlin.math.sin

object LiquidPalette {
    val DeepSpaceStart = Color(0xFF070B14)
    val DeepSpaceMid = Color(0xFF0E172A)
    val DeepSpaceEnd = Color(0xFF131D36)

    val CyanGlow = Color(0xFF38BDF8)
    val VioletGlow = Color(0xFFA855F7)
    val EmeraldGlow = Color(0xFF34D399)
    val AmberGlow = Color(0xFFFBBF24)
    val RoseGlow = Color(0xFFFB7185)

    val GlassFillTop = Color(0x36FFFFFF)
    val GlassFillBottom = Color(0x14FFFFFF)
    val GlassBorderBright = Color(0x70FFFFFF)
    val GlassBorderSubtle = Color(0x22FFFFFF)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)
}

@Composable
fun LiquidAuroraBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        LiquidPalette.DeepSpaceStart,
                        LiquidPalette.DeepSpaceMid,
                        LiquidPalette.DeepSpaceEnd
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val orb1Center = Offset(
                x = w * (0.25f + 0.14f * cos(phase)),
                y = h * (0.20f + 0.10f * sin(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidPalette.CyanGlow.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = orb1Center
            )

            val orb2Center = Offset(
                x = w * (0.78f + 0.12f * sin(phase * 0.8f)),
                y = h * (0.48f + 0.12f * cos(phase * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidPalette.VioletGlow.copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = orb2Center
            )

            val orb3Center = Offset(
                x = w * (0.35f + 0.15f * sin(phase * 1.1f)),
                y = h * (0.82f + 0.08f * cos(phase * 1.1f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidPalette.EmeraldGlow.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = w * 0.60f
                ),
                radius = w * 0.60f,
                center = orb3Center
            )
        }
    }
}

@Composable
fun LiquidGlassCard(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    blurRadius: Dp = 22.dp,
    tintAlpha: Float = 0.16f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = Color(0x40000000),
                spotColor = Color(0x5538BDF8)
            )
            .clip(shape)
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    tint = Color.White.copy(alpha = tintAlpha),
                    blurRadius = blurRadius,
                    noiseFactor = 0.04f
                )
            )
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        LiquidPalette.GlassFillTop,
                        LiquidPalette.GlassFillBottom
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 600f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        LiquidPalette.GlassBorderBright,
                        LiquidPalette.GlassBorderSubtle,
                        Color(0x4538BDF8)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(500f, 500f)
                ),
                shape = shape
            ),
        content = content
    )
}
