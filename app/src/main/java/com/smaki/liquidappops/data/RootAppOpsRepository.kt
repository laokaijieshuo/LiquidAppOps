package com.smaki.liquidappops.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.smaki.liquidappops.model.AppInfoItem
import com.smaki.liquidappops.model.AppOpItem
import com.smaki.liquidappops.model.OpMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

object RootAppOpsRepository {

    data class CmdResult(val exitCode: Int, val stdout: String, val stderr: String)

    private val opDict = mapOf(
        "COARSE_LOCATION" to ("粗略定位" to "位置与轨迹"),
        "FINE_LOCATION" to ("精确定位" to "位置与轨迹"),
        "GPS" to ("GPS 卫星定位" to "位置与轨迹"),
        "MONITOR_LOCATION" to ("监控位置" to "位置与轨迹"),
        "MONITOR_HIGH_POWER_LOCATION" to ("高精度后台位置监控" to "位置与轨迹"),
        "ACTIVITY_RECOGNITION" to ("身体活动/步数识别" to "传感器与设备"),
        "BODY_SENSORS" to ("身体传感器" to "传感器与设备"),
        "CAMERA" to ("调用相机" to "相机与麦克风"),
        "RECORD_AUDIO" to ("录制音频 / 麦克风" to "相机与麦克风"),
        "MUTE_MICROPHONE" to ("全局静音麦克风" to "相机与麦克风"),
        "READ_CLIPBOARD" to ("读取剪贴板" to "隐私与剪贴板"),
        "WRITE_CLIPBOARD" to ("写入剪贴板" to "隐私与剪贴板"),
        "READ_CONTACTS" to ("读取通讯录" to "通讯与社交"),
        "WRITE_CONTACTS" to ("修改通讯录" to "通讯与社交"),
        "CALL_PHONE" to ("直接拨打电话" to "通讯与社交"),
        "READ_CALL_LOG" to ("读取通话记录" to "通讯与社交"),
        "WRITE_CALL_LOG" to ("写入通话记录" to "通讯与社交"),
        "READ_SMS" to ("读取短信" to "通讯与社交"),
        "SEND_SMS" to ("发送短信" to "通讯与社交"),
        "RECEIVE_SMS" to ("接收短信" to "通讯与社交"),
        "READ_EXTERNAL_STORAGE" to ("读取外部存储" to "存储与媒体"),
        "WRITE_EXTERNAL_STORAGE" to ("写入外部存储" to "存储与媒体"),
        "MANAGE_EXTERNAL_STORAGE" to ("所有文件管理权限" to "存储与媒体"),
        "READ_MEDIA_IMAGES" to ("读取相册图片 (Android 13+)" to "存储与媒体"),
        "READ_MEDIA_VIDEO" to ("读取视频文件 (Android 13+)" to "存储与媒体"),
        "READ_MEDIA_AUDIO" to ("读取音频文件 (Android 13+)" to "存储与媒体"),
        "ACCESS_MEDIA_LOCATION" to ("读取照片地理位置" to "存储与媒体"),
        "RUN_IN_BACKGROUND" to ("后台运行" to "后台与自启"),
        "RUN_ANY_IN_BACKGROUND" to ("任意后台运行 (严控)" to "后台与自启"),
        "WAKE_LOCK" to ("保持唤醒锁 (防休眠)" to "后台与自启"),
        "BOOT_COMPLETED" to ("开机自启动" to "后台与自启"),
        "START_FOREGROUND" to ("启动前台服务" to "后台与自启"),
        "SYSTEM_ALERT_WINDOW" to ("显示悬浮窗" to "界面与交互"),
        "WRITE_SETTINGS" to ("修改系统设置" to "系统与安全"),
        "REQUEST_INSTALL_PACKAGES" to ("请求安装应用包" to "系统与安全"),
        "GET_USAGE_STATS" to ("查看应用使用情况" to "隐私与剪贴板"),
        "READ_PHONE_STATE" to ("读取手机状态/IMEI" to "隐私与剪贴板"),
        "READ_DEVICE_IDENTIFIERS" to ("读取设备唯一标识符" to "隐私与剪贴板"),
        "POST_NOTIFICATION" to ("发送通知 (Android 13+)" to "界面与交互"),
        "VIBRATE" to ("控制振动" to "传感器与设备"),
        "BLUETOOTH_SCAN" to ("蓝牙扫描" to "传感器与设备"),
        "BLUETOOTH_CONNECT" to ("蓝牙连接" to "传感器与设备"),
        "NEARBY_WIFI_DEVICES" to ("附近 Wi-Fi 设备" to "传感器与设备"),
        "SCHEDULE_EXACT_ALARM" to ("设置精确闹钟" to "后台与自启"),
        "AUTO_REVOKE_PERMISSIONS_IF_UNUSED" to ("闲置自动回收权限" to "系统与安全"),
        "MIUI_AUTO_START" to ("MIUI 自启动" to "MIUI 专属"),
        "MIUI_VIRTUAL_READ_CONTACTS" to ("MIUI 空白通行证-通讯录" to "MIUI 专属"),
        "MIUI_VIRTUAL_READ_CALL_LOG" to ("MIUI 空白通行证-通话记录" to "MIUI 专属"),
        "MIUI_VIRTUAL_READ_SMS" to ("MIUI 空白通行证-短信" to "MIUI 专属"),
        "MIUI_VIRTUAL_READ_PHONE_STATE" to ("MIUI 空白通行证-设备信息" to "MIUI 专属")
    )

    suspend fun execRoot(command: String): CmdResult = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("su", "-c", command).start()
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
            val code = process.waitFor()
            CmdResult(code, stdout, stderr)
        } catch (e: Exception) {
            CmdResult(-1, "", e.message ?: "Root execution failed")
        }
    }

    suspend fun checkRootAvailable(): Boolean {
        val res = execRoot("id")
        return res.exitCode == 0 && res.stdout.contains("uid=0")
    }

    suspend fun loadInstalledApps(context: Context): List<AppInfoItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        packages.map { appInfo ->
            val label = try {
                pm.getApplicationLabel(appInfo).toString()
            } catch (_: Exception) {
                appInfo.packageName
            }
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            AppInfoItem(
                packageName = appInfo.packageName,
                appName = label,
                isSystemApp = isSystem,
                uid = appInfo.uid
            )
        }.sortedWith(compareBy<AppInfoItem> { it.isSystemApp }.thenBy { it.appName.lowercase() })
    }

    suspend fun getAppOpsForPackage(packageName: String): List<AppOpItem> {
        val res = execRoot("cmd appops get $packageName")
        if (res.exitCode != 0 && res.stdout.isBlank()) {
            return emptyList()
        }
        val lines = res.stdout.lines()
        val parsedMap = LinkedHashMap<String, AppOpItem>()

        // Standard format from `cmd appops get <pkg>`:
        // Uid mode: COARSE_LOCATION: ignore
        // READ_CLIPBOARD: ignore; time=+2h15m10s20ms ago; duration=+12ms
        val regex = Regex("""^(?:Uid mode:\s*)?([A-Z0-9_]+):\s*([a-zA-Z0-9_]+)(?:;\s*(.*))?$""")

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("Package ") || line.startsWith("No operations")) continue
            val match = regex.find(line) ?: continue
            val opName = match.groupValues[1]
            val modeRaw = match.groupValues[2]
            val extra = match.groupValues[3]
            val (title, category) = opDict[opName] ?: (formatOpTitle(opName) to guessCategory(opName))
            parsedMap[opName] = AppOpItem(
                opName = opName,
                title = title,
                category = category,
                mode = OpMode.fromRaw(modeRaw),
                lastAccessInfo = extra
            )
        }

        // Ensure core high-value Android 13 ops are always visible even if not yet triggered
        val essentialOps = listOf(
            "READ_CLIPBOARD", "WRITE_CLIPBOARD",
            "FINE_LOCATION", "COARSE_LOCATION",
            "CAMERA", "RECORD_AUDIO",
            "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO",
            "POST_NOTIFICATION", "RUN_ANY_IN_BACKGROUND", "RUN_IN_BACKGROUND",
            "WAKE_LOCK", "SYSTEM_ALERT_WINDOW", "READ_CONTACTS", "READ_PHONE_STATE"
        )
        for (opName in essentialOps) {
            if (!parsedMap.containsKey(opName)) {
                val (title, category) = opDict[opName] ?: (formatOpTitle(opName) to "核心权限")
                parsedMap[opName] = AppOpItem(
                    opName = opName,
                    title = title,
                    category = category,
                    mode = OpMode.DEFAULT,
                    lastAccessInfo = "尚未记录调用"
                )
            }
        }

        return parsedMap.values.toList()
    }

    suspend fun setAppOpMode(packageName: String, opName: String, mode: OpMode): Boolean {
        val res = execRoot("cmd appops set $packageName $opName ${mode.cliValue}")
        return res.exitCode == 0
    }

    suspend fun applyPrivacyHardeningPreset(packageName: String): Int {
        val targets = listOf(
            "READ_CLIPBOARD" to OpMode.IGNORE,
            "RUN_ANY_IN_BACKGROUND" to OpMode.IGNORE,
            "WAKE_LOCK" to OpMode.IGNORE,
            "READ_DEVICE_IDENTIFIERS" to OpMode.IGNORE,
            "GET_USAGE_STATS" to OpMode.IGNORE
        )
        var successCount = 0
        for ((op, mode) in targets) {
            if (setAppOpMode(packageName, op, mode)) successCount++
        }
        return successCount
    }

    private fun formatOpTitle(opName: String): String {
        return opName.lowercase().split("_").joinToString(" ") { part ->
            part.replaceFirstChar { it.uppercase() }
        }
    }

    private fun guessCategory(opName: String): String {
        return when {
            opName.contains("LOCATION") || opName.contains("GPS") -> "位置与轨迹"
            opName.contains("CLIPBOARD") || opName.contains("PHONE") || opName.contains("IDENTIFIER") -> "隐私与剪贴板"
            opName.contains("STORAGE") || opName.contains("MEDIA") -> "存储与媒体"
            opName.contains("BACKGROUND") || opName.contains("WAKE") || opName.contains("BOOT") || opName.contains("ALARM") -> "后台与自启"
            opName.contains("CAMERA") || opName.contains("AUDIO") || opName.contains("MICROPHONE") -> "相机与麦克风"
            opName.contains("MIUI") -> "MIUI 专属"
            else -> "其他系统操作"
        }
    }
}
