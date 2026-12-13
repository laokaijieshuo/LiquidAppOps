package com.smaki.liquidappops.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * 全局液态动效参数。所有动画统一从这里取时长与曲线，
 * 保证整个 App 的节奏一致，不会一处快一处慢。
 */
object LiquidMotion {
    const val RevealDurationMs = 430
    const val RevealStepMs = 28
    const val RevealMaxSteps = 9
    const val RevealDistanceDp = 18f
    const val PressScale = 0.965f
    const val FastMs = 130
    const val BaseMs = 240
    const val SheenBandMs = 1500
}

/**
 * 卡片的“液态压缩”反馈：按下时轻微内缩并弹性回弹。
 * 比系统 Ripple 更贴合玻璃质感，且不会额外触发模糊采样。
 */
fun Modifier.liquidPress(
    enabled: Boolean = true,
    scaleDown: Float = LiquidMotion.PressScale,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = 0.52f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquid_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * 列表项错峰入场：每项延迟一点、从下方淡入上浮。
 * 只走绘制阶段的 alpha / translationY，不触发重排，长列表也不掉帧。
 */
@Composable
fun Modifier.staggeredReveal(
    index: Int,
    enabled: Boolean = true,
    delayPerItemMs: Int = LiquidMotion.RevealStepMs,
    maxSteps: Int = LiquidMotion.RevealMaxSteps,
    distanceDp: Float = LiquidMotion.RevealDistanceDp,
    durationMs: Int = LiquidMotion.RevealDurationMs
): Modifier {
    // 关掉入场动画时连 graphicsLayer 都不要挂：带 alpha 的图层会让每一行都被单独
    // 离屏合成，滚动时白白多出一堆 GPU 开销。
    if (!enabled) return this

    var started by remember { mutableStateOf(false) }
    LaunchedEffect(enabled, index) {
        if (!enabled) {
            started = true
            return@LaunchedEffect
        }
        val step = index.coerceIn(0, maxSteps)
        if (step > 0) delay(step.toLong() * delayPerItemMs)
        started = true
    }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "reveal_$index"
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * distanceDp * density
    }
}

/**
 * 玻璃边缘的高光扫掠：一道极淡的镜面反射沿对角线滑过。
 * 画在内容之下、背景之上，不参与 Haze 采样。
 */
@Composable
fun BoxScope.GlassSheenOverlay(
    enabled: Boolean = true,
    intensity: Float = 0.07f,
    cycleOffsetMs: Int = 1500
) {
    if (!enabled) return
    val transition = rememberInfiniteTransition(label = "sheen")
    val head by transition.animateFloat(
        initialValue = -1.35f,
        targetValue = 2.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = LiquidMotion.SheenBandMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(cycleOffsetMs)
        ),
        label = "sheen_head"
    )
    Box(
        modifier = Modifier
            .matchParentSize()
            .drawWithContent {
                drawContent()
                val band = size.width * 0.42f
                val cx = head * size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = intensity * 0.55f),
                            Color.White.copy(alpha = intensity),
                            Color.White.copy(alpha = intensity * 0.35f),
                            Color.Transparent
                        ),
                        start = Offset(cx - band, 0f),
                        end = Offset(cx + band, size.height * 0.85f)
                    )
                )
            }
    )
}

/** 骨架屏流光刷子：一条高光在灰条上循环滑动。 */
@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val width = 900f
    return Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.05f)
        ),
        start = Offset(shift * width, 0f),
        end = Offset(shift * width + width * 0.6f, width * 0.4f)
    )
}

/** 单条骨架卡片：图标块 + 两行占位文字，带流光。 */
@Composable
fun LiquidSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color.White.copy(alpha = 0.10f))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                SkeletonBar(widthFraction = 0.52f, barHeight = 13.dp)
                Spacer(modifier = Modifier.height(7.dp))
                SkeletonBar(widthFraction = 0.72f, barHeight = 9.dp)
            }
        }
    }
}

@Composable
private fun SkeletonBar(widthFraction: Float, barHeight: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(barHeight)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.12f))
    )
}
