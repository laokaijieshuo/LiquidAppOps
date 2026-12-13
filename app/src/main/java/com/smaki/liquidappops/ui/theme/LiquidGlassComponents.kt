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
    val DeepSpaceStart = Color(0xFF04050A)
    val DeepSpaceMid = Color(0xFF080B14)
    val DeepSpaceEnd = Color(0xFF0B1020)

    val CyanGlow = Color(0xFF4CC9F0)
    val IndigoGlow = Color(0xFF7C8CF8)
    val VioletGlow = Color(0xFFB07CF6)
    val EmeraldGlow = Color(0xFF3DDC97)
    val AmberGlow = Color(0xFFF5B940)
    val RoseGlow = Color(0xFFF26D85)

    val GlassSpecularTop = Color(0x7AFFFFFF)
    val GlassSpecularMid = Color(0x1FFFFFFF)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFE2E8F0)
    val TextMuted = Color(0xFFCBD5E1)
}

@Composable
fun LiquidWallpaperBackground(
    config: BackgroundConfig,
    modifier: Modifier = Modifier
) {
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
                    LiquidPalette.IndigoGlow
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

                    val c1 = Offset(x = w * 0.24f, y = h * 0.18f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orb1Color.copy(alpha = 0.42f), Color.Transparent),
                            center = c1,
                            radius = w * 0.78f
                        ),
                        radius = w * 0.78f,
                        center = c1
                    )

                    val c2 = Offset(x = w * 0.80f, y = h * 0.46f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orb2Color.copy(alpha = 0.38f), Color.Transparent),
                            center = c2,
                            radius = w * 0.82f
                        ),
                        radius = w * 0.82f,
                        center = c2
                    )

                    val c3 = Offset(x = w * 0.32f, y = h * 0.82f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orb3Color.copy(alpha = 0.26f), Color.Transparent),
                            center = c3,
                            radius = w * 0.74f
                        ),
                        radius = w * 0.74f,
                        center = c3
                    )

                    // 暗角：把视线收进中间，玻璃卡片的边缘才不会和背景糊在一起
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f)
                            ),
                            center = Offset(w * 0.5f, h * 0.42f),
                            radius = w * 1.05f
                        )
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
    sheen: Boolean = false,
    sheenOffsetMs: Int = 1500,
    /**
     * 是否做实时背景模糊（Haze）。
     *
     * 列表里每一行都单独模糊一次是很贵的：滚动时每帧要对 8 张卡片各做一遍高斯模糊，
     * 120Hz 下几乎必然掉帧。滚动列表里的行因此默认关掉实时模糊，只留半透明底色 +
     * 描边 —— 背景本身是平滑的极光渐变，肉眼看不出差别，但每帧省掉 8 次模糊。
     * 顶栏、底栏、弹窗这些"真的压在内容上"的少数浮层仍然开模糊。
     */
    blur: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (blur) {
                    Modifier.hazeChild(
                        state = hazeState,
                        // 必须把圆角 shape 交给 Haze：它自己会按这个形状裁剪模糊层。
                        // 只靠外层 Modifier.clip() 时，Haze 的离屏渲染层在某些机型上会漏出一个
                        // 直角矩形（就是那块“液态玻璃背后的实色块”）。
                        shape = shape,
                        style = HazeStyle(
                            tint = Color.White.copy(alpha = 0.05f),
                            blurRadius = blurRadius,
                            noiseFactor = 0.0f
                        )
                    )
                } else {
                    Modifier
                }
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = tintAlpha + if (blur) 0.05f else 0.09f),
                        Color.White.copy(alpha = tintAlpha * 0.55f),
                        accentGlow.copy(alpha = 0.05f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        LiquidPalette.GlassSpecularTop,
                        LiquidPalette.GlassSpecularMid,
                        accentGlow.copy(alpha = 0.26f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(800f, 800f)
                ),
                shape = shape
            )
    ) {
        GlassSheenOverlay(enabled = sheen, cycleOffsetMs = sheenOffsetMs)
        content()
    }
}
