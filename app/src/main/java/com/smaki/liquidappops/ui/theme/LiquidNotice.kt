package com.smaki.liquidappops.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 应用内浮层提示，替代系统 Toast。
 *
 * 系统 Toast 在 Android 12+ 上是固定的灰色圆角胶囊，丑且不可控；
 * 这里用一整块玻璃浮层，跟随应用的动效节奏弹出，点击即可收起。
 */
object LiquidNotice {

    enum class Level { SUCCESS, ERROR, INFO }

    data class Message(val id: Long, val text: String, val level: Level)

    private val _state = MutableStateFlow<Message?>(null)
    val state: StateFlow<Message?> = _state

    private var counter = 0L

    fun show(text: String, level: Level = Level.INFO) {
        if (text.isBlank()) return
        counter += 1
        _state.value = Message(counter, text, level)
    }

    fun success(text: String) = show(text, Level.SUCCESS)
    fun error(text: String) = show(text, Level.ERROR)

    fun dismiss() {
        _state.value = null
    }
}

/** 挂在根布局上的浮层宿主，整个 App 只需要一个。 */
@Composable
fun LiquidNoticeHost(
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 96.dp,
    autoDismissMs: Long = 2600L
) {
    val message by LiquidNotice.state.collectAsState()
    var displayed by remember { mutableStateOf<LiquidNotice.Message?>(null) }

    LaunchedEffect(message?.id) {
        val current = message ?: return@LaunchedEffect
        displayed = current
        delay(autoDismissMs)
        if (LiquidNotice.state.value?.id == current.id) {
            LiquidNotice.dismiss()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { it }
        ) + fadeIn(tween(160)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)),
        exit = fadeOut(tween(140)) +
            slideOutVertically(tween(190)) { it / 2 } +
            scaleOut(targetScale = 0.96f, animationSpec = tween(190)),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = bottomPadding)
    ) {
        displayed?.let { NoticeCard(it) }
    }
}

@Composable
private fun NoticeCard(message: LiquidNotice.Message) {
    val accent = when (message.level) {
        LiquidNotice.Level.SUCCESS -> LiquidPalette.EmeraldGlow
        LiquidNotice.Level.ERROR -> LiquidPalette.RoseGlow
        LiquidNotice.Level.INFO -> LiquidPalette.CyanGlow
    }
    val icon = when (message.level) {
        LiquidNotice.Level.SUCCESS -> Icons.Rounded.CheckCircle
        LiquidNotice.Level.ERROR -> Icons.Rounded.Error
        LiquidNotice.Level.INFO -> Icons.Rounded.Info
    }

    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xF2141B2C),
                        Color(0xF2080B14)
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = 0.42f), shape)
            .clickable { LiquidNotice.dismiss() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(11.dp))
        Column {
            Text(
                text = when (message.level) {
                    LiquidNotice.Level.SUCCESS -> "操作成功"
                    LiquidNotice.Level.ERROR -> "没有生效"
                    LiquidNotice.Level.INFO -> "提示"
                },
                color = accent.copy(alpha = 0.9f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = message.text,
                color = LiquidPalette.TextPrimary,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                maxLines = 3
            )
        }
    }
}
