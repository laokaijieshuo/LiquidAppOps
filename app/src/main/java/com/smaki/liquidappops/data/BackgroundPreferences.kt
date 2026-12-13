package com.smaki.liquidappops.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class WallpaperPreset(val id: String, val label: String) {
    AURORA_CYAN("aurora_cyan", "深空极光"),
    SAKURA_NEON("sakura_neon", "霓虹樱夜"),
    SUNSET_AMBER("sunset_amber", "暮光橘海"),
    CYBER_MINT("cyber_mint", "赛博薄荷"),
    CUSTOM_IMAGE("custom_image", "自定义相册壁纸")
}

data class BackgroundConfig(
    val preset: WallpaperPreset = WallpaperPreset.AURORA_CYAN,
    val dimAlpha: Float = 0.28f,
    val blurStrengthDp: Float = 24f,
    val customBitmap: Bitmap? = null,
    val motionEnabled: Boolean = true
)

object BackgroundPreferences {
    private const val PREF_NAME = "liquid_bg_prefs"
    private const val KEY_PRESET = "preset_id"
    private const val KEY_DIM = "dim_alpha"
    private const val KEY_BLUR = "blur_dp"
    private const val KEY_MOTION = "motion_enabled"
    private const val BG_FILENAME = "custom_wallpaper.jpg"

    fun loadConfig(context: Context): BackgroundConfig {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val presetId = sp.getString(KEY_PRESET, WallpaperPreset.AURORA_CYAN.id) ?: WallpaperPreset.AURORA_CYAN.id
        val preset = WallpaperPreset.entries.find { it.id == presetId } ?: WallpaperPreset.AURORA_CYAN
        val dim = sp.getFloat(KEY_DIM, 0.28f).coerceIn(0f, 0.75f)
        val blur = sp.getFloat(KEY_BLUR, 24f).coerceIn(8f, 40f)
        val bmp = loadCustomBitmap(context)
        val motion = sp.getBoolean(KEY_MOTION, true)
        val effectivePreset = if (preset == WallpaperPreset.CUSTOM_IMAGE && bmp == null) {
            WallpaperPreset.AURORA_CYAN
        } else {
            preset
        }
        return BackgroundConfig(
            preset = effectivePreset,
            dimAlpha = dim,
            blurStrengthDp = blur,
            customBitmap = bmp,
            motionEnabled = motion
        )
    }

    fun savePreset(context: Context, preset: WallpaperPreset) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRESET, preset.id)
            .apply()
    }

    fun saveDimAlpha(context: Context, dimAlpha: Float) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_DIM, dimAlpha.coerceIn(0f, 0.75f))
            .apply()
    }

    fun saveBlurStrength(context: Context, blurDp: Float) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_BLUR, blurDp.coerceIn(8f, 40f))
            .apply()
    }

    fun saveMotionEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MOTION, enabled)
            .apply()
    }

    suspend fun importCustomWallpaper(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val rawBitmap = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null

            // 限制最大边长为 2400px，兼顾高刷屏清晰度与内存占用
            val maxDim = 2400
            val w = rawBitmap.width
            val h = rawBitmap.height
            val scaled = if (w > maxDim || h > maxDim) {
                val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (w * ratio).toInt().coerceAtLeast(1),
                    (h * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                rawBitmap
            }

            val destFile = File(context.filesDir, BG_FILENAME)
            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            savePreset(context, WallpaperPreset.CUSTOM_IMAGE)
            scaled
        } catch (_: Exception) {
            null
        }
    }

    private fun loadCustomBitmap(context: Context): Bitmap? {
        val file = File(context.filesDir, BG_FILENAME)
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }
}
