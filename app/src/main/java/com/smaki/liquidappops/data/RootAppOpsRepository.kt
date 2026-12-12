package com.smaki.liquidappops.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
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
        // 位置与轨迹
        "COARSE_LOCATION" to ("粗略定位 (网络/基站)" to "位置与轨迹"),
        "FINE_LOCATION" to ("精确定位 (GPS)" to "位置与轨迹"),
        "GPS" to ("GPS 卫星定位" to "位置与轨迹"),
        "MONITOR_LOCATION" to ("后台监控位置" to "位置与轨迹"),
        "MONITOR_HIGH_POWER_LOCATION" to ("高精度位置监控" to "位置与轨迹"),
        "MOCK_LOCATION" to ("模拟位置信息" to "位置与轨迹"),
        "WIFI_SCAN" to ("扫描 Wi-Fi 列表" to "位置与轨迹"),
        "NEIGHBORING_CELLS" to ("读取周边基站信息" to "位置与轨迹"),
        "COARSE_BACKGROUND_LOCATION" to ("后台粗略定位" to "位置与轨迹"),
        "FINE_BACKGROUND_LOCATION" to ("后台精确定位" to "位置与轨迹"),

        // 存储与媒体
        "READ_EXTERNAL_STORAGE" to ("读取外部存储" to "存储与媒体"),
        "WRITE_EXTERNAL_STORAGE" to ("写入外部存储" to "存储与媒体"),
        "MANAGE_EXTERNAL_STORAGE" to ("所有文件管理权限 (全部存储)" to "存储与媒体"),
        "LEGACY_STORAGE" to ("旧版兼容存储模式" to "存储与媒体"),
        "NO_ISOLATED_STORAGE" to ("绕过沙盒隔离存储" to "存储与媒体"),
        "READ_MEDIA_IMAGES" to ("读取相册图片 (Android 13+)" to "存储与媒体"),
        "READ_MEDIA_VIDEO" to ("读取视频文件 (Android 13+)" to "存储与媒体"),
        "READ_MEDIA_AUDIO" to ("读取音频文件 (Android 13+)" to "存储与媒体"),
        "WRITE_MEDIA_IMAGES" to ("写入/修改相册图片" to "存储与媒体"),
        "WRITE_MEDIA_VIDEO" to ("写入/修改视频文件" to "存储与媒体"),
        "WRITE_MEDIA_AUDIO" to ("写入/修改音频文件" to "存储与媒体"),
        "ACCESS_MEDIA_LOCATION" to ("读取照片/视频地理位置" to "存储与媒体"),
        "MANAGE_MEDIA" to ("管理媒体文件 (免确认删改)" to "存储与媒体"),
        "MANAGE_DOCUMENTS" to ("管理文档存储树" to "存储与媒体"),
        "ACCESS_MTP" to ("访问 MTP 媒体传输协议" to "存储与媒体"),

        // 相机与麦克风
        "CAMERA" to ("调用相机拍照/录像" to "相机与麦克风"),
        "RECORD_AUDIO" to ("录制音频 / 使用麦克风" to "相机与麦克风"),
        "MUTE_MICROPHONE" to ("全局静音麦克风" to "相机与麦克风"),
        "PHONE_CALL_MICROPHONE" to ("通话期间使用麦克风" to "相机与麦克风"),
        "PHONE_CALL_CAMERA" to ("通话期间使用相机" to "相机与麦克风"),
        "RECEIVE_AMBIENT_TRIGGER_AUDIO" to ("环境音触发唤醒麦克风" to "相机与麦克风"),

        // 隐私与剪贴板
        "READ_CLIPBOARD" to ("读取剪贴板内容" to "隐私与剪贴板"),
        "WRITE_CLIPBOARD" to ("写入剪贴板内容" to "隐私与剪贴板"),
        "GET_USAGE_STATS" to ("查看应用使用情况统计" to "隐私与剪贴板"),
        "READ_PHONE_STATE" to ("读取手机状态与识别码" to "隐私与剪贴板"),
        "READ_DEVICE_IDENTIFIERS" to ("读取设备唯一标识符 (IMEI/序列号)" to "隐私与剪贴板"),
        "READ_PHONE_NUMBERS" to ("读取本机手机号码" to "隐私与剪贴板"),
        "GET_ACCOUNTS" to ("读取设备账号列表" to "隐私与剪贴板"),
        "USE_FINGERPRINT" to ("使用指纹传感器" to "隐私与剪贴板"),
        "USE_BIOMETRIC" to ("使用生物识别认证" to "隐私与剪贴板"),
        "QUERY_ALL_PACKAGES" to ("读取已安装应用列表" to "隐私与剪贴板"),
        "LOADER_USAGE_STATS" to ("读取应用加载器统计" to "隐私与剪贴板"),

        // 后台与自启
        "RUN_IN_BACKGROUND" to ("后台运行" to "后台与自启"),
        "RUN_ANY_IN_BACKGROUND" to ("任意后台运行 (严控后台驻留)" to "后台与自启"),
        "WAKE_LOCK" to ("保持唤醒锁 (阻止系统休眠)" to "后台与自启"),
        "BOOT_COMPLETED" to ("开机自启动" to "后台与自启"),
        "START_FOREGROUND" to ("启动前台服务" to "后台与自启"),
        "INSTANT_APP_START_FOREGROUND" to ("免安装应用启动前台服务" to "后台与自启"),
        "SCHEDULE_EXACT_ALARM" to ("设置精确闹钟/定时唤醒" to "后台与自启"),
        "USE_EXACT_ALARM" to ("使用系统精确闹钟" to "后台与自启"),
        "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" to ("请求忽略电池优化" to "后台与自启"),
        "AUTO_REVOKE_PERMISSIONS_IF_UNUSED" to ("闲置时自动回收权限" to "后台与自启"),
        "AUTO_REVOKE_MANAGED_BY_INSTALLER" to ("由安装器托管自动回收权限" to "后台与自启"),

        // 界面与交互
        "POST_NOTIFICATION" to ("发送通知栏消息 (Android 13+)" to "界面与交互"),
        "SYSTEM_ALERT_WINDOW" to ("显示悬浮窗 / 覆盖其他应用" to "界面与交互"),
        "PICTURE_IN_PICTURE" to ("进入画中画小窗模式" to "界面与交互"),
        "TOAST_WINDOW" to ("显示悬浮 Toast 提示" to "界面与交互"),
        "TURN_SCREEN_ON" to ("点亮屏幕" to "界面与交互"),
        "USE_FULL_SCREEN_INTENT" to ("使用全屏通知意图 (锁屏弹窗)" to "界面与交互"),
        "ACCESS_NOTIFICATIONS" to ("读取所有通知栏内容" to "界面与交互"),
        "ACCESS_ACCESSIBILITY" to ("使用无障碍辅助服务" to "界面与交互"),
        "PROJECT_MEDIA" to ("屏幕录制 / 投屏捕获" to "界面与交互"),

        // 通讯与社交
        "READ_CONTACTS" to ("读取通讯录联系人" to "通讯与社交"),
        "WRITE_CONTACTS" to ("修改/写入通讯录" to "通讯与社交"),
        "CALL_PHONE" to ("直接拨打电话" to "通讯与社交"),
        "ANSWER_PHONE_CALLS" to ("接听来电" to "通讯与社交"),
        "ACCEPT_HANDOVER" to ("切换继续通话" to "通讯与社交"),
        "PROCESS_OUTGOING_CALLS" to ("监听/拦截去电" to "通讯与社交"),
        "READ_CALL_LOG" to ("读取通话记录" to "通讯与社交"),
        "WRITE_CALL_LOG" to ("写入/删除通话记录" to "通讯与社交"),
        "READ_SMS" to ("读取短信内容" to "通讯与社交"),
        "WRITE_SMS" to ("写入短信数据库" to "通讯与社交"),
        "SEND_SMS" to ("发送短信" to "通讯与社交"),
        "RECEIVE_SMS" to ("接收新短信" to "通讯与社交"),
        "RECEIVE_MMS" to ("接收彩信" to "通讯与社交"),
        "RECEIVE_WAP_PUSH" to ("接收 WAP 推送消息" to "通讯与社交"),
        "READ_ICC_SMS" to ("读取 SIM 卡短信" to "通讯与社交"),
        "WRITE_ICC_SMS" to ("写入 SIM 卡短信" to "通讯与社交"),
        "ADD_VOICEMAIL" to ("添加语音信箱" to "通讯与社交"),
        "READ_CELL_BROADCASTS" to ("读取小区广播消息" to "通讯与社交"),
        "READ_CALENDAR" to ("读取日历日程" to "通讯与社交"),
        "WRITE_CALENDAR" to ("修改/新建日历日程" to "通讯与社交"),

        // 传感器与设备连接
        "ACTIVITY_RECOGNITION" to ("身体活动/步数识别" to "传感器与设备"),
        "BODY_SENSORS" to ("读取身体传感器 (心率等)" to "传感器与设备"),
        "BODY_SENSORS_BACKGROUND" to ("后台读取身体传感器" to "传感器与设备"),
        "HIGH_SAMPLING_RATE_SENSORS" to ("高采样率传感器 (陀螺仪/加速度)" to "传感器与设备"),
        "VIBRATE" to ("控制设备振动马达" to "传感器与设备"),
        "BLUETOOTH_SCAN" to ("扫描附近蓝牙设备" to "传感器与设备"),
        "BLUETOOTH_CONNECT" to ("连接已配对蓝牙设备" to "传感器与设备"),
        "BLUETOOTH_ADVERTISE" to ("发送蓝牙广播" to "传感器与设备"),
        "BLUETOOTH_ADMIN" to ("管理蓝牙开关与配对" to "传感器与设备"),
        "NEARBY_WIFI_DEVICES" to ("扫描/连接附近 Wi-Fi 设备" to "传感器与设备"),
        "CHANGE_WIFI_STATE" to ("切换 Wi-Fi 开关状态" to "传感器与设备"),
        "NFC_TRANSACTION" to ("进行 NFC 交易与刷卡" to "传感器与设备"),
        "UWB_RANGING" to ("UWB 超宽带测距定位" to "传感器与设备"),
        "AUDIO_MEDIA_VOLUME" to ("调节媒体音量" to "传感器与设备"),
        "AUDIO_VOICE_VOLUME" to ("调节通话音量" to "传感器与设备"),
        "AUDIO_RING_VOLUME" to ("调节铃声音量" to "传感器与设备"),
        "AUDIO_ALARM_VOLUME" to ("调节闹钟音量" to "传感器与设备"),
        "AUDIO_NOTIFICATION_VOLUME" to ("调节通知音量" to "传感器与设备"),
        "AUDIO_BLUETOOTH_VOLUME" to ("调节蓝牙音频音量" to "传感器与设备"),
        "TAKE_MEDIA_BUTTONS" to ("监听耳机线控媒体按键" to "传感器与设备"),
        "TAKE_AUDIO_FOCUS" to ("获取音频播放焦点" to "传感器与设备"),
        "PLAY_AUDIO" to ("播放音频流" to "传感器与设备"),

        // 系统与安全
        "WRITE_SETTINGS" to ("修改系统设置" to "系统与安全"),
        "WRITE_SECURE_SETTINGS" to ("修改安全系统设置" to "系统与安全"),
        "REQUEST_INSTALL_PACKAGES" to ("请求安装未知应用 (APK)" to "系统与安全"),
        "REQUEST_DELETE_PACKAGES" to ("请求卸载应用" to "系统与安全"),
        "ACCESS_RESTRICTED_SETTINGS" to ("访问受限设置 (解除侧载限制)" to "系统与安全"),
        "ACTIVATE_VPN" to ("激活 VPN 网络隧道" to "系统与安全"),
        "ACTIVATE_PLATFORM_VPN" to ("激活系统内置 VPN" to "系统与安全"),
        "MANAGE_IPSEC_TUNNELS" to ("管理 IPsec 加密隧道" to "系统与安全"),
        "MANAGE_CREDENTIALS" to ("管理密钥链与安全证书" to "系统与安全"),
        "BIND_ACCESSIBILITY_SERVICE" to ("绑定无障碍服务" to "系统与安全"),
        "MANAGE_ONGOING_CALLS" to ("管理正在进行的通话" to "系统与安全"),
        "ESTABLISH_VPN_SERVICE" to ("建立 VPN 服务" to "系统与安全"),
        "INTERACT_ACROSS_PROFILES" to ("跨工作资料/分身应用交互" to "系统与安全"),

        // MIUI / 澎湃OS 专属操作（直接并入标准分类，不再单独分出“MIUI 专属”标签）
        "MIUI_SERVICE_COMPONENT" to ("关联启动 / 链式唤醒" to "后台与自启"),
        "MIUI_AUTO_START" to ("允许自启动" to "后台与自启"),
        "MIUI_BACKGROUND_START_ACTIVITY" to ("后台弹出界面" to "界面与交互"),
        "MIUI_SHOW_WHEN_LOCKED" to ("锁屏显示界面" to "界面与交互"),
        "MIUI_READ_NOTIFICATION" to ("读取系统通知" to "界面与交互"),
        "MIUI_VIRTUAL_READ_CONTACTS" to ("空白通行证 - 通讯录" to "通讯与社交"),
        "MIUI_VIRTUAL_READ_CALL_LOG" to ("空白通行证 - 通话记录" to "通讯与社交"),
        "MIUI_VIRTUAL_READ_SMS" to ("空白通行证 - 短信" to "通讯与社交"),
        "MIUI_VIRTUAL_READ_PHONE_STATE" to ("空白通行证 - 设备信息" to "隐私与剪贴板"),
        "MIUI_VIRTUAL_READ_CALENDAR" to ("空白通行证 - 日历" to "通讯与社交"),
        "MIUI_NFC" to ("使用 NFC 功能" to "传感器与设备"),
        "MIUI_GET_INSTALLED_APPS" to ("读取应用列表" to "隐私与剪贴板")
    )

    private val tokenWords = mapOf(
        "READ" to "读取",
        "WRITE" to "写入",
        "MANAGE" to "管理",
        "ACCESS" to "访问",
        "MODIFY" to "修改",
        "DELETE" to "删除",
        "REQUEST" to "请求",
        "START" to "启动",
        "STOP" to "停止",
        "RUN" to "运行",
        "BACKGROUND" to "后台",
        "FOREGROUND" to "前台",
        "LOCATION" to "位置",
        "STORAGE" to "存储",
        "EXTERNAL" to "外部",
        "MEDIA" to "媒体",
        "IMAGES" to "图片",
        "VIDEO" to "视频",
        "AUDIO" to "音频",
        "CAMERA" to "相机",
        "MICROPHONE" to "麦克风",
        "RECORD" to "录制",
        "CONTACTS" to "通讯录",
        "SMS" to "短信",
        "CALL" to "通话",
        "LOG" to "记录",
        "PHONE" to "手机",
        "STATE" to "状态",
        "CLIPBOARD" to "剪贴板",
        "NOTIFICATION" to "通知",
        "NOTIFICATIONS" to "通知",
        "BLUETOOTH" to "蓝牙",
        "WIFI" to "Wi-Fi",
        "SENSOR" to "传感器",
        "SENSORS" to "传感器",
        "VIBRATE" to "振动",
        "WAKE" to "唤醒",
        "LOCK" to "锁",
        "ALARM" to "闹钟",
        "PACKAGES" to "安装包",
        "INSTALL" to "安装",
        "SETTINGS" to "设置",
        "SYSTEM" to "系统",
        "WINDOW" to "窗口",
        "ALERT" to "悬浮",
        "USAGE" to "使用情况",
        "STATS" to "统计",
        "IDENTIFIERS" to "标识符",
        "DEVICE" to "设备",
        "NETWORK" to "网络",
        "VPN" to "VPN",
        "NFC" to "NFC",
        "MIUI" to "MIUI"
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
            val iconBmp = try {
                drawableToBitmap(pm.getApplicationIcon(appInfo), 96)
            } catch (_: Exception) {
                null
            }
            AppInfoItem(
                packageName = appInfo.packageName,
                appName = label,
                isSystemApp = isSystem,
                uid = appInfo.uid,
                iconBitmap = iconBmp
            )
        }.sortedWith(compareBy<AppInfoItem> { it.isSystemApp }.thenBy { it.appName.lowercase() })
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    suspend fun getAppOpsForPackage(packageName: String): List<AppOpItem> {
        val res = execRoot("cmd appops get $packageName")
        val lines = res.stdout.lines()
        val parsedMap = LinkedHashMap<String, AppOpItem>()

        val regex = Regex("""^(?:Uid mode:\s*)?([A-Z0-9_]+):\s*([a-zA-Z0-9_]+)(?:;\s*(.*))?$""")

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("Package ") || line.startsWith("No operations")) continue
            val match = regex.find(line) ?: continue
            val opName = match.groupValues[1]
            val modeRaw = match.groupValues[2]
            val extra = match.groupValues[3]
            val (title, category) = opDict[opName] ?: (smartTranslateOp(opName) to guessCategory(opName))
            parsedMap[opName] = AppOpItem(
                opName = opName,
                title = title,
                category = category,
                mode = OpMode.fromRaw(modeRaw),
                lastAccessInfo = translateExtraInfo(extra)
            )
        }

        // 确保高频核心操作与 MIUI 关联启动/自启动始终置顶可见，即使尚未产生调用记录
        val essentialOps = listOf(
            "MIUI_SERVICE_COMPONENT",
            "MIUI_AUTO_START",
            "MIUI_BACKGROUND_START_ACTIVITY",
            "MIUI_SHOW_WHEN_LOCKED",
            "MANAGE_EXTERNAL_STORAGE",
            "READ_EXTERNAL_STORAGE",
            "WRITE_EXTERNAL_STORAGE",
            "READ_MEDIA_IMAGES",
            "READ_MEDIA_VIDEO",
            "READ_MEDIA_AUDIO",
            "READ_CLIPBOARD",
            "WRITE_CLIPBOARD",
            "FINE_LOCATION",
            "COARSE_LOCATION",
            "CAMERA",
            "RECORD_AUDIO",
            "POST_NOTIFICATION",
            "RUN_ANY_IN_BACKGROUND",
            "RUN_IN_BACKGROUND",
            "WAKE_LOCK",
            "SYSTEM_ALERT_WINDOW",
            "REQUEST_INSTALL_PACKAGES",
            "READ_CONTACTS",
            "READ_PHONE_STATE"
        )
        for (opName in essentialOps) {
            if (!parsedMap.containsKey(opName)) {
                val (title, category) = opDict[opName] ?: (smartTranslateOp(opName) to guessCategory(opName))
                parsedMap[opName] = AppOpItem(
                    opName = opName,
                    title = title,
                    category = category,
                    mode = OpMode.DEFAULT,
                    lastAccessInfo = "系统默认策略 · 暂无调用日志"
                )
            }
        }

        return parsedMap.values.toList()
    }

    suspend fun setAppOpMode(packageName: String, opName: String, mode: OpMode): Boolean {
        if (opName == "MANAGE_EXTERNAL_STORAGE") {
            return setManageAllFilesAccess(packageName, mode)
        }
        val cmds = mutableListOf<String>()
        // 同时按操作名和 UID 写入，兼容 Android 13 / MIUI 14 的包级与 UID 级 AppOps 策略
        cmds.add("(cmd appops set $packageName $opName ${mode.cliValue} 2>/dev/null || appops set $packageName $opName ${mode.cliValue} 2>/dev/null)")
        cmds.add("(cmd appops set --uid $packageName $opName ${mode.cliValue} 2>/dev/null || true)")

        // MIUI 关联启动 / 自启动同步兼容数字操作码 (10008=自启动, 10023=关联启动/服务组件)
        if (opName == "MIUI_AUTO_START") {
            cmds.add("(cmd appops set $packageName 10008 ${mode.cliValue} 2>/dev/null || true)")
            cmds.add("(cmd appops set --uid $packageName 10008 ${mode.cliValue} 2>/dev/null || true)")
        } else if (opName == "MIUI_SERVICE_COMPONENT") {
            cmds.add("(cmd appops set $packageName 10023 ${mode.cliValue} 2>/dev/null || true)")
            cmds.add("(cmd appops set --uid $packageName 10023 ${mode.cliValue} 2>/dev/null || true)")
        }
        val res = execRoot(cmds.joinToString(" ; "))
        if (mode == OpMode.ALLOW) {
            when (opName) {
                "READ_EXTERNAL_STORAGE" -> execRoot("pm grant $packageName android.permission.READ_EXTERNAL_STORAGE 2>/dev/null || true")
                "WRITE_EXTERNAL_STORAGE" -> execRoot("pm grant $packageName android.permission.WRITE_EXTERNAL_STORAGE 2>/dev/null || true")
                "READ_MEDIA_IMAGES" -> execRoot("pm grant $packageName android.permission.READ_MEDIA_IMAGES 2>/dev/null || true")
                "READ_MEDIA_VIDEO" -> execRoot("pm grant $packageName android.permission.READ_MEDIA_VIDEO 2>/dev/null || true")
                "READ_MEDIA_AUDIO" -> execRoot("pm grant $packageName android.permission.READ_MEDIA_AUDIO 2>/dev/null || true")
            }
        }
        return res.exitCode == 0 || checkRootAvailable()
    }

    /**
     * 通过 Root 解除 MIUI 14 对本应用的 60Hz 刷新率锁定，强制解锁 120Hz/144Hz 满血高刷
     */
    suspend fun unlockHighRefreshRateViaRoot(packageName: String): String {
        val cmds = listOf(
            "settings put system user_refresh_rate 120",
            "settings put system min_refresh_rate 120.0",
            "settings put system peak_refresh_rate 144.0",
            "settings put secure miui_refresh_rate 120",
            "service call SurfaceFlinger 1035 i32 0 2>/dev/null || true"
        )
        val res = execRoot(cmds.joinToString(" ; "))
        return if (res.exitCode == 0) "已通过 Root 解除系统 60Hz 锁频" else "执行返回: ${res.stderr}"
    }

    /**
     * 针对 Android 11-13 (MIUI 14) 的“所有文件管理权限”进行全链路同步授权：
     * 仅设置 MANAGE_EXTERNAL_STORAGE 经常被系统隔离存储策略拦截，需同步放行/限制
     * MANAGE_EXTERNAL_STORAGE + LEGACY_STORAGE + NO_ISOLATED_STORAGE + 传统外部存储与媒体权限。
     */
    suspend fun setManageAllFilesAccess(packageName: String, mode: OpMode): Boolean {
        val cmds = mutableListOf<String>()
        cmds.add("cmd appops set $packageName MANAGE_EXTERNAL_STORAGE ${mode.cliValue}")
        cmds.add("cmd appops set --uid $packageName MANAGE_EXTERNAL_STORAGE ${mode.cliValue}")

        if (mode == OpMode.ALLOW) {
            cmds.add("cmd appops set $packageName LEGACY_STORAGE allow")
            cmds.add("cmd appops set $packageName NO_ISOLATED_STORAGE allow")
            cmds.add("cmd appops set $packageName READ_EXTERNAL_STORAGE allow")
            cmds.add("cmd appops set $packageName WRITE_EXTERNAL_STORAGE allow")
            cmds.add("cmd appops set $packageName READ_MEDIA_IMAGES allow")
            cmds.add("cmd appops set $packageName READ_MEDIA_VIDEO allow")
            cmds.add("cmd appops set $packageName READ_MEDIA_AUDIO allow")
            cmds.add("pm grant $packageName android.permission.READ_EXTERNAL_STORAGE 2>/dev/null || true")
            cmds.add("pm grant $packageName android.permission.WRITE_EXTERNAL_STORAGE 2>/dev/null || true")
            cmds.add("pm grant $packageName android.permission.READ_MEDIA_IMAGES 2>/dev/null || true")
            cmds.add("pm grant $packageName android.permission.READ_MEDIA_VIDEO 2>/dev/null || true")
            cmds.add("pm grant $packageName android.permission.READ_MEDIA_AUDIO 2>/dev/null || true")
        } else if (mode == OpMode.IGNORE || mode == OpMode.DENY) {
            cmds.add("cmd appops set $packageName LEGACY_STORAGE ${mode.cliValue}")
            cmds.add("cmd appops set $packageName NO_ISOLATED_STORAGE ${mode.cliValue}")
        }

        val joined = cmds.joinToString(" && ")
        val res = execRoot(joined)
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

    fun translateOpPublic(opName: String): Pair<String, String> {
        return opDict[opName] ?: (smartTranslateOp(opName) to guessCategory(opName))
    }

    private fun smartTranslateOp(opName: String): String {
        val parts = opName.split("_").filter { it.isNotBlank() }
        if (parts.isEmpty()) return opName
        val translated = parts.map { token ->
            tokenWords[token] ?: token.lowercase().replaceFirstChar { it.uppercase() }
        }
        return translated.joinToString(" ")
    }

    private fun translateExtraInfo(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace("time=+", "最近访问: ")
            .replace(" ago", "前")
            .replace("duration=+", "耗时: ")
            .replace("rejectTime=+", "最近拒绝: ")
    }

    private fun guessCategory(opName: String): String {
        return when {
            opName.contains("LOCATION") || opName.contains("GPS") || opName.contains("WIFI_SCAN") -> "位置与轨迹"
            opName.contains("CLIPBOARD") || opName.contains("PHONE") || opName.contains("IDENTIFIER") || opName.contains("USAGE") -> "隐私与剪贴板"
            opName.contains("STORAGE") || opName.contains("MEDIA") || opName.contains("DOCUMENTS") -> "存储与媒体"
            opName.contains("BACKGROUND") || opName.contains("WAKE") || opName.contains("BOOT") || opName.contains("ALARM") -> "后台与自启"
            opName.contains("CAMERA") || opName.contains("AUDIO") || opName.contains("MICROPHONE") -> "相机与麦克风"
            opName.contains("SMS") || opName.contains("CALL") || opName.contains("CONTACT") || opName.contains("CALENDAR") -> "通讯与社交"
            opName.contains("BLUETOOTH") || opName.contains("SENSOR") || opName.contains("VIBRATE") || opName.contains("NFC") -> "传感器与设备"
            opName.contains("AUTO_START") || opName.contains("SERVICE_COMPONENT") -> "后台与自启"
            opName.contains("SHOW_WHEN_LOCKED") || opName.contains("START_ACTIVITY") || opName.contains("NOTIFICATION") -> "界面与交互"
            opName.contains("INSTALLED_APPS") || opName.contains("VIRTUAL_") -> "隐私与剪贴板"
            else -> "系统与安全"
        }
    }
}
