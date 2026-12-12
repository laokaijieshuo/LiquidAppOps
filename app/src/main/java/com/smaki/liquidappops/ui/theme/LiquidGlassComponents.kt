package com.smaki.liquidappops.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smaki.liquidappops.data.BackgroundConfig
import com.smaki.liquidappops.data.WallpaperPreset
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

    val GlassSpecularTop = Color(0x99FFFFFF)
    val GlassSpecularMid = Color(0x2EFFFFFF)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFE2E8F0)
    val TextMuted = Color(0xFFCBD5E1)
}

@Composable
fun LiquidWallpaperBackground(
    config: BackgroundConfig,
    modifier: Modifier = Modifier
) {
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

    Box(modifier = modifier.fillMaxSize()) {
        val customBmp = config.customBitmap
        if (config.preset == WallpaperPreset.CUSTOM_IMAGE && customBmp != null) {
            Image(
                bitmap = customBmp.asImageBitmap(),
                contentDescription = "Custom Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val (bgColors, orb1Color, orb2Color, orb3Color) = when (config.preset) {
                WallpaperPreset.SAKURA_NEON -> Quadruple(
                    listOf(Color(0xFF1A0718), Color(0xFF2B0E2E), Color(0xFF140B24)),
                    Color(0xFFF472B6),
                    Color(0xFFA855F7),
                    Color(0xFF38BDF8)
                )
                WallpaperPreset.SUNSET_AMBER -> Quadruple(
                    listOf(Color(0xFF1C0C08), Color(0xFF2D1410), Color(0xFF180D1E)),
                    Color(0xFFFB923C),
                    Color(0xFFF43F5E),
                    Color(0xFFFACC15)
                )
                WallpaperPreset.CYBER_MINT -> Quadruple(
                    listOf(Color(0xFF041418), Color(0xFF08242B), Color(0xFF0B192C)),
                    Color(0xFF2DD4BF),
                    Color(0xFF38BDF8),
                    Color(0xFFA3E635)
                )
                else -> Quadruple(
                    listOf(LiquidPalette.DeepSpaceStart, LiquidPalette.DeepSpaceMid, LiquidPalette.DeepSpaceEnd),
                    LiquidPalette.CyanGlow,
                    LiquidPalette.VioletGlow,
                    LiquidPalette.EmeraldGlow
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(bgColors))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    val c1 = Offset(
                        x = w * (0.22f + 0.16f * cos(phase)),
                        y = h * (0.16f + 0.08f * sin(phase))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orb1Color.copy(alpha = 0.50f), Color.Transparent),
                            center = c1,
                            radius = w * 0.75f
                        ),
                        radius = w * 0.75f,
                        center = c1
                    )

                    val c2 = Offset(
                        x = w * (0.82f + 0.14f * sin(phase * 0.85f)),
                        y = h * (0.45f + 0.12f * cos(phase * 0.85f))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orb2Color.copy(alpha = 0.44f), Color.Transparent),
                            center = c2,
                            radius = w * 0.80f
                        ),
                        radius = w * 0.80f,
                        center = c2
                    )

                    val c3 = Offset(
                        x = w * (0.30f + 0.18f * sin(phase * 1.15f)),
                        y = h * (0.84f + 0.08f * cos(phase * 1.15f))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orb3Color.copy(alpha = 0.34f), Color.Transparent),
                            center = c3,
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = c3
                    )
                }
            }
        }

        // 可调节全局暗化层，保障浅色相册壁纸下文字依然高对比清晰可读
        if (config.dimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = config.dimAlpha))
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun LiquidGlassCard(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadiusDp: Dp = 24.dp,
    blurRadius: Dp = 24.dp,
    tintAlpha: Float = 0.08f,
    accentGlow: Color = LiquidPalette.CyanGlow,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    tint = Color(0xFF0B1120).copy(alpha = 0.24f),
                    blurRadius = blurRadius,
                    noiseFactor = 0.02f
                )
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = tintAlpha + 0.10f),
                        Color.White.copy(alpha = tintAlpha * 0.35f),
                        accentGlow.copy(alpha = 0.05f)
                    )
                )
            )
            .drawBehind {
                val r = cornerRadiusDp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.32f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.38f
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
