package com.smaki.liquidappops.ui.theme

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * 整屏模糊底图：由自定义壁纸一次性生成，玻璃卡片按自己的屏幕位置从上面裁一块。
 *
 * 为什么不直接让 Haze 实时模糊：Haze 会缓存背景快照，卡片滚动时裁切位置变了、
 * 糊的内容却没变，于是玻璃背后的画面"定住不动"、还会从卡片边缘溢出。
 * 这里改成预先算好一张糊图，每帧按卡片坐标裁 —— 位置永远跟着卡片走，
 * 也只是一次位图绘制，没有离屏模糊开销。
 */
object LiquidBackdrop {
    var blurred: ImageBitmap? by mutableStateOf(null)
    var screenWidthPx: Int by mutableIntStateOf(0)
    var screenHeightPx: Int by mutableIntStateOf(0)

    /**
     * 先缩小到 1/5，再在小图上做几次盒式模糊。
     *
     * 只缩不放大会出现马赛克方块（上一版就是这个毛病），
     * 缩完再糊一遍，放大时才是一整片柔和的雾面。
     */
    fun build(source: Bitmap): ImageBitmap {
        val targetW = (source.width / 5).coerceAtLeast(40)
        val targetH = (source.height / 5).coerceAtLeast(40)
        val small = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        var current = small
        repeat(2) {
            current = boxBlur(current, radius = 3)
        }
        return current.asImageBitmap()
    }

    private fun boxBlur(source: Bitmap, radius: Int): Bitmap {
        val w = source.width
        val h = source.height
        val input = IntArray(w * h)
        source.getPixels(input, 0, w, 0, 0, w, h)
        val output = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                var count = 0
                for (dy in -radius..radius) {
                    val yy = (y + dy).coerceIn(0, h - 1)
                    val rowOffset = yy * w
                    for (dx in -radius..radius) {
                        val xx = (x + dx).coerceIn(0, w - 1)
                        val pixel = input[rowOffset + xx]
                        a += (pixel ushr 24) and 0xFF
                        r += (pixel ushr 16) and 0xFF
                        g += (pixel ushr 8) and 0xFF
                        b += pixel and 0xFF
                        count++
                    }
                }
                output[y * w + x] =
                    ((a / count) shl 24) or ((r / count) shl 16) or ((g / count) shl 8) or (b / count)
            }
        }
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(output, 0, w, 0, 0, w, h)
        return result
    }
}
