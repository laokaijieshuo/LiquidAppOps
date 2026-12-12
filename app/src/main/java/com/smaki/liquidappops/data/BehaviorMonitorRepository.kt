package com.smaki.liquidappops.data

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import com.smaki.liquidappops.model.AppInfoItem
import com.smaki.liquidappops.model.AppOffenderStat
import com.smaki.liquidappops.model.BehaviorEvent
import com.smaki.liquidappops.model.MonitorEventType
import com.smaki.liquidappops.model.NetworkSocketRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object BehaviorMonitorRepository {

    private const val PREF_NAME = "liquid_monitor_prefs"
    private const val KEY_BG_MONITOR_ENABLED = "bg_monitor_enabled"
    private const val KEY_SCAN_INTERVAL_SEC = "scan_interval_sec"
    private const val LOG_FILE_NAME = "behavior_audit_log.jsonl"
    private const val MAX_PERSISTED_EVENTS = 1500

    private val _eventsFlow = MutableStateFlow<List<BehaviorEvent>>(emptyList())
    val eventsFlow: StateFlow<List<BehaviorEvent>> = _eventsFlow.asStateFlow()

    private val _networkFlow = MutableStateFlow<List<NetworkSocketRecord>>(emptyList())
    val networkFlow: StateFlow<List<NetworkSocketRecord>> = _networkFlow.asStateFlow()

    private val _isScanningFlow = MutableStateFlow(false)
    val isScanningFlow: StateFlow<Boolean> = _isScanningFlow.asStateFlow()

    private val _lastScanTimeFlow = MutableStateFlow(0L)
    val lastScanTimeFlow: StateFlow<Long> = _lastScanTimeFlow.asStateFlow()

    // 去重指纹集合（packageName|opName|eventType|bucketTimestamp）
    private val seenFingerprints = LinkedHashSet<String>()
    private var initializedFromDisk = false

    fun isBackgroundMonitorEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BG_MONITOR_ENABLED, false)
    }

    fun setBackgroundMonitorEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BG_MONITOR_ENABLED, enabled)
            .apply()
    }

    fun getScanIntervalSeconds(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_SCAN_INTERVAL_SEC, 10)
            .coerceIn(5, 60)
    }

    fun setScanIntervalSeconds(context: Context, seconds: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SCAN_INTERVAL_SEC, seconds.coerceIn(5, 60))
            .apply()
    }

    suspend fun ensureLoadedFromDisk(context: Context) {
        if (initializedFromDisk) return
        withContext(Dispatchers.IO) {
            if (initializedFromDisk) return@withContext
            val file = File(context.filesDir, LOG_FILE_NAME)
            if (file.exists()) {
                val loaded = mutableListOf<BehaviorEvent>()
                file.forEachLine { line ->
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty()) {
                        parseEventJson(trimmed)?.let { ev ->
                            loaded.add(ev)
                            seenFingerprints.add(buildFingerprint(ev))
                        }
                    }
                }
                val sorted = loaded.sortedByDescending { it.timestampMs }.take(MAX_PERSISTED_EVENTS)
                _eventsFlow.value = sorted
            }
            initializedFromDisk = true
        }
    }

    suspend fun clearPersistedLogs(context: Context) = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, LOG_FILE_NAME)
        if (file.exists()) file.delete()
        seenFingerprints.clear()
        _eventsFlow.value = emptyList()
    }

    suspend fun exportCsvToUri(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val list = _eventsFlow.value
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { out ->
            out.write("\uFEFF时间,应用名称,包名,UID,事件类型,前后台状态,权限标识,权限名称,分类,详情\n")
            for (ev in list) {
                val timeStr = sdf.format(Date(ev.timestampMs))
                val bgStr = if (ev.isBackground) "后台偷跑" else "前台访问"
                val row = listOf(
                    timeStr,
                    ev.appName,
                    ev.packageName,
                    ev.uid.toString(),
                    ev.eventType.label,
                    bgStr,
                    ev.opName,
                    ev.title,
                    ev.category,
                    ev.detail
                ).joinToString(",") { cell ->
                    "\"${cell.replace("\"", "\"\"")}\""
                }
                out.write("$row\n")
            }
        }
        list.size
    }

    /**
     * 核心四源融合探针：
     * 1. dumpsys appops 全量解析所有第三方应用最近 time=+... ago / rejectTime=+... ago
     * 2. dumpsys activity top / processes 实时判定当前前台应用与活跃后台进程
     * 3. /proc/net/tcp & /proc/net/tcp6 扫描各 UID 活跃网络连接并转换 IPv4/IPv6 地址
     * 4. 增量去重并持久化到本地 JSONL 审计库
     */
    suspend fun runFullProbeScan(
        context: Context,
        installedApps: List<AppInfoItem>,
        includeNetworkProbe: Boolean = true
    ): Int = withContext(Dispatchers.IO) {
        ensureLoadedFromDisk(context)
        if (_isScanningFlow.value) return@withContext 0
        _isScanningFlow.value = true

        try {
            val nowMs = System.currentTimeMillis()
            val appByPkg = installedApps.associateBy { it.packageName }
            val appByUid = installedApps.groupBy { it.uid }

            // 1. 探测当前前台包名集合
            val foregroundPkgs = detectForegroundPackages()

            // 2. 一次性执行 dumpsys appops（全量抓取，同时兼容 Uid 块与 Package 块格式）
            val appOpsDump = RootAppOpsRepository.execRoot("dumpsys appops").stdout
            val newlyDetected = parseDumpsysAppOps(appOpsDump, nowMs, appByPkg, appByUid, foregroundPkgs)

            // 3. 网络连接探针 (/proc/net/tcp & tcp6)
            if (includeNetworkProbe) {
                val sockets = probeActiveNetworkSockets(appByUid)
                _networkFlow.value = sockets

                // 过滤掉本机回环代理 (127.0.0.1 / ::1)，仅将真实外部联网事件记入行为时间线
                val bucket2Min = nowMs / 120_000L
                val groupedByPkg = sockets
                    .filter {
                        it.packageName.isNotBlank() &&
                            it.remotePort != 0 &&
                            !it.remoteAddress.startsWith("127.") &&
                            it.remoteAddress != "::1"
                    }
                    .groupBy { it.packageName }

                for ((pkg, connList) in groupedByPkg) {
                    val app = appByPkg[pkg] ?: continue
                    if (app.isSystemApp) continue
                    val isBg = !foregroundPkgs.contains(pkg)
                    val sampleTargets = connList.take(2).joinToString(", ") { "${it.remoteAddress}:${it.remotePort}" }
                    val ev = BehaviorEvent(
                        id = "net_${pkg}_$bucket2Min",
                        timestampMs = nowMs,
                        relativeTimeText = "刚刚",
                        packageName = pkg,
                        appName = app.appName,
                        uid = app.uid,
                        eventType = MonitorEventType.NETWORK,
                        opName = "NET_SOCKET_ACTIVE",
                        title = "活跃网络连接 (${connList.size} 条)",
                        category = "网络连接探针",
                        isBackground = isBg,
                        detail = "目标: $sampleTargets"
                    )
                    newlyDetected.add(ev)
                }
            }

            // 4. 去重合并并落盘（严格保证 id 唯一，防止 LazyColumn 重复 Key 崩溃）
            var addedCount = 0
            val existingIds = _eventsFlow.value.mapTo(HashSet()) { it.id }
            val merged = _eventsFlow.value.toMutableList()
            val newLines = mutableListOf<String>()

            for (ev in newlyDetected) {
                val fp = buildFingerprint(ev)
                if (!seenFingerprints.contains(fp) && !existingIds.contains(ev.id)) {
                    seenFingerprints.add(fp)
                    existingIds.add(ev.id)
                    merged.add(ev)
                    newLines.add(toJsonLine(ev))
                    addedCount++
                }
            }

            if (addedCount > 0) {
                val sortedTrimmed = merged
                    .distinctBy { it.id }
                    .sortedByDescending { it.timestampMs }
                    .take(MAX_PERSISTED_EVENTS)
                _eventsFlow.value = sortedTrimmed
                appendJsonLines(context, newLines)
            } else {
                // 刷新现有条目的相对时间展示
                _eventsFlow.value = _eventsFlow.value
                    .distinctBy { it.id }
                    .map {
                        it.copy(relativeTimeText = formatRelativeTime(nowMs - it.timestampMs))
                    }
            }

            _lastScanTimeFlow.value = nowMs
            addedCount
        } catch (t: Throwable) {
            t.printStackTrace()
            0
        } finally {
            _isScanningFlow.value = false
        }
    }

    fun computeOffenderRanking(events: List<BehaviorEvent>): List<AppOffenderStat> {
        if (events.isEmpty()) return emptyList()
        val nowMs = System.currentTimeMillis()
        return events.groupBy { it.packageName }
            .map { (pkg, list) ->
                val first = list.first()
                val bgCount = list.count { it.isBackground }
                val rejCount = list.count { it.eventType == MonitorEventType.REJECT }
                val netCount = list.count { it.eventType == MonitorEventType.NETWORK }
                val latestTs = list.maxOf { it.timestampMs }
                val topOps = list
                    .filter { it.eventType != MonitorEventType.NETWORK }
                    .groupingBy { it.title }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(3)
                    .map { "${it.key}×${it.value}" }

                AppOffenderStat(
                    packageName = pkg,
                    appName = first.appName,
                    uid = first.uid,
                    totalCount = list.size,
                    backgroundCount = bgCount,
                    rejectCount = rejCount,
                    networkCount = netCount,
                    latestTimestampMs = latestTs,
                    latestRelativeText = formatRelativeTime(nowMs - latestTs),
                    topOps = topOps
                )
            }
            .sortedWith(
                compareByDescending<AppOffenderStat> { it.backgroundCount }
                    .thenByDescending { it.totalCount }
            )
    }

    private suspend fun detectForegroundPackages(): Set<String> {
        val result = HashSet<String>()
        val res = RootAppOpsRepository.execRoot(
            "dumpsys activity activities | grep -E 'ResumedActivity|topResumedActivity' || true"
        ).stdout
        val pkgRegex = Regex("""([a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)/""")
        for (line in res.lines()) {
            val m = pkgRegex.find(line)
            if (m != null) {
                result.add(m.groupValues[1])
            }
        }
        return result
    }

    private fun parseDumpsysAppOps(
        dumpOutput: String,
        nowMs: Long,
        appByPkg: Map<String, AppInfoItem>,
        appByUid: Map<Int, List<AppInfoItem>>,
        foregroundPkgs: Set<String>
    ): MutableList<BehaviorEvent> {
        val events = mutableListOf<BehaviorEvent>()
        var currentPkg: String? = null
        var currentUid = -1
        var currentOp: String? = null

        val pkgHeaderRegex = Regex("""^\s*Package\s+([a-zA-Z0-9_.]+):""")
        val uidHeaderRegex = Regex("""^\s*Uid\s+(u0a\d+|\d+):""")
        // 兼容 "OP_NAME (mode):" 以及 "OP_NAME: mode; time=+... ago" 两种格式
        val opLineRegex = Regex("""^\s*([A-Z0-9_]{3,})(?:\s*\([^)]+\))?:""")
        val accessRegex = Regex("""Access:\s*\[([^\]]+)\]\s*.*?\(\+(\S+)\s+ago\)""")
        val rejectRegex = Regex("""Reject:\s*\[([^\]]+)\]\s*.*?\(\+(\S+)\s+ago\)""")
        val inlineTimeRegex = Regex("""time=\+(\S+)\s+ago""")
        val inlineRejectRegex = Regex("""rejectTime=\+(\S+)\s+ago""")

        for (rawLine in dumpOutput.lines()) {
            val uidMatch = uidHeaderRegex.find(rawLine)
            if (uidMatch != null) {
                val rawUid = uidMatch.groupValues[1]
                currentUid = if (rawUid.startsWith("u0a")) {
                    10000 + (rawUid.removePrefix("u0a").toIntOrNull() ?: 0)
                } else {
                    rawUid.toIntOrNull() ?: -1
                }
                currentPkg = null
                currentOp = null
                continue
            }

            val pkgMatch = pkgHeaderRegex.find(rawLine)
            if (pkgMatch != null) {
                currentPkg = pkgMatch.groupValues[1]
                currentOp = null
                continue
            }

            // 如果当前在 Uid 块内但尚未进入 Package 子块，根据 UID 反查第三方主应用
            val resolvedApp: AppInfoItem? = if (currentPkg != null) {
                appByPkg[currentPkg]
            } else if (currentUid >= 10000) {
                val candidates = appByUid[currentUid]
                candidates?.firstOrNull { !it.isSystemApp } ?: candidates?.firstOrNull()
            } else {
                null
            }

            val app = resolvedApp ?: continue
            val pkg = app.packageName
            if (app.isSystemApp) continue

            val opMatch = opLineRegex.find(rawLine)
            if (opMatch != null) {
                currentOp = opMatch.groupValues[1]
                val tMatch = inlineTimeRegex.find(rawLine)
                if (tMatch != null) {
                    val agoMs = parseDurationStringToMs(tMatch.groupValues[1])
                    if (agoMs in 0..86_400_000L) {
                        val ts = nowMs - agoMs
                        val op = currentOp!!
                        val (title, cat) = RootAppOpsRepository.translateOpPublic(op)
                        val isBg = !foregroundPkgs.contains(pkg)
                        events.add(
                            BehaviorEvent(
                                id = "acc_${pkg}_${op}_${ts / 15000}",
                                timestampMs = ts,
                                relativeTimeText = formatRelativeTime(agoMs),
                                packageName = pkg,
                                appName = app.appName,
                                uid = if (currentUid > 0) currentUid else app.uid,
                                eventType = MonitorEventType.ACCESS,
                                opName = op,
                                title = title,
                                category = cat,
                                isBackground = isBg,
                                detail = if (isBg) "后台触发权限调用" else "前台使用期间调用"
                            )
                        )
                    }
                }
                val rMatch = inlineRejectRegex.find(rawLine)
                if (rMatch != null) {
                    val agoMs = parseDurationStringToMs(rMatch.groupValues[1])
                    if (agoMs in 0..86_400_000L) {
                        val ts = nowMs - agoMs
                        val op = currentOp!!
                        val (title, cat) = RootAppOpsRepository.translateOpPublic(op)
                        val isBg = !foregroundPkgs.contains(pkg)
                        events.add(
                            BehaviorEvent(
                                id = "rej_${pkg}_${op}_${ts / 15000}",
                                timestampMs = ts,
                                relativeTimeText = formatRelativeTime(agoMs),
                                packageName = pkg,
                                appName = app.appName,
                                uid = if (currentUid > 0) currentUid else app.uid,
                                eventType = MonitorEventType.REJECT,
                                opName = op,
                                title = title,
                                category = cat,
                                isBackground = isBg,
                                detail = "已被 AppOps 策略静默拦截"
                            )
                        )
                    }
                }
                continue
            }

            val op = currentOp ?: continue
            val accMatch = accessRegex.find(rawLine)
            if (accMatch != null) {
                val stateTag = accMatch.groupValues[1]
                val agoStr = accMatch.groupValues[2]
                val agoMs = parseDurationStringToMs(agoStr)
                if (agoMs in 0..86_400_000L) {
                    val ts = nowMs - agoMs
                    val (title, cat) = RootAppOpsRepository.translateOpPublic(op)
                    val isBgState = stateTag.contains("bg", ignoreCase = true) ||
                        stateTag.contains("cached", ignoreCase = true) ||
                        stateTag.contains("fgs", ignoreCase = true) ||
                        !foregroundPkgs.contains(pkg)
                    events.add(
                        BehaviorEvent(
                            id = "acc_${pkg}_${op}_${ts / 15000}",
                            timestampMs = ts,
                            relativeTimeText = formatRelativeTime(agoMs),
                            packageName = pkg,
                            appName = app.appName,
                            uid = if (currentUid > 0) currentUid else app.uid,
                            eventType = MonitorEventType.ACCESS,
                            opName = op,
                            title = title,
                            category = cat,
                            isBackground = isBgState,
                            detail = "进程状态: $stateTag"
                        )
                    )
                }
                continue
            }

            val rejMatch = rejectRegex.find(rawLine)
            if (rejMatch != null) {
                val stateTag = rejMatch.groupValues[1]
                val agoStr = rejMatch.groupValues[2]
                val agoMs = parseDurationStringToMs(agoStr)
                if (agoMs in 0..86_400_000L) {
                    val ts = nowMs - agoMs
                    val (title, cat) = RootAppOpsRepository.translateOpPublic(op)
                    val isBgState = stateTag.contains("bg", ignoreCase = true) || !foregroundPkgs.contains(pkg)
                    events.add(
                        BehaviorEvent(
                            id = "rej_${pkg}_${op}_${ts / 15000}",
                            timestampMs = ts,
                            relativeTimeText = formatRelativeTime(agoMs),
                            packageName = pkg,
                            appName = app.appName,
                            uid = if (currentUid > 0) currentUid else app.uid,
                            eventType = MonitorEventType.REJECT,
                            opName = op,
                            title = title,
                            category = cat,
                            isBackground = isBgState,
                            detail = "已拦截 ($stateTag)"
                        )
                    )
                }
            }
        }
        return events
    }

    private suspend fun probeActiveNetworkSockets(
        appByUid: Map<Int, List<AppInfoItem>>
    ): List<NetworkSocketRecord> {
        val raw = RootAppOpsRepository.execRoot("cat /proc/net/tcp /proc/net/tcp6 2>/dev/null || true").stdout
        val records = mutableListOf<NetworkSocketRecord>()
        val seenKeys = HashSet<String>()

        for (line in raw.lines()) {
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size < 8 || parts[0] == "sl") continue
            val localHex = parts[1]
            val remHex = parts[2]
            val stateHex = parts[3]
            val uid = parts[7].toIntOrNull() ?: continue
            if (uid < 10000) continue

            // 01 = ESTABLISHED, 02 = SYN_SENT
            if (stateHex != "01" && stateHex != "02") continue

            val appsForUid = appByUid[uid] ?: continue
            val primaryApp = appsForUid.firstOrNull { !it.isSystemApp } ?: appsForUid.first()
            val (localIp, localPort) = decodeHexSocketAddr(localHex)
            val (remIp, remPort) = decodeHexSocketAddr(remHex)
            if (remPort == 0 || remIp == "0.0.0.0" || remIp == "::") continue

            val dedupKey = "$uid|$remIp|$remPort"
            if (!seenKeys.add(dedupKey)) continue

            records.add(
                NetworkSocketRecord(
                    uid = uid,
                    packageName = primaryApp.packageName,
                    appName = primaryApp.appName,
                    protocol = if (localHex.length > 16) "TCP6" else "TCP",
                    localAddress = "$localIp:$localPort",
                    remoteAddress = remIp,
                    remotePort = remPort,
                    stateLabel = if (stateHex == "01") "已建立连接" else "正在握手"
                )
            )
        }
        return records.sortedBy { it.appName.lowercase() }
    }

    private fun decodeHexSocketAddr(hexPair: String): Pair<String, Int> {
        val idx = hexPair.indexOf(':')
        if (idx <= 0) return "0.0.0.0" to 0
        val ipHex = hexPair.substring(0, idx)
        val portHex = hexPair.substring(idx + 1)
        val port = portHex.toIntOrNull(16) ?: 0

        if (ipHex.length == 8) {
            // Little-endian 32-bit IPv4
            val b1 = ipHex.substring(6, 8).toIntOrNull(16) ?: 0
            val b2 = ipHex.substring(4, 6).toIntOrNull(16) ?: 0
            val b3 = ipHex.substring(2, 4).toIntOrNull(16) ?: 0
            val b4 = ipHex.substring(0, 2).toIntOrNull(16) ?: 0
            return "$b1.$b2.$b3.$b4" to port
        } else if (ipHex.length == 32) {
            // IPv4-mapped IPv6 (::ffff:a.b.c.d)
            if (ipHex.startsWith("0000000000000000FFFF0000", ignoreCase = true)) {
                val v4Hex = ipHex.substring(24, 32)
                val b1 = v4Hex.substring(6, 8).toIntOrNull(16) ?: 0
                val b2 = v4Hex.substring(4, 6).toIntOrNull(16) ?: 0
                val b3 = v4Hex.substring(2, 4).toIntOrNull(16) ?: 0
                val b4 = v4Hex.substring(0, 2).toIntOrNull(16) ?: 0
                return "$b1.$b2.$b3.$b4" to port
            }
            return "IPv6(${ipHex.take(8)}…)" to port
        }
        return ipHex to port
    }

    /**
     * 解析 Android AppOps 时间偏移字符串，如: 12s340ms, 4m12s, 2h15m, 1d3h
     */
    private fun parseDurationStringToMs(raw: String): Long {
        var totalMs = 0L
        val tokenRegex = Regex("""(\d+)(d|h|m|s|ms)""")
        var matchedAny = false
        for (m in tokenRegex.findAll(raw)) {
            matchedAny = true
            val v = m.groupValues[1].toLongOrNull() ?: 0L
            when (m.groupValues[2]) {
                "d" -> totalMs += v * 86_400_000L
                "h" -> totalMs += v * 3_600_000L
                "m" -> totalMs += v * 60_000L
                "s" -> totalMs += v * 1_000L
                "ms" -> totalMs += v
            }
        }
        return if (matchedAny) totalMs else -1L
    }

    fun formatRelativeTime(diffMsInput: Long): String {
        val diffMs = abs(diffMsInput)
        return when {
            diffMs < 15_000L -> "刚刚"
            diffMs < 60_000L -> "${diffMs / 1000} 秒前"
            diffMs < 3_600_000L -> "${diffMs / 60_000} 分钟前"
            diffMs < 86_400_000L -> "${diffMs / 3_600_000} 小时前"
            else -> "${diffMs / 86_400_000} 天前"
        }
    }

    private fun buildFingerprint(ev: BehaviorEvent): String {
        // 15 秒时间桶去重，既保留多次连续调用，又不因轮询重复刷屏
        val bucket = ev.timestampMs / 15_000L
        return "${ev.packageName}|${ev.opName}|${ev.eventType.name}|$bucket"
    }

    private fun toJsonLine(ev: BehaviorEvent): String {
        val obj = JSONObject()
        obj.put("id", ev.id)
        obj.put("ts", ev.timestampMs)
        obj.put("pkg", ev.packageName)
        obj.put("app", ev.appName)
        obj.put("uid", ev.uid)
        obj.put("type", ev.eventType.name)
        obj.put("op", ev.opName)
        obj.put("title", ev.title)
        obj.put("cat", ev.category)
        obj.put("bg", ev.isBackground)
        obj.put("detail", ev.detail)
        return obj.toString()
    }

    private fun parseEventJson(line: String): BehaviorEvent? {
        return try {
            val obj = JSONObject(line)
            val ts = obj.getLong("ts")
            val typeStr = obj.optString("type", MonitorEventType.ACCESS.name)
            val type = MonitorEventType.entries.find { it.name == typeStr } ?: MonitorEventType.ACCESS
            BehaviorEvent(
                id = obj.optString("id", "ev_$ts"),
                timestampMs = ts,
                relativeTimeText = formatRelativeTime(System.currentTimeMillis() - ts),
                packageName = obj.getString("pkg"),
                appName = obj.optString("app", obj.getString("pkg")),
                uid = obj.optInt("uid", 0),
                eventType = type,
                opName = obj.optString("op", ""),
                title = obj.optString("title", ""),
                category = obj.optString("cat", "其他"),
                isBackground = obj.optBoolean("bg", false),
                detail = obj.optString("detail", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun appendJsonLines(context: Context, lines: List<String>) {
        if (lines.isEmpty()) return
        try {
            val file = File(context.filesDir, LOG_FILE_NAME)
            file.appendText(lines.joinToString("\n", postfix = "\n"), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }
}
