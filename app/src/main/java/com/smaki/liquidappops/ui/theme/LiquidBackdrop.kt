package com.smaki.liquidappops.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap

/**
 * 一张「整屏大小的重度模糊壁纸」，由自定义壁纸文件一次性缩略生成。
 *
 * 玻璃卡片不再用 Haze 做实时模糊（Haze 会缓存内容快照：卡片滚动时背后那块糊
 * 图案会定住不动，还会从卡片边缘漏出来），而是按卡片在屏幕上的位置，从这张
 * 糊图上裁一块贴进去 —— 位置每帧都跟着卡片走，永远不会"糊在空中不动"，
 * 而且只是一次位图绘制，没有离屏模糊开销。
 */
object LiquidBackdrop {
    var blurred: ImageBitmap? by mutableStateOf(null)
    var screenWidthPx: Int by mutableIntStateOf(0)
    var screenHeightPx: Int by mutableIntStateOf(0)
}
