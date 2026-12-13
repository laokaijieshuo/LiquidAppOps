package com.smaki.liquidappops.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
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

    /**
     * 内置渐变壁纸也要有一张「模糊底图」，否则顶栏/卡片在渐变主题下会退化成纯色块。
     * 直接把同样的渐变 + 光斑按小尺寸画一遍再糊一次，开销可以忽略。
     */
    fun buildPreset(preset: com.smaki.liquidappops.data.WallpaperPreset): ImageBitmap {
        val w = 120
        val h = 240
        val (bg, orb1, orb2, orb3) = when (preset) {
            com.smaki.liquidappops.data.WallpaperPreset.SAKURA_NEON ->
                PresetPalette(intArrayOf(0xFF1A0718.toInt(), 0xFF2B0E2E.toInt(), 0xFF140B24.toInt()), 0xFFF472B6.toInt(), 0xFFA855F7.toInt(), 0xFF38BDF8.toInt())
            com.smaki.liquidappops.data.WallpaperPreset.SUNSET_AMBER ->
                PresetPalette(intArrayOf(0xFF1C0C08.toInt(), 0xFF2D1410.toInt(), 0xFF180D1E.toInt()), 0xFFFB923C.toInt(), 0xFFF43F5E.toInt(), 0xFFFACC15.toInt())
            com.smaki.liquidappops.data.WallpaperPreset.CYBER_MINT ->
                PresetPalette(intArrayOf(0xFF041418.toInt(), 0xFF08242B.toInt(), 0xFF0B192C.toInt()), 0xFF2DD4BF.toInt(), 0xFF38BDF8.toInt(), 0xFFA3E635.toInt())
            else ->
                PresetPalette(intArrayOf(0xFF04050A.toInt(), 0xFF080B14.toInt(), 0xFF0B1020.toInt()), 0xFF4CC9F0.toInt(), 0xFFB07CF6.toInt(), 0xFF7C8CF8.toInt())
        }

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(bg[0], bg[1], bg[2]),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        fun orb(cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
            paint.shader = RadialGradient(
                cx, cy, radius,
                intArrayOf((alpha shl 24) or (color and 0x00FFFFFF), color and 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, radius, paint)
        }

        orb(w * 0.24f, h * 0.18f, w * 0.78f, orb1, 108)
        orb(w * 0.80f, h * 0.46f, w * 0.82f, orb2, 96)
        orb(w * 0.32f, h * 0.82f, w * 0.74f, orb3, 66)

        paint.shader = RadialGradient(
            w * 0.5f, h * 0.42f, w * 1.05f,
            intArrayOf(0x00000000, 0x00000000, 0x73000000),
            floatArrayOf(0f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        return boxBlur(boxBlur(bitmap, radius = 2), radius = 2).asImageBitmap()
    }

    private data class PresetPalette(
        val bg: IntArray,
        val orb1: Int,
        val orb2: Int,
        val orb3: Int
    )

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
