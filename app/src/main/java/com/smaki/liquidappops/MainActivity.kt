package com.smaki.liquidappops

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smaki.liquidappops.data.RootAppOpsRepository
import com.smaki.liquidappops.model.AppInfoItem
import com.smaki.liquidappops.model.AppOpItem
import com.smaki.liquidappops.model.OpMode
import com.smaki.liquidappops.ui.theme.LiquidAuroraBackground
import com.smaki.liquidappops.ui.theme.LiquidGlassCard
import com.smaki.liquidappops.ui.theme.LiquidPalette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = LiquidPalette.CyanGlow,
                    secondary = LiquidPalette.VioletGlow,
                    background = LiquidPalette.DeepSpaceStart,
                    surface = Color(0xFF0A1122)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = LiquidPalette.DeepSpaceStart) {
                    LiquidAppOpsScreen()
                }
            }
        }
    }
}

@Composable
fun LiquidAppOpsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bgHazeState = remember { HazeState() }
    val topBarHazeState = remember { HazeState() }

    var hasRoot by remember { mutableStateOf<Boolean?>(null) }
    var apps by remember { mutableStateOf<List<AppInfoItem>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(false) }

    var selectedApp by remember { mutableStateOf<AppInfoItem?>(null) }
    var appOpsList by remember { mutableStateOf<List<AppOpItem>>(emptyList()) }
    var isLoadingOps by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("全部") }

    LaunchedEffect(Unit) {
        hasRoot = RootAppOpsRepository.checkRootAvailable()
        apps = RootAppOpsRepository.loadInstalledApps(context)
        isLoadingApps = false
    }

    fun openAppDetails(app: AppInfoItem) {
        selectedApp = app
        selectedCategory = "全部"
        isLoadingOps = true
        scope.launch {
            appOpsList = RootAppOpsRepository.getAppOpsForPackage(app.packageName)
            isLoadingOps = false
        }
    }

    BackHandler(enabled = selectedApp != null) {
        selectedApp = null
    }

    val statusBarPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    AnimatedContent(
        targetState = selectedApp,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screen_switch"
    ) { currentApp ->
        if (currentApp == null) {
            val filteredApps = remember(apps, searchQuery, showSystemApps) {
                apps.filter { app ->
                    (showSystemApps || !app.isSystemApp) &&
                        (searchQuery.isBlank() ||
                            app.appName.contains(searchQuery, ignoreCase = true) ||
                            app.packageName.contains(searchQuery, ignoreCase = true))
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                // 底层与列表容器：作为顶栏的 Haze 采集源；列表卡片自身仅采样最底层的极光背景，避免自我模糊遮挡文字
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .haze(state = topBarHazeState)
                ) {
                    LiquidAuroraBackground(
                        modifier = Modifier
                            .fillMaxSize()
                            .haze(state = bgHazeState)
                    )

                    if (isLoadingApps) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LiquidPalette.CyanGlow)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = statusBarPad + 188.dp,
                                bottom = navBarPad + 24.dp,
                                start = 16.dp,
                                end = 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                AppItemGlassRow(
                                    hazeState = bgHazeState,
                                    app = app,
                                    onClick = { openAppDetails(app) }
                                )
                            }
                        }
                    }
                }

                // 顶层：悬浮液态玻璃控制舱（实时模糊下方滚动的列表与极光）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = statusBarPad + 10.dp, start = 16.dp, end = 16.dp)
                ) {
                    LiquidGlassCard(
                        hazeState = topBarHazeState,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        cornerRadiusDp = 26.dp,
                        blurRadius = 28.dp,
                        tintAlpha = 0.14f
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(LiquidPalette.CyanGlow, LiquidPalette.VioletGlow)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Liquid AppOps",
                                        color = LiquidPalette.TextPrimary,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Android 13 · MIUI 14 液态权限中枢",
                                        color = LiquidPalette.TextSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))

                                val rootColor = when (hasRoot) {
                                    true -> LiquidPalette.EmeraldGlow
                                    false -> LiquidPalette.RoseGlow
                                    null -> LiquidPalette.AmberGlow
                                }
                                val rootText = when (hasRoot) {
                                    true -> "ROOT 就绪"
                                    false -> "未授权 SU"
                                    null -> "检测中"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(rootColor.copy(alpha = 0.18f))
                                        .border(1.dp, rootColor.copy(alpha = 0.65f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(rootColor)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = rootText,
                                        color = rootColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 纯净玻璃胶囊搜索框（无内部灰块）
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(
                                        1.dp,
                                        Color.White.copy(alpha = 0.22f),
                                        RoundedCornerShape(15.dp)
                                    )
                                    .padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = LiquidPalette.CyanGlow,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "搜索应用名称或包名...",
                                            color = LiquidPalette.TextMuted,
                                            fontSize = 13.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = LiquidPalette.TextPrimary,
                                            fontSize = 13.5.sp
                                        ),
                                        cursorBrush = SolidColor(LiquidPalette.CyanGlow),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "清空",
                                        tint = LiquidPalette.TextSecondary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { searchQuery = "" }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "已加载 ${filteredApps.size} 个应用",
                                    color = LiquidPalette.TextSecondary,
                                    fontSize = 12.sp
                                )
                                FilterPill(
                                    label = if (showSystemApps) "显示系统应用" else "仅第三方应用",
                                    selected = showSystemApps,
                                    onClick = { showSystemApps = !showSystemApps }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // 详情页
            val categories = remember(appOpsList) {
                listOf("全部") + appOpsList.map { it.category }.distinct()
            }
            val visibleOps = remember(appOpsList, selectedCategory) {
                if (selectedCategory == "全部") appOpsList else appOpsList.filter { it.category == selectedCategory }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .haze(state = topBarHazeState)
                ) {
                    LiquidAuroraBackground(
                        modifier = Modifier
                            .fillMaxSize()
                            .haze(state = bgHazeState)
                    )

                    if (isLoadingOps) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LiquidPalette.CyanGlow)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = statusBarPad + 204.dp,
                                bottom = navBarPad + 28.dp,
                                start = 16.dp,
                                end = 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleOps, key = { it.opName }) { op ->
                                AppOpGlassItemCard(
                                    hazeState = bgHazeState,
                                    item = op,
                                    onSelectMode = { newMode ->
                                        scope.launch {
                                            val ok = RootAppOpsRepository.setAppOpMode(currentApp.packageName, op.opName, newMode)
                                            if (ok) {
                                                appOpsList = appOpsList.map {
                                                    if (it.opName == op.opName) it.copy(mode = newMode) else it
                                                }
                                                if (op.opName == "MANAGE_EXTERNAL_STORAGE" && newMode == OpMode.ALLOW) {
                                                    Toast.makeText(
                                                        context,
                                                        "已同步放行全部存储与传统读写隔离策略",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            } else {
                                                Toast.makeText(context, "执行失败，请检查 Root 权限", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    onOpenSystemManageFiles = {
                                        try {
                                            val intent = Intent(
                                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                                Uri.parse("package:${currentApp.packageName}")
                                            )
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "无法直接跳转系统设置页", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // 详情页悬浮玻璃顶栏
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = statusBarPad + 10.dp, start = 16.dp, end = 16.dp)
                ) {
                    LiquidGlassCard(
                        hazeState = topBarHazeState,
                        shape = RoundedCornerShape(24.dp),
                        cornerRadiusDp = 24.dp,
                        blurRadius = 28.dp,
                        tintAlpha = 0.15f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = { selectedApp = null },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "返回",
                                        tint = LiquidPalette.TextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                AppIconBadge(app = currentApp, sizeDp = 38)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentApp.appName,
                                        color = LiquidPalette.TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${currentApp.packageName} · UID ${currentApp.uid}",
                                        color = LiquidPalette.TextMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { openAppDetails(currentApp) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = LiquidPalette.CyanGlow)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 一键防毒瘤预设条
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                LiquidPalette.CyanGlow.copy(alpha = 0.25f),
                                                LiquidPalette.VioletGlow.copy(alpha = 0.25f)
                                            )
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(13.dp))
                                    .clickable {
                                        scope.launch {
                                            val count = RootAppOpsRepository.applyPrivacyHardeningPreset(currentApp.packageName)
                                            Toast.makeText(context, "已忽略 $count 项高敏后台与剪贴板权限", Toast.LENGTH_SHORT).show()
                                            appOpsList = RootAppOpsRepository.getAppOpsForPackage(currentApp.packageName)
                                        }
                                    }
                                    .padding(vertical = 9.dp, horizontal = 12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = LiquidPalette.CyanGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "一键防毒瘤预设（忽略剪贴板 / 后台驻留 / 唤醒锁）",
                                    color = LiquidPalette.TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 分类筛选胶囊栏
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                categories.forEach { cat ->
                                    FilterPill(
                                        label = cat,
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconBadge(app: AppInfoItem, sizeDp: Int = 44) {
    val bmp = app.iconBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = app.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(13.dp))
                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            LiquidPalette.CyanGlow.copy(alpha = 0.35f),
                            LiquidPalette.VioletGlow.copy(alpha = 0.35f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.appName.take(1).uppercase(),
                color = LiquidPalette.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun AppItemGlassRow(
    hazeState: HazeState,
    app: AppInfoItem,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(20.dp),
        cornerRadiusDp = 20.dp,
        blurRadius = 20.dp,
        tintAlpha = 0.08f,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(app = app, sizeDp = 44)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    color = LiquidPalette.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = app.packageName,
                    color = LiquidPalette.TextMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (app.isSystemApp) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(LiquidPalette.AmberGlow.copy(alpha = 0.18f))
                        .border(1.dp, LiquidPalette.AmberGlow.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("系统", color = LiquidPalette.AmberGlow, fontSize = 10.sp, maxLines = 1)
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = LiquidPalette.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val bgColor = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
    val borderColor = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.18f)
    val textColor = if (selected) LiquidPalette.TextPrimary else LiquidPalette.TextSecondary

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun AppOpGlassItemCard(
    hazeState: HazeState,
    item: AppOpItem,
    onSelectMode: (OpMode) -> Unit,
    onOpenSystemManageFiles: () -> Unit
) {
    val modes = listOf(OpMode.ALLOW, OpMode.FOREGROUND, OpMode.IGNORE, OpMode.DENY)
    val accentColor = when (item.mode) {
        OpMode.ALLOW -> LiquidPalette.EmeraldGlow
        OpMode.FOREGROUND -> LiquidPalette.CyanGlow
        OpMode.IGNORE -> LiquidPalette.AmberGlow
        OpMode.DENY -> LiquidPalette.RoseGlow
        OpMode.DEFAULT -> LiquidPalette.IndigoGlow
    }

    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(20.dp),
        cornerRadiusDp = 20.dp,
        blurRadius = 20.dp,
        tintAlpha = 0.09f,
        accentGlow = accentColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = LiquidPalette.TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.opName,
                        color = LiquidPalette.CyanGlow.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.category,
                        color = LiquidPalette.TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (item.lastAccessInfo.isNotBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = item.lastAccessInfo,
                    color = LiquidPalette.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 针对“所有文件管理权限”提供一键跳转系统原生设置页辅助校验
            if (item.opName == "MANAGE_EXTERNAL_STORAGE") {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(LiquidPalette.CyanGlow.copy(alpha = 0.14f))
                        .border(1.dp, LiquidPalette.CyanGlow.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenSystemManageFiles)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = LiquidPalette.CyanGlow,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "打开系统“所有文件访问权限”页校验状态",
                        color = LiquidPalette.CyanGlow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                modes.forEach { mode ->
                    val isSelected = item.mode == mode
                    val activeColor = when (mode) {
                        OpMode.ALLOW -> LiquidPalette.EmeraldGlow
                        OpMode.FOREGROUND -> LiquidPalette.CyanGlow
                        OpMode.IGNORE -> LiquidPalette.AmberGlow
                        OpMode.DENY -> LiquidPalette.RoseGlow
                        OpMode.DEFAULT -> LiquidPalette.TextSecondary
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isSelected) activeColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) activeColor else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (isSelected) activeColor else LiquidPalette.TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
