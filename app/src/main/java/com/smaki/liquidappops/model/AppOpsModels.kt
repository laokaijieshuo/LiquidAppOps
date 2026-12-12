package com.smaki.liquidappops.model

import android.graphics.Bitmap

enum class OpMode(val cliValue: String, val label: String) {
    ALLOW("allow", "允许"),
    FOREGROUND("foreground", "仅前台"),
    IGNORE("ignore", "忽略"),
    DENY("deny", "拒绝"),
    DEFAULT("default", "默认");

    companion object {
        fun fromRaw(raw: String): OpMode {
            val clean = raw.trim().lowercase()
            return when {
                clean.startsWith("allow") -> ALLOW
                clean.startsWith("foreground") -> FOREGROUND
                clean.startsWith("ignore") -> IGNORE
                clean.startsWith("deny") -> DENY
                clean.startsWith("default") -> DEFAULT
                else -> DEFAULT
            }
        }
    }
}

data class AppOpItem(
    val opName: String,
    val title: String,
    val category: String,
    val mode: OpMode,
    val lastAccessInfo: String = ""
)

data class AppInfoItem(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val uid: Int,
    val iconBitmap: Bitmap? = null
)
