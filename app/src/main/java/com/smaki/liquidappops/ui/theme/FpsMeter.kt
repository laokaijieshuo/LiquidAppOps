package com.smaki.liquidappops.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos

/**
 * 简易帧率计：每 0.5 秒统计一次真实渲染帧数。
 * 只在需要排查掉帧时打开，关闭时不注册任何逐帧回调。
 */
@Composable
fun rememberFps(enabled: Boolean): Int {
    var fps by remember { mutableIntStateOf(0) }
    LaunchedEffect(enabled) {
        if (!enabled) {
            fps = 0
            return@LaunchedEffect
        }
        var frames = 0
        var windowStart = 0L
        while (true) {
            withFrameNanos { now ->
                if (windowStart == 0L) windowStart = now
                frames++
                val elapsed = now - windowStart
                if (elapsed >= 500_000_000L) {
                    fps = ((frames.toDouble() * 1_000_000_000.0) / elapsed).toInt()
                    frames = 0
                    windowStart = now
                }
            }
        }
    }
    return fps
}
