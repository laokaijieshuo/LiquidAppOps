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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild
import kotlin.math.cos
import kotlin.math.sin

object LiquidPalette {
    val DeepSpaceStart = Color(0xFF050811)
    val DeepSpaceMid = Color(0xFF0A1122)
    val DeepSpaceEnd = Color(0xFF0E172E)

    val CyanGlow = Color(0xFF38BDF8)
    val IndigoGlow = Color(0xFF818CF8)
    val VioletGlow = Color(0xFFC084FC)
    val EmeraldGlow = Color(0xFF34D399)
    val AmberGlow = Color(0xFFFBBF24)
    val RoseGlow = Color(0xFFFB7185)

    // 纯净玻璃层（不使用会导致内部脏灰的 elevation shadow）
    val GlassSurfaceTop = Color(0x28FFFFFF)
    val GlassSurfaceBottom = Color(0x0DFFFFFF)
    val GlassSpecularTop = Color(0x88FFFFFF)
    val GlassSpecularMid = Color(0x26FFFFFF)
    val GlassSpecularBottom = Color(0x4438BDF8)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)
}

@Composable
fun LiquidAuroraBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "liquid_aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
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

            // 流体光球 1：天青折射光斑
            val c1 = Offset(
                x = w * (0.22f + 0.16f * cos(phase)),
                y = h * (0.16f + 0.08f * sin(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidPalette.CyanGlow.copy(alpha = 0.42f),
                        LiquidPalette.IndigoGlow.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = c1,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = c1
            )

            // 流体光球 2：紫罗兰折射光斑
            val c2 = Offset(
                x = w * (0.82f + 0.14f * sin(phase * 0.85f)),
                y = h * (0.45f + 0.12f * cos(phase * 0.85f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidPalette.VioletGlow.copy(alpha = 0.36f),
                        Color.Transparent
                    ),
                    center = c2,
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = c2
            )

            // 流体光球 3：翡翠底部弥散光斑
            val c3 = Offset(
                x = w * (0.30f + 0.18f * sin(phase * 1.15f)),
                y = h * (0.84f + 0.08f * cos(phase * 1.15f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidPalette.EmeraldGlow.copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    center = c3,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = c3
            )
        }
    }
}

/**
 * 真·液化玻璃容器：
 * - 摒弃会渲染内部脏灰阴影的 Modifier.shadow()
 * - 使用 Haze 实时捕获背后滚动内容与流体光斑并执行原生 RenderEffect 高斯模糊
 * - 顶部高光镜面反射渐变 + 边缘双色折射高光描边 + 内部微高光弧线
 */
@Composable
fun LiquidGlassCard(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadiusDp: Dp = 24.dp,
    blurRadius: Dp = 24.dp,
    tintAlpha: Float = 0.10f,
    accentGlow: Color = LiquidPalette.CyanGlow,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    tint = Color(0xFF0F172A).copy(alpha = 0.28f),
                    blurRadius = blurRadius,
                    noiseFactor = 0.025f
                )
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = tintAlpha + 0.08f),
                        Color.White.copy(alpha = tintAlpha * 0.45f),
                        accentGlow.copy(alpha = 0.06f)
                    )
                )
            )
            .drawBehind {
                // 液态玻璃顶部内部高光折射层（模拟曲面玻璃顶沿反光）
                val r = cornerRadiusDp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.26f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.35f
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        LiquidPalette.GlassSpecularTop,
                        LiquidPalette.GlassSpecularMid,
                        accentGlow.copy(alpha = 0.45f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(800f, 800f)
                ),
                shape = shape
            ),
        content = content
    )
}
