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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.smaki.liquidappops.data.BackgroundConfig
import com.smaki.liquidappops.data.WallpaperPreset
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import kotlin.math.roundToInt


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

    // 文字颜色可随背景亮度自适应：亮壁纸下自动切成深色字，避免白字糊成一片。
    var TextPrimary by mutableStateOf(Color(0xFFF8FAFC))
        private set
    var TextSecondary by mutableStateOf(Color(0xFFE2E8F0))
        private set
    var TextMuted by mutableStateOf(Color(0xFFCBD5E1))
        private set

    /** 落在「墨色」（用 TextPrimary 画的实心胶囊）上的文字色。 */
    var TextOnPrimary by mutableStateOf(Color(0xFF0B1220))
        private set

    private val LightPrimary = Color(0xFF0B1220)
    private val LightSecondary = Color(0xFF1E293B)
    private val LightMuted = Color(0xFF475569)

    /** 根据背景平均亮度切换文字配色。 */
    fun applyAdaptiveText(onLightBackground: Boolean) {
        TextPrimary = if (onLightBackground) LightPrimary else Color(0xFFF8FAFC)
        TextSecondary = if (onLightBackground) LightSecondary else Color(0xFFE2E8F0)
        TextMuted = if (onLightBackground) LightMuted else Color(0xFFCBD5E1)
        TextOnPrimary = if (onLightBackground) Color(0xFFFFFFFF) else Color(0xFF0B1220)
    }
}

@Composable
fun LiquidWallpaperBackground(
    config: BackgroundConfig,
    modifier: Modifier = Modifier
) {
    // 一张「整屏模糊底图」：照片走缩略+糊，内置渐变则按同样配色画一遍再糊。
    // 玻璃卡片按自己的屏幕位置从它上面裁一块贴上去。
    // 模糊底图按滑杆强度重建（拖动时防抖 120ms），在后台线程算，避免卡手
    val density = LocalDensity.current
    LaunchedEffect(config.customBitmap, config.preset, config.blurStrengthDp, config.dimAlpha) {
        delay(120)
        val smallRadius = (with(density) { config.blurStrengthDp.dp.toPx() } / 4f).roundToInt()
        val built = withContext(Dispatchers.Default) {
            val photo = config.customBitmap
            if (config.preset == WallpaperPreset.CUSTOM_IMAGE && photo != null) {
                LiquidBackdrop.build(photo, smallRadius, config.dimAlpha)
            } else {
                LiquidBackdrop.buildPreset(config.preset, smallRadius, config.dimAlpha)
            }
        }
        LiquidBackdrop.blurred = built
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged {
                LiquidBackdrop.screenWidthPx = it.width
                LiquidBackdrop.screenHeightPx = it.height
            }
    ) {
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
     * 是否用 Haze 做实时背景模糊。默认开。
     *
     * 关掉只影响「这个节点要不要采样背景」：底色、描边、圆角、高光全部保留，
     * 所以弹窗这类压在遮罩上的卡片关掉它几乎看不出差别，却能避免离屏图层
     * 在退场动画里残留（那就是"关掉调色盘后留一块模糊方块"的来源）。
     */
    blur: Boolean = true,
    /**
     * 深色实底：给「浮在滚动内容之上」的顶栏/底栏用。
     *
     * 这类浮层如果靠实时模糊内容来遮盖下方文字，Haze 会把模糊层的绘制溢出到卡片
     * 下边缘，形成一条不会随滚动移动的糊带（已在真机与模拟器上复现）。
     * 改用一层半透明深色底 + 描边，外观依然是烟熏玻璃，但不会再有溢出。
     */
    darkBase: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    // 卡片在根布局里的位置：用来决定从「整屏模糊底图」上裁哪一块
    var positionInRoot by remember { mutableStateOf(Offset.Zero) }
    val backdrop = LiquidBackdrop.blurred
    val screenW = LiquidBackdrop.screenWidthPx
    val screenH = LiquidBackdrop.screenHeightPx

    Box(
        modifier = modifier
            .clip(shape)
            .onGloballyPositioned { positionInRoot = it.positionInRoot() }
            .drawBehind {
                // 按卡片当前位置，从整屏模糊底图裁一块贴进来。
                // 位置每帧都跟着卡片走，所以滚动时玻璃背后的画面是跟着动的。
                if (blur && backdrop != null && screenW > 0 && screenH > 0) {
                    // 底图是照片（比例和屏幕未必一致），壁纸本身是按 ContentScale.Crop
                    // 铺满的；这里必须用同样的裁切规则，否则玻璃里的画面会比背景"窄一截"、
                    // 和卡片边缘对不齐。
                    val dstAspect = screenW.toFloat() / screenH.toFloat()
                    val srcAspect = backdrop.width.toFloat() / backdrop.height.toFloat()
                    val srcW: Int
                    val srcH: Int
                    val srcX: Int
                    val srcY: Int
                    if (srcAspect > dstAspect) {
                        srcH = backdrop.height
                        srcW = (srcH * dstAspect).roundToInt().coerceAtMost(backdrop.width)
                        srcX = (backdrop.width - srcW) / 2
                        srcY = 0
                    } else {
                        srcW = backdrop.width
                        srcH = (srcW / dstAspect).roundToInt().coerceAtMost(backdrop.height)
                        srcX = 0
                        srcY = (backdrop.height - srcH) / 2
                    }
                    drawImage(
                        image = backdrop,
                        srcOffset = IntOffset(srcX, srcY),
                        srcSize = IntSize(srcW, srcH),
                        dstOffset = IntOffset(
                            (-positionInRoot.x).roundToInt(),
                            (-positionInRoot.y).roundToInt()
                        ),
                        dstSize = IntSize(screenW, screenH),
                        filterQuality = FilterQuality.High
                    )
                }
            }
            .background(
                brush = if (darkBase) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF21C2438),
                            Color(0xF2101626),
                            Color(0xF20A0E1A)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = tintAlpha + 0.05f),
                            Color.White.copy(alpha = tintAlpha * 0.55f),
                            accentGlow.copy(alpha = 0.05f)
                        )
                    )
                }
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
