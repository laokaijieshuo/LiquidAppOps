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
 * 整屏模糊底图：由壁纸一次性生成，玻璃卡片按自己的屏幕位置从上面裁一块。
 *
 * 为什么不用 Haze：Haze 会缓存背景快照，卡片滚动时裁切位置变了、糊的内容却没变，
 * 于是玻璃背后的画面"定住不动"，还会从卡片边缘溢出。
 *
 * 这里用「缩小到 1/4 → 三次可分离盒式模糊 → 放大绘制」：
 * 三次盒式模糊已经非常接近高斯（中心极限定理），观感和 RenderEffect 的实时模糊基本一致，
 * 而可分离实现是 O(像素) 的，一次性算完就不再花 GPU。
 */
object LiquidBackdrop {
    var blurred: ImageBitmap? by mutableStateOf(null)
    var screenWidthPx: Int by mutableIntStateOf(0)
    var screenHeightPx: Int by mutableIntStateOf(0)

    fun build(source: Bitmap, radius: Int, dimAlpha: Float): ImageBitmap {
        val scale = 4
        val targetW = (source.width / scale).coerceAtLeast(60)
        val targetH = (source.height / scale).coerceAtLeast(60)
        val small = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        // 小图上半径 5 × 四次模糊，放大到全屏后约等于 60~70px 的模糊半径，
        // 和 Haze 24dp（本地约 66px）观感接近。
        val out = gaussianLikeBlur(small, radius = radius.coerceIn(1, 24), passes = 4, dimAlpha = dimAlpha)
        applyAdaptiveTextColor(out)
        return out.asImageBitmap()
    }

    fun buildPreset(preset: com.smaki.liquidappops.data.WallpaperPreset, radius: Int, dimAlpha: Float): ImageBitmap {
        val w = 135
        val h = 270
        val palette = when (preset) {
            com.smaki.liquidappops.data.WallpaperPreset.SAKURA_NEON ->
                PresetPalette(intArrayOf(0xFF1A0718.toInt(), 0xFF2B0E2E.toInt(), 0xFF140B24.toInt()), 0xFFF472B6.toInt(), 0xFFA855F7.toInt(), 0xFF38BDF8.toInt())
            com.smaki.liquidappops.data.WallpaperPreset.SUNSET_AMBER ->
                PresetPalette(intArrayOf(0xFF1C0C08.toInt(), 0xFF2D1410.toInt(), 0xFF180D1E.toInt()), 0xFFFB923C.toInt(), 0xFFF43F5E.toInt(), 0xFFFACC15.toInt())
            com.smaki.liquidappops.data.WallpaperPreset.CYBER_MINT ->
                PresetPalette(intArrayOf(0xFF041418.toInt(), 0xFF08242B.toInt(), 0xFF0B192C.toInt()), 0xFF2DD4BF.toInt(), 0xFF38BDF8.toInt(), 0xFFA3E635.toInt())
            else ->
                PresetPalette(intArrayOf(0xFF04050A.toInt(), 0xFF080B14.toInt(), 0xFF0B1020.toInt()), 0xFF4CC9F0.toInt(), 0xFFB07CF6.toInt(), 0xFF7C8CF8.toInt())
        }
        val bg = palette.bg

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

        orb(w * 0.24f, h * 0.18f, w * 0.78f, palette.orb1, 108)
        orb(w * 0.80f, h * 0.46f, w * 0.82f, palette.orb2, 96)
        orb(w * 0.32f, h * 0.82f, w * 0.74f, palette.orb3, 66)

        paint.shader = RadialGradient(
            w * 0.5f, h * 0.42f, w * 1.05f,
            intArrayOf(0x00000000, 0x00000000, 0x73000000),
            floatArrayOf(0f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        val out = gaussianLikeBlur(bitmap, radius = radius.coerceIn(1, 24), passes = 3, dimAlpha = dimAlpha)
        applyAdaptiveTextColor(out)
        return out.asImageBitmap()
    }

    private data class PresetPalette(val bg: IntArray, val orb1: Int, val orb2: Int, val orb3: Int)

    /** 按"压暗并模糊之后"的背景平均亮度，决定文字用浅色还是深色。 */
    private fun applyAdaptiveTextColor(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        var sum = 0.0
        for (p in pixels) {
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
        }
        val mean = (sum / pixels.size.coerceAtLeast(1)) / 255.0
        LiquidPalette.applyAdaptiveText(mean > 0.58)
    }

    /** 可分离盒式模糊：横一遍、竖一遍，重复几次就非常接近高斯。 */
    private fun gaussianLikeBlur(source: Bitmap, radius: Int, passes: Int, dimAlpha: Float): Bitmap {
        val w = source.width
        val h = source.height
        var pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        repeat(passes) {
            pixels = blurHorizontal(pixels, w, h, radius)
            pixels = blurVertical(pixels, w, h, radius)
        }
        // 先压暗、再模糊：玻璃里看到的应该是"压暗之后的背景"，
        // 否则亮壁纸下玻璃仍然发白，和外面已经压暗的背景对不上。
        run {
            // 模糊会把高光平均掉，玻璃看起来会比原壁纸暗一点；这里补 5% 亮度抵消，
            // 让"压暗 0%"时的玻璃和壁纸亮度基本一致。
            val keep = (1f - dimAlpha.coerceIn(0f, 0.9f)) * 1.05f
            val factor = (keep * 256).toInt().coerceIn(0, 256)
            for (i in pixels.indices) {
                val p = pixels[i]
                val a = (p ushr 24) and 0xFF
                val r = (((p ushr 16) and 0xFF) * factor) shr 8
                val g = (((p ushr 8) and 0xFF) * factor) shr 8
                val b = ((p and 0xFF) * factor) shr 8
                pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun blurHorizontal(src: IntArray, w: Int, h: Int, r: Int): IntArray {
        val dst = IntArray(w * h)
        val div = 2 * r + 1
        for (y in 0 until h) {
            val row = y * w
            var sa = 0
            var sr = 0
            var sg = 0
            var sb = 0
            for (k in -r..r) {
                val p = src[row + k.coerceIn(0, w - 1)]
                sa += (p ushr 24) and 0xFF
                sr += (p ushr 16) and 0xFF
                sg += (p ushr 8) and 0xFF
                sb += p and 0xFF
            }
            for (x in 0 until w) {
                dst[row + x] = ((sa / div) shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val outPx = src[row + (x - r).coerceIn(0, w - 1)]
                val inPx = src[row + (x + r + 1).coerceIn(0, w - 1)]
                sa += ((inPx ushr 24) and 0xFF) - ((outPx ushr 24) and 0xFF)
                sr += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                sg += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                sb += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
        return dst
    }

    private fun blurVertical(src: IntArray, w: Int, h: Int, r: Int): IntArray {
        val dst = IntArray(w * h)
        val div = 2 * r + 1
        for (x in 0 until w) {
            var sa = 0
            var sr = 0
            var sg = 0
            var sb = 0
            for (k in -r..r) {
                val p = src[k.coerceIn(0, h - 1) * w + x]
                sa += (p ushr 24) and 0xFF
                sr += (p ushr 16) and 0xFF
                sg += (p ushr 8) and 0xFF
                sb += p and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = ((sa / div) shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val outPx = src[(y - r).coerceIn(0, h - 1) * w + x]
                val inPx = src[(y + r + 1).coerceIn(0, h - 1) * w + x]
                sa += ((inPx ushr 24) and 0xFF) - ((outPx ushr 24) and 0xFF)
                sr += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                sg += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                sb += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
        return dst
    }
}
