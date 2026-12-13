package com.smaki.liquidappops.ui.monitor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.smaki.liquidappops.data.BehaviorMonitorRepository
import com.smaki.liquidappops.model.AppInfoItem
import com.smaki.liquidappops.model.AppOffenderStat
import com.smaki.liquidappops.model.BehaviorEvent
import com.smaki.liquidappops.model.MonitorEventType
import com.smaki.liquidappops.model.NetworkSocketRecord
import com.smaki.liquidappops.service.BehaviorMonitorService
import com.smaki.liquidappops.ui.theme.LiquidGlassCard
import com.smaki.liquidappops.ui.theme.LiquidPalette
import com.smaki.liquidappops.ui.theme.liquidPress
import com.smaki.liquidappops.ui.theme.staggeredReveal
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BehaviorMonitorScrollContent(
    bgHazeState: HazeState,
    statusBarPad: Dp,
    navBarPad: Dp,
    blurRadiusDp: Dp,
    subTab: Int,
    onlyBackground: Boolean,
    onlyRejected: Boolean,
    hideLocalLoopback: Boolean,
    onJumpToApp: (String) -> Unit
) {
    val events by BehaviorMonitorRepository.eventsFlow.collectAsState()
    val sockets by BehaviorMonitorRepository.networkFlow.collectAsState()
    val isScanning by BehaviorMonitorRepository.isScanningFlow.collectAsState()
    val lastScanTs by BehaviorMonitorRepository.lastScanTimeFlow.collectAsState()

    val timelineListState = rememberLazyListState()
    val rankListState = rememberLazyListState()
    val socketListState = rememberLazyListState()

    // 每次探针扫描完成后自动将当前列表平滑滚动置顶
    LaunchedEffect(lastScanTs) {
        if (lastScanTs > 0L) {
            when (subTab) {
                0 -> if (timelineListState.firstVisibleItemIndex > 0 || timelineListState.firstVisibleItemScrollOffset > 0) {
                    timelineListState.animateScrollToItem(0)
                }
                1 -> if (rankListState.firstVisibleItemIndex > 0 || rankListState.firstVisibleItemScrollOffset > 0) {
                    rankListState.animateScrollToItem(0)
                }
                2 -> if (socketListState.firstVisibleItemIndex > 0 || socketListState.firstVisibleItemScrollOffset > 0) {
                    socketListState.animateScrollToItem(0)
                }
            }
        }
    }

    val filteredEvents = remember(events, onlyBackground, onlyRejected) {
        events.filter { ev ->
            (!onlyBackground || ev.isBackground) &&
                (!onlyRejected || ev.eventType == MonitorEventType.REJECT)
        }
    }

    val offenderRanking = remember(events) {
        BehaviorMonitorRepository.computeOffenderRanking(events)
    }

    val visibleSockets = remember(sockets, hideLocalLoopback) {
        if (hideLocalLoopback) {
            sockets.filter { !it.remoteAddress.startsWith("127.") && it.remoteAddress != "::1" }
        } else {
            sockets
        }
    }

    val topOffset = if (subTab == 1) statusBarPad + 206.dp else statusBarPad + 242.dp

    when (subTab) {
        0 -> {
            if (filteredEvents.isEmpty() && !isScanning) {
                EmptyMonitorPlaceholder(
                    hazeState = bgHazeState,
                    blurRadiusDp = blurRadiusDp,
                    message = "暂无符合条件的行为记录，点击右上角刷新按钮立即执行全局探针扫描"
                )
            } else {
                LazyColumn(
                    state = timelineListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = topOffset,
                        bottom = navBarPad + 94.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(filteredEvents, key = { _, ev -> ev.id }) { index, ev ->
                        TimelineEventGlassCard(
                            hazeState = bgHazeState,
                            blurRadiusDp = blurRadiusDp,
                            event = ev,
                            revealIndex = index,
                            onClick = { onJumpToApp(ev.packageName) }
                        )
                    }
                }
            }
        }

        1 -> {
            if (offenderRanking.isEmpty()) {
                EmptyMonitorPlaceholder(
                    hazeState = bgHazeState,
                    blurRadiusDp = blurRadiusDp,
                    message = "暂无应用行为排行数据，请先执行一次全局探针扫描"
                )
            } else {
                LazyColumn(
                    state = rankListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = topOffset,
                        bottom = navBarPad + 94.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(offenderRanking, key = { _, item -> item.packageName }) { idx, stat ->
                        OffenderRankGlassCard(
                            hazeState = bgHazeState,
                            blurRadiusDp = blurRadiusDp,
                            rank = idx + 1,
                            revealIndex = idx,
                            stat = stat,
                            onClick = { onJumpToApp(stat.packageName) }
                        )
                    }
                }
            }
        }

        2 -> {
            if (visibleSockets.isEmpty()) {
                EmptyMonitorPlaceholder(
                    hazeState = bgHazeState,
                    blurRadiusDp = blurRadiusDp,
                    message = if (hideLocalLoopback) {
                        "当前无外部 TCP 连接（已过滤 127.0.0.1 本机代理回环）"
                    } else {
                        "当前未检测到第三方应用活跃 TCP 套接字连接"
                    }
                )
            } else {
                LazyColumn(
                    state = socketListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = topOffset,
                        bottom = navBarPad + 94.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        visibleSockets,
                        key = { _, sock -> "${sock.uid}_${sock.remoteAddress}_${sock.remotePort}" }
                    ) { index, sock ->
                        NetworkSocketGlassCard(
                            hazeState = bgHazeState,
                            blurRadiusDp = blurRadiusDp,
                            socket = sock,
                            revealIndex = index,
                            onClick = { onJumpToApp(sock.packageName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BehaviorMonitorTopConsole(
    topBarHazeState: HazeState,
    statusBarPad: Dp,
    blurRadiusDp: Dp,
    apps: List<AppInfoItem>,
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    onlyBackground: Boolean,
    onOnlyBackgroundChange: (Boolean) -> Unit,
    onlyRejected: Boolean,
    onOnlyRejectedChange: (Boolean) -> Unit,
    hideLocalLoopback: Boolean,
    onHideLocalLoopbackChange: (Boolean) -> Unit,
    onOpenAppearance: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val events by BehaviorMonitorRepository.eventsFlow.collectAsState()
    val sockets by BehaviorMonitorRepository.networkFlow.collectAsState()
    val isScanning by BehaviorMonitorRepository.isScanningFlow.collectAsState()
    val lastScanTs by BehaviorMonitorRepository.lastScanTimeFlow.collectAsState()

    var bgServiceEnabled by remember {
        mutableStateOf(BehaviorMonitorRepository.isBackgroundMonitorEnabled(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        BehaviorMonitorService.start(context)
        bgServiceEnabled = true
        Toast.makeText(context, "已启动后台持续行为监测服务", Toast.LENGTH_SHORT).show()
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = BehaviorMonitorRepository.exportCsvToUri(context, uri)
                Toast.makeText(context, "已导出 $count 条审计日志至 CSV", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val offenderCount = remember(events) {
        BehaviorMonitorRepository.computeOffenderRanking(events).size
    }
    val visibleSocketCount = remember(sockets, hideLocalLoopback) {
        if (hideLocalLoopback) {
            sockets.count { !it.remoteAddress.startsWith("127.") && it.remoteAddress != "::1" }
        } else {
            sockets.size
        }
    }
    val bgTotalCount = remember(events) { events.count { it.isBackground } }
    val rejectTotalCount = remember(events) { events.count { it.eventType == MonitorEventType.REJECT } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = statusBarPad + 10.dp, start = 16.dp, end = 16.dp)
    ) {
        LiquidGlassCard(
            hazeState = topBarHazeState,
            shape = RoundedCornerShape(26.dp),
            cornerRadiusDp = 26.dp,
            blurRadius = blurRadiusDp + 4.dp,
            tintAlpha = 0.14f,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // 第一行：图标 + 标题 + 调色盘 + 导出CSV + 立即扫描
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(LiquidPalette.EmeraldGlow, LiquidPalette.CyanGlow)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "行为审计与探针",
                            color = LiquidPalette.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val scanInfo = if (lastScanTs > 0L) {
                            val t = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastScanTs))
                            "扫描 $t · 后台 $bgTotalCount · 拦截 $rejectTotalCount"
                        } else {
                            "权限访问历史 · 前后台判定 · 网络探针"
                        }
                        Text(
                            text = scanInfo,
                            color = LiquidPalette.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))

                    SmallCircleActionBtn(
                        icon = Icons.Rounded.Palette,
                        tint = LiquidPalette.CyanGlow,
                        contentDesc = "换背景",
                        onClick = onOpenAppearance
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    SmallCircleActionBtn(
                        icon = Icons.Rounded.Download,
                        tint = LiquidPalette.EmeraldGlow,
                        contentDesc = "导出CSV",
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                            csvExportLauncher.launch("LiquidAppOps_Audit_$stamp.csv")
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(LiquidPalette.CyanGlow.copy(alpha = 0.22f))
                            .border(1.dp, LiquidPalette.CyanGlow.copy(alpha = 0.65f), CircleShape)
                            .clickable {
                                scope.launch {
                                    val added = BehaviorMonitorRepository.runFullProbeScan(context, apps, true)
                                    Toast.makeText(context, "探针扫描完成，新增 $added 条记录", Toast.LENGTH_SHORT).show()
                                }
                            }
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = LiquidPalette.CyanGlow
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "立即扫描",
                                tint = LiquidPalette.CyanGlow,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 第二行：后台持续监测开关条
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (bgServiceEnabled) Icons.Rounded.PlayArrow else Icons.Rounded.Stop,
                            contentDescription = null,
                            tint = if (bgServiceEnabled) LiquidPalette.EmeraldGlow else LiquidPalette.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (bgServiceEnabled) "后台持续探针已开启 (每10秒落盘)" else "开启后台持续监测 (防日志丢失)",
                            color = LiquidPalette.TextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = bgServiceEnabled,
                        onCheckedChange = { checked ->
                            if (checked) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    BehaviorMonitorService.start(context)
                                    bgServiceEnabled = true
                                    Toast.makeText(context, "已开启后台持续监测", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                BehaviorMonitorService.stop(context)
                                bgServiceEnabled = false
                                Toast.makeText(context, "已停止后台监测服务", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = LiquidPalette.EmeraldGlow,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.2f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 第三行：子视图切换胶囊
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonitorSubTabPill(
                        label = "时间线 (${events.size})",
                        icon = Icons.Rounded.Timeline,
                        selected = subTab == 0,
                        onClick = { onSubTabChange(0) }
                    )
                    MonitorSubTabPill(
                        label = "偷跑排行 ($offenderCount)",
                        icon = Icons.Rounded.Leaderboard,
                        selected = subTab == 1,
                        onClick = { onSubTabChange(1) }
                    )
                    MonitorSubTabPill(
                        label = "联网探针 ($visibleSocketCount)",
                        icon = Icons.Rounded.Lan,
                        selected = subTab == 2,
                        onClick = { onSubTabChange(2) }
                    )
                }

                // 第四行：按当前子视图展示快捷过滤器
                if (subTab == 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TinyToggleChip(
                                label = "仅后台偷跑",
                                active = onlyBackground,
                                activeColor = LiquidPalette.AmberGlow,
                                onClick = { onOnlyBackgroundChange(!onlyBackground) }
                            )
                            TinyToggleChip(
                                label = "仅已拦截",
                                active = onlyRejected,
                                activeColor = LiquidPalette.RoseGlow,
                                onClick = { onOnlyRejectedChange(!onlyRejected) }
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable {
                                    scope.launch {
                                        BehaviorMonitorRepository.clearPersistedLogs(context)
                                        Toast.makeText(context, "已清空本地审计记录", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "清空",
                                tint = LiquidPalette.TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("清空", color = LiquidPalette.TextMuted, fontSize = 11.sp)
                        }
                    }
                } else if (subTab == 2) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "来源: /proc/net/tcp & tcp6",
                            color = LiquidPalette.TextMuted,
                            fontSize = 11.sp
                        )
                        TinyToggleChip(
                            label = if (hideLocalLoopback) "已隐藏 127.0.0.1 回环" else "显示全部套接字",
                            active = hideLocalLoopback,
                            activeColor = LiquidPalette.CyanGlow,
                            onClick = { onHideLocalLoopbackChange(!hideLocalLoopback) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallCircleActionBtn(
    icon: ImageVector,
    tint: Color,
    contentDesc: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
            .clickable(onClick = onClick)
    ) {
        Icon(imageVector = icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun MonitorSubTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.09f)
    val border = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.20f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) LiquidPalette.CyanGlow else LiquidPalette.TextSecondary,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (selected) LiquidPalette.TextPrimary else LiquidPalette.TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TinyToggleChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) activeColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
            .border(1.dp, if (active) activeColor else Color.White.copy(alpha = 0.20f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = if (active) activeColor else LiquidPalette.TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun TimelineEventGlassCard(
    hazeState: HazeState,
    blurRadiusDp: Dp,
    event: BehaviorEvent,
    revealIndex: Int = 0,
    onClick: () -> Unit
) {
    val accent = when (event.eventType) {
        MonitorEventType.REJECT -> LiquidPalette.RoseGlow
        MonitorEventType.NETWORK -> LiquidPalette.IndigoGlow
        MonitorEventType.ACCESS -> if (event.isBackground) LiquidPalette.AmberGlow else LiquidPalette.EmeraldGlow
    }

    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(18.dp),
        cornerRadiusDp = 18.dp,
        blurRadius = blurRadiusDp,
        tintAlpha = 0.08f,
        accentGlow = accent,
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(index = revealIndex)
            .liquidPress(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = event.appName,
                        color = LiquidPalette.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = event.relativeTimeText,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (event.isBackground) "后台 · ${event.eventType.label}" else "前台 · ${event.eventType.label}",
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = event.title,
                    color = LiquidPalette.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (event.detail.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${event.opName} · ${event.detail}",
                    color = LiquidPalette.TextMuted,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OffenderRankGlassCard(
    hazeState: HazeState,
    blurRadiusDp: Dp,
    rank: Int,
    revealIndex: Int = 0,
    stat: AppOffenderStat,
    onClick: () -> Unit
) {
    val rankColor = when (rank) {
        1 -> LiquidPalette.RoseGlow
        2 -> LiquidPalette.AmberGlow
        3 -> LiquidPalette.CyanGlow
        else -> LiquidPalette.IndigoGlow
    }

    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(19.dp),
        cornerRadiusDp = 19.dp,
        blurRadius = blurRadiusDp,
        tintAlpha = 0.09f,
        accentGlow = rankColor,
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(index = revealIndex)
            .liquidPress(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(rankColor.copy(alpha = 0.24f))
                        .border(1.dp, rankColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "#$rank",
                        color = rankColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stat.appName,
                        color = LiquidPalette.TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${stat.packageName} · 最近 ${stat.latestRelativeText}",
                        color = LiquidPalette.TextMuted,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(LiquidPalette.AmberGlow.copy(alpha = 0.20f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "后台 ${stat.backgroundCount} 次",
                        color = LiquidPalette.AmberGlow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "总触发: ${stat.totalCount}",
                    color = LiquidPalette.TextSecondary,
                    fontSize = 11.sp
                )
                Text(
                    text = "已拦截: ${stat.rejectCount}",
                    color = LiquidPalette.RoseGlow,
                    fontSize = 11.sp
                )
                Text(
                    text = "联网活动: ${stat.networkCount}",
                    color = LiquidPalette.CyanGlow,
                    fontSize = 11.sp
                )
            }

            if (stat.topOps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "高频行为: ${stat.topOps.joinToString("  |  ")}",
                    color = LiquidPalette.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NetworkSocketGlassCard(
    hazeState: HazeState,
    blurRadiusDp: Dp,
    socket: NetworkSocketRecord,
    revealIndex: Int = 0,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(18.dp),
        cornerRadiusDp = 18.dp,
        blurRadius = blurRadiusDp,
        tintAlpha = 0.08f,
        accentGlow = LiquidPalette.IndigoGlow,
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(index = revealIndex)
            .liquidPress(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = socket.appName,
                    color = LiquidPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LiquidPalette.CyanGlow.copy(alpha = 0.18f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${socket.protocol} · ${socket.stateLabel}",
                        color = LiquidPalette.CyanGlow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "远程目标: ${socket.remoteAddress}:${socket.remotePort}  (UID ${socket.uid})",
                color = LiquidPalette.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = socket.packageName,
                color = LiquidPalette.TextMuted,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyMonitorPlaceholder(
    hazeState: HazeState,
    blurRadiusDp: Dp,
    message: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            hazeState = hazeState,
            shape = RoundedCornerShape(22.dp),
            cornerRadiusDp = 22.dp,
            blurRadius = blurRadiusDp,
            tintAlpha = 0.08f
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = LiquidPalette.CyanGlow,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = message,
                    color = LiquidPalette.TextSecondary,
                    fontSize = 12.5.sp
                )
            }
        }
    }
}
