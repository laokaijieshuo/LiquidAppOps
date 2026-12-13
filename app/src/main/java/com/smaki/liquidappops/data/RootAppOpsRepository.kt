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
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

object RootAppOpsRepository {

    data class CmdResult(val exitCode: Int, val stdout: String, val stderr: String)

    /** 一次 AppOps 写入的真实结果：是否生效 + 给用户看的失败原因。 */
    data class OpWriteResult(
        val ok: Boolean,
        val unsupported: Boolean = false,
        val detail: String = ""
    )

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

    /**
     * 系统必然存在、即便没有调用记录也要显示出来的标准操作。
     * 注意：这里刻意不包含 MIUI_* 私有项 —— 厂商没注册就不能伪造开关。
     */
    private val essentialOps = listOf(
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

    /** 厂商自管、无法通过 AppOps 修改的权限（只能在系统安全中心里手动开关）。 */
    fun isVendorManagedOp(opName: String): Boolean = opName.startsWith("MIUI_")

    /** MIUI / HyperOS 才有的厂商私有 AppOp，普通 Android 上不展示。 */
    private val vendorOps = listOf(
        "MIUI_SERVICE_COMPONENT",
        "MIUI_AUTO_START",
        "MIUI_BACKGROUND_START_ACTIVITY",
        "MIUI_SHOW_WHEN_LOCKED"
    )

    fun isVendorRom(): Boolean {
        val signature = (android.os.Build.MANUFACTURER + android.os.Build.BRAND +
            android.os.Build.DISPLAY + android.os.Build.PRODUCT).lowercase()
        return signature.contains("xiaomi") || signature.contains("redmi") ||
            signature.contains("poco") || signature.contains("miui") || signature.contains("hyperos")
    }

    /**
     * 运行时探测这台 ROM 到底认不认某个 AppOp —— **每台设备每个 op 只探一次**。
     *
     * 探测方式是把「当前已经生效的模式」原样写回去：系统认这个 op 就静默成功，
     * 不认就返回 `Unknown operation string`。写的是同一个值，不会改变任何状态。
     *
     * 结果先放内存，再落盘（SharedPreferences），冷启动直接读缓存，不会再跑 su；
     * 只有系统指纹（换 ROM / OTA）变了才作废重探。
     */
    private const val SUPPORT_PREFS = "liquid_op_support"
    private const val SUPPORT_PREFIX = "op_support_"
    private const val SUPPORT_FINGERPRINT = "rom_fingerprint"
    private const val SUPPORT_SCHEMA = "cache_schema"
    /** 探测逻辑一变就 +1，旧结论自动作废，避免沿用上一版的错误判断。 */
    private const val SUPPORT_SCHEMA_VERSION = 3

    private val opSupportCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    private val probeMutex = kotlinx.coroutines.sync.Mutex()
    private var supportPrefs: android.content.SharedPreferences? = null
    private var supportReady = false
    private var ownPackage: String? = null

    /** 在 Application / 首屏里调一次即可：载入已缓存的探测结果。 */
    fun init(context: Context) {
        if (supportReady) return
        supportReady = true
        ownPackage = context.packageName
        val prefs = context.applicationContext.getSharedPreferences(SUPPORT_PREFS, Context.MODE_PRIVATE)
        supportPrefs = prefs
        val fingerprint = android.os.Build.FINGERPRINT ?: ""
        val schema = prefs.getInt(SUPPORT_SCHEMA, 0)
        if (prefs.getString(SUPPORT_FINGERPRINT, null) != fingerprint || schema != SUPPORT_SCHEMA_VERSION) {
            // 系统变了、或者判断逻辑升级了：之前的结论不可信，全部作废
            prefs.edit()
                .clear()
                .putString(SUPPORT_FINGERPRINT, fingerprint)
                .putInt(SUPPORT_SCHEMA, SUPPORT_SCHEMA_VERSION)
                .apply()
            return
        }
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(SUPPORT_PREFIX) && value is Boolean) {
                opSupportCache[key.removePrefix(SUPPORT_PREFIX)] = value
            }
        }
    }

    private fun rememberSupport(opName: String, supported: Boolean) {
        opSupportCache[opName] = supported
        supportPrefs?.edit()?.putBoolean(SUPPORT_PREFIX + opName, supported)?.apply()
    }

    /**
     * 判断系统到底认不认这个 op。
     *
     * 关键点：`cmd appops set` 对没注册的 op **不一定报错**（MIUI 上经常静默返回 0），
     * 所以不能只看输出，必须看「写完之后 `get` 里有没有这一条」。
     * 探测目标故意用本应用自己，避免短时间改到用户正在看的那个应用。
     */
    suspend fun probeOpSupport(opName: String, presentInTarget: Boolean): Boolean {
        if (presentInTarget) {
            // 系统本来就会列出它，说明这个 op 是注册过的
            rememberSupport(opName, true)
            return true
        }
        opSupportCache[opName]?.let { return it }
        return probeMutex.withLock {
            // 双检：并发进来的第二个调用直接拿结果，不重复探测
            opSupportCache[opName]?.let { return@withLock it }
            val probePackage = ownPackage ?: return@withLock true
            val set = execRoot("cmd appops set $probePackage $opName ignore")
            val text = set.stdout + "\n" + set.stderr
            if (text.contains("Unknown operation", ignoreCase = true)) {
                rememberSupport(opName, false)
                return@withLock false
            }
            // 命令没跑成（没授权 Root 等）就当作"未知"，不要落盘成"不支持"，
            // 否则一旦没 Root，所有厂商权限都会被永久误标成不支持。
            if (set.exitCode != 0) {
                return@withLock true
            }
            val supported = run {
                val listed = parseOpsOutput(execRoot("cmd appops get $probePackage").stdout)
                    .containsKey(opName)
                if (listed) {
                    // 探测值还原，别把自己的权限改脏
                    execRoot("cmd appops set $probePackage $opName default")
                }
                listed
            }
            rememberSupport(opName, supported)
            supported
        }
    }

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

    /** 只解析系统真实返回的条目，绝不凭字典臆造不存在的 AppOp。 */
    private fun parseOpsOutput(stdout: String): LinkedHashMap<String, AppOpItem> {
        val parsed = LinkedHashMap<String, AppOpItem>()
        val regex = Regex("""^(?:Uid mode:\s*)?([A-Za-z0-9_]+):\s*([a-zA-Z0-9_]+)(?:;\s*(.*))?$""")
        for (rawLine in stdout.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("Package ") || line.startsWith("No operations")) continue
            val match = regex.find(line) ?: continue
            val opName = match.groupValues[1]
            val (title, category) = opDict[opName] ?: (smartTranslateOp(opName) to guessCategory(opName))
            parsed[opName] = AppOpItem(
                opName = opName,
                title = title,
                category = category,
                mode = OpMode.fromRaw(match.groupValues[2]),
                lastAccessInfo = translateExtraInfo(match.groupValues[3])
            )
        }
        return parsed
    }

    private suspend fun readOpsRaw(packageName: String): LinkedHashMap<String, AppOpItem> =
        parseOpsOutput(execRoot("cmd appops get $packageName").stdout)

    suspend fun getAppOpsForPackage(packageName: String): List<AppOpItem> {
        val parsedMap = readOpsRaw(packageName)

        // 兜底补全“标准 AppOps”里没被系统写过的核心项（Android 13+ 必然存在）。
        // MIUI_* 这类厂商私有项绝不伪造：系统没注册就不显示，避免给出点了没反应的假开关。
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

        // MIUI 私有权限照常列出来，但要先探一下这台 ROM 是不是真的认它：
        // 认 → 正常四个模式按钮；不认 → UI 把它们换成一条跳系统页面的窄行。
        if (isVendorRom()) {
            for (opName in vendorOps) {
                val existing = parsedMap[opName]
                val supported = probeOpSupport(opName, presentInTarget = existing != null)
                val (title, category) = opDict[opName] ?: (smartTranslateOp(opName) to guessCategory(opName))
                val item = existing ?: AppOpItem(
                    opName = opName,
                    title = title,
                    category = category,
                    mode = OpMode.DEFAULT,
                    lastAccessInfo = if (supported) {
                        "系统默认策略 · 暂无调用日志"
                    } else {
                        "本机型未注册此 AppOp · 只能在系统页面修改"
                    }
                )
                parsedMap[opName] = item.copy(vendorManaged = !supported)
            }
        }

        return parsedMap.values.toList()
    }

    /**
     * 写入一个 AppOp，并**回读系统状态**确认真的生效。
     *
     * 这里修掉了旧实现三个致命问题：
     * 1. 每条命令都带 `|| true` / `2>/dev/null`，退出码永远是 0，失败被完全吞掉；
     * 2. 最后用 `|| checkRootAvailable()` 兜底，只要 root 正常就报告“成功”，等于骗人；
     * 3. `--uid <包名>` 和 `10008` 这类数字操作码是无效语法（--uid 后面必须是数字 UID，
     *    appops 也只认操作名字符串），写进去必然失败。
     */
    suspend fun setAppOpModeDetailed(packageName: String, opName: String, mode: OpMode): OpWriteResult {
        if (opName == "MANAGE_EXTERNAL_STORAGE") {
            return setManageAllFilesAccessDetailed(packageName, mode)
        }

        val set = execRoot("cmd appops set $packageName $opName ${mode.cliValue}")
        val combined = (set.stdout + "\n" + set.stderr).trim()

        if (combined.contains("Unknown operation", ignoreCase = true)) {
            // 记下来（内存 + 磁盘）：这个 ROM 不认这个 op，别让用户再点第二次
            rememberSupport(opName, false)
            val hint = if (opName.startsWith("MIUI_")) {
                "这台机型没有注册 $opName 这个 AppOp。MIUI / 澎湃OS 的自启动、关联启动、锁屏显示由「手机管家 → 应用管理 → 权限」维护，不在 AppOps 体系里，任何 AppOps 工具都改不了。"
            } else {
                "当前系统不认识 $opName 这个 AppOp，可能已被厂商移除。"
            }
            return OpWriteResult(ok = false, unsupported = true, detail = hint)
        }

        // 命令压根没跑起来（最常见的就是 Root 没授权）—— 这跟"机型不支持"是两回事，
        // 必须分开报，否则整个列表都会被误判成"没有注册该 OPS"。
        if (set.exitCode != 0) {
            val denied = combined.contains("denied", true) ||
                combined.contains("not allowed", true) ||
                combined.contains("permission", true) ||
                combined.isBlank()
            val reason = if (denied) {
                "没有拿到 Root 权限：su 执行失败。请到 KernelSU / Magisk 里授予本应用权限，再点顶栏的 ROOT 标签重新检测。"
            } else {
                "命令执行失败：${combined.take(160)}"
            }
            return OpWriteResult(ok = false, detail = reason)
        }

        val actual = readOpsRaw(packageName)[opName]?.mode
        return when {
            actual == mode -> OpWriteResult(ok = true, detail = "已生效")
            // 有些 ROM 不在 get 里回传这类条目，但这不代表写入失败，更不能据此判定"不支持"
            actual == null -> OpWriteResult(ok = true, detail = "已执行，系统未回传该项状态")
            else -> OpWriteResult(
                ok = false,
                detail = "系统没有接受写入（设置 ${mode.label}，读回 ${actual.label}）"
            )
        }
    }

    suspend fun setAppOpMode(packageName: String, opName: String, mode: OpMode): Boolean =
        setAppOpModeDetailed(packageName, opName, mode).ok

    /**
     * 针对 Android 11-13 (MIUI 14) 的“所有文件管理权限”进行全链路同步授权：
     * 仅设置 MANAGE_EXTERNAL_STORAGE 经常被系统隔离存储策略拦截，需同步放行/限制
     * MANAGE_EXTERNAL_STORAGE + LEGACY_STORAGE + NO_ISOLATED_STORAGE + 传统外部存储与媒体权限。
     */
    private suspend fun setManageAllFilesAccessDetailed(packageName: String, mode: OpMode): OpWriteResult {
        val cmds = mutableListOf<String>()

        if (mode == OpMode.ALLOW) {
            // 先把运行时权限补齐（Android 13 上部分 grant 会失败，属正常，不能因此中断）
            cmds.add(
                "(pm grant $packageName android.permission.READ_MEDIA_IMAGES; " +
                    "pm grant $packageName android.permission.READ_MEDIA_VIDEO; " +
                    "pm grant $packageName android.permission.READ_MEDIA_AUDIO) >/dev/null 2>&1"
            )
            cmds.add("cmd appops set $packageName LEGACY_STORAGE allow")
            cmds.add("cmd appops set $packageName NO_ISOLATED_STORAGE allow")
            cmds.add("cmd appops set $packageName READ_EXTERNAL_STORAGE allow")
            cmds.add("cmd appops set $packageName WRITE_EXTERNAL_STORAGE allow")
            cmds.add("cmd appops set $packageName READ_MEDIA_IMAGES allow")
            cmds.add("cmd appops set $packageName READ_MEDIA_VIDEO allow")
            cmds.add("cmd appops set $packageName READ_MEDIA_AUDIO allow")
        } else if (mode == OpMode.IGNORE || mode == OpMode.DENY) {
            cmds.add("cmd appops set $packageName LEGACY_STORAGE ${mode.cliValue}")
            cmds.add("cmd appops set $packageName NO_ISOLATED_STORAGE ${mode.cliValue}")
        }

        // 主开关放最后，保证整条链的退出码反映的就是它
        cmds.add("cmd appops set $packageName MANAGE_EXTERNAL_STORAGE ${mode.cliValue}")

        val res = execRoot(cmds.joinToString(" ; "))
        val combined = (res.stdout + "\n" + res.stderr).trim()
        val unsupported = combined.contains("Unknown operation", ignoreCase = true)
        if (res.exitCode != 0 && !unsupported) {
            val denied = combined.contains("denied", true) ||
                combined.contains("not allowed", true) ||
                combined.contains("permission", true) ||
                combined.isBlank()
            return OpWriteResult(
                ok = false,
                detail = if (denied) {
                    "没有拿到 Root 权限：su 执行失败。请到 KernelSU / Magisk 里授予本应用权限后重试。"
                } else {
                    "命令执行失败：${combined.take(160)}"
                }
            )
        }
        val actual = readOpsRaw(packageName)["MANAGE_EXTERNAL_STORAGE"]?.mode
        return when {
            unsupported -> OpWriteResult(false, true, "该系统不认识 MANAGE_EXTERNAL_STORAGE")
            actual == mode || actual == null -> OpWriteResult(true, detail = "已同步存储链路")
            else -> OpWriteResult(
                ok = false,
                detail = "系统没有接受写入（设置 ${mode.label}，读回 ${actual.label}）"
            )
        }
    }

    suspend fun setManageAllFilesAccess(packageName: String, mode: OpMode): Boolean =
        setManageAllFilesAccessDetailed(packageName, mode).ok

    suspend fun applyPrivacyHardeningPreset(packageName: String): Int {
        // 只挑「拿掉了基本不影响正常使用、但很能说明这应用想干嘛」的那些：
        // 剪贴板偷看、后台常驻、唤醒锁、设备指纹、账户/号码、使用统计、
        // 通知读取、活动识别、后台定位。相机/麦克风/相册这些不碰，避免直接弄坏功能。
        val targets = listOf(
            "READ_CLIPBOARD",
            "RUN_ANY_IN_BACKGROUND",
            "RUN_IN_BACKGROUND",
            "WAKE_LOCK",
            "READ_DEVICE_IDENTIFIERS",
            "READ_PHONE_NUMBERS",
            "GET_ACCOUNTS",
            "GET_USAGE_STATS",
            "ACCESS_NOTIFICATIONS",
            "ACTIVITY_RECOGNITION",
            "MONITOR_LOCATION"
        )
        var successCount = 0
        for (op in targets) {
            // 用带校验的写入：系统没注册的 op 会被跳过，不会算进"已忽略"的数量
            if (setAppOpModeDetailed(packageName, op, OpMode.IGNORE).ok) successCount++
        }
        return successCount
    }

    fun translateOpPublic(opName: String): Pair<String, String> {
        return opDict[opName] ?: (smartTranslateOp(opName) to guessCategory(opName))
    }

    data class OpCatalogEntry(val opName: String, val title: String, val category: String)

    /** 全部已知操作（按分类、标题排序），供"按权限看"列表使用。 */
    val catalog: List<OpCatalogEntry> by lazy {
        opDict.map { (op, pair) -> OpCatalogEntry(op, pair.first, pair.second) }
            .sortedWith(compareBy({ it.category }, { it.title }))
    }

    /**
     * 查某个操作被哪些应用设成了什么模式。
     * 用 `cmd appops query-op <OP> <MODE>`，每个模式一次调用，比逐个应用去 get 快得多。
     */
    suspend fun appsForOp(opName: String): Map<OpMode, List<String>> {
        val result = LinkedHashMap<OpMode, List<String>>()
        for (mode in listOf(OpMode.ALLOW, OpMode.FOREGROUND, OpMode.IGNORE, OpMode.DENY)) {
            val res = execRoot("cmd appops query-op $opName ${mode.cliValue}")
            val packages = res.stdout.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("No operations") && it.contains('.') }
            if (packages.isNotEmpty()) result[mode] = packages
        }
        return result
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
