package com.smaki.liquidappops

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.smaki.liquidappops.data.BackgroundPreferences
import com.smaki.liquidappops.data.BehaviorMonitorRepository
import com.smaki.liquidappops.data.RootAppOpsRepository
import com.smaki.liquidappops.data.WallpaperPreset
import com.smaki.liquidappops.model.AppInfoItem
import com.smaki.liquidappops.model.AppOpItem
import com.smaki.liquidappops.model.OpMode
import com.smaki.liquidappops.service.BehaviorMonitorService
import com.smaki.liquidappops.ui.monitor.BehaviorMonitorScrollContent
import com.smaki.liquidappops.ui.monitor.BehaviorMonitorTopConsole
import com.smaki.liquidappops.ui.theme.LiquidGlassCard
import com.smaki.liquidappops.ui.theme.LiquidPalette
import com.smaki.liquidappops.ui.theme.LiquidWallpaperBackground
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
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

    /**
     * 主动向系统显示调度器申请当前分辨率下的最高刷新率（120Hz / 144Hz），
     * 并同时通过 Surface.setFrameRate 穿透 Android 13 / MIUI 14 的 60Hz 限频。
     */
    @Suppress("DEPRECATION")
    private fun enableHighRefreshRate() {
        try {
            val currentDisplay = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                display
            } else {
                windowManager.defaultDisplay
            } ?: return

            val activeMode = currentDisplay.mode
            val bestMode = currentDisplay.supportedModes
                .filter { it.physicalWidth == activeMode.physicalWidth && it.physicalHeight == activeMode.physicalHeight }
                .maxByOrNull { it.refreshRate }

            val targetHz = bestMode?.refreshRate ?: 144f
            val params = window.attributes
            if (bestMode != null) {
                params.preferredDisplayModeId = bestMode.modeId
                params.preferredRefreshRate = bestMode.refreshRate
            } else {
                params.preferredRefreshRate = 144f
            }
            window.attributes = params

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                window.decorView.post {
                    try {
                        val surfaceControl = window.decorView.rootSurfaceControl
                        // 反射或 Surface 帧率提示，告知 SurfaceFlinger 本窗口需要恒定最高刷
                        val surfaceField = window.decorView.viewRootImplClassSurface()
                        if (surfaceField != null && surfaceField.isValid) {
                            surfaceField.setFrameRate(
                                targetHz,
                                android.view.Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
                                android.view.Surface.CHANGE_FRAME_RATE_ALWAYS
                            )
                        }
                        surfaceControl?.let { }
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun android.view.View.viewRootImplClassSurface(): android.view.Surface? {
        return try {
            val getViewRootImpl = android.view.View::class.java.getMethod("getViewRootImpl")
            val viewRootImpl = getViewRootImpl.invoke(this) ?: return null
            val mSurfaceField = viewRootImpl.javaClass.getDeclaredField("mSurface")
            mSurfaceField.isAccessible = true
            mSurfaceField.get(viewRootImpl) as? android.view.Surface
        } catch (_: Throwable) {
            null
        }
    }
}

@Composable
fun LiquidAppOpsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bgHazeState = remember { HazeState() }
    val topBarHazeState = remember { HazeState() }

    var bgConfig by remember { mutableStateOf(BackgroundPreferences.loadConfig(context)) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var mainTab by remember { mutableIntStateOf(0) } // 0=权限控制, 1=行为监测
    var monitorSubTab by remember { mutableIntStateOf(0) } // 0=全局时间线, 1=偷跑排行, 2=联网探针
    var monitorOnlyBg by remember { mutableStateOf(false) }
    var monitorOnlyRejected by remember { mutableStateOf(false) }
    var monitorHideLoopback by remember { mutableStateOf(true) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = BackgroundPreferences.importCustomWallpaper(context, uri)
                if (bmp != null) {
                    bgConfig = bgConfig.copy(
                        preset = WallpaperPreset.CUSTOM_IMAGE,
                        customBitmap = bmp
                    )
                    Toast.makeText(context, "已更换自定义相册壁纸", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "图片读取失败，请换一张重试", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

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
        val loadedApps = RootAppOpsRepository.loadInstalledApps(context)
        apps = loadedApps
        isLoadingApps = false

        BehaviorMonitorRepository.ensureLoadedFromDisk(context)
        if (hasRoot == true) {
            BehaviorMonitorRepository.runFullProbeScan(context, loadedApps, includeNetworkProbe = true)
            if (BehaviorMonitorRepository.isBackgroundMonitorEnabled(context)) {
                BehaviorMonitorService.start(context)
            }
        }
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

    BackHandler(enabled = showAppearanceSheet || selectedApp != null || mainTab != 0) {
        when {
            showAppearanceSheet -> showAppearanceSheet = false
            selectedApp != null -> selectedApp = null
            mainTab != 0 -> mainTab = 0
        }
    }

    val statusBarPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dynamicBlurDp = bgConfig.blurStrengthDp.dp

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedApp,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "screen_switch"
        ) { currentApp ->
            if (currentApp == null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 底层与滚动列表容器（作为顶栏与底栏的 Haze 实时折射采样源）
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .haze(state = topBarHazeState)
                    ) {
                        LiquidWallpaperBackground(
                            config = bgConfig,
                            modifier = Modifier
                                .fillMaxSize()
                                .haze(state = bgHazeState)
                        )

                        if (mainTab == 0) {
                            val filteredApps = remember(apps, searchQuery, showSystemApps) {
                                apps.filter { app ->
                                    (showSystemApps || !app.isSystemApp) &&
                                        (searchQuery.isBlank() ||
                                            app.appName.contains(searchQuery, ignoreCase = true) ||
                                            app.packageName.contains(searchQuery, ignoreCase = true))
                                }
                            }

                            if (isLoadingApps) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = LiquidPalette.CyanGlow)
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        top = statusBarPad + 208.dp,
                                        bottom = navBarPad + 94.dp,
                                        start = 16.dp,
                                        end = 16.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(filteredApps, key = { it.packageName }) { app ->
                                        AppItemGlassRow(
                                            hazeState = bgHazeState,
                                            blurRadiusDp = dynamicBlurDp,
                                            app = app,
                                            onClick = { openAppDetails(app) }
                                        )
                                    }
                                }
                            }
                        } else {
                            BehaviorMonitorScrollContent(
                                bgHazeState = bgHazeState,
                                statusBarPad = statusBarPad,
                                navBarPad = navBarPad,
                                blurRadiusDp = dynamicBlurDp,
                                subTab = monitorSubTab,
                                onlyBackground = monitorOnlyBg,
                                onlyRejected = monitorOnlyRejected,
                                hideLocalLoopback = monitorHideLoopback,
                                onJumpToApp = { pkg ->
                                    val target = apps.find { it.packageName == pkg }
                                    if (target != null) {
                                        openAppDetails(target)
                                    } else {
                                        Toast.makeText(context, "未找到应用: $pkg", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }

                    // 顶层悬浮玻璃控制台（独立于 .haze(state = topBarHazeState) 之外，避免自身被模糊遮挡）
                    if (mainTab == 0) {
                        val filteredCount = remember(apps, searchQuery, showSystemApps) {
                            apps.count { app ->
                                (showSystemApps || !app.isSystemApp) &&
                                    (searchQuery.isBlank() ||
                                        app.appName.contains(searchQuery, ignoreCase = true) ||
                                        app.packageName.contains(searchQuery, ignoreCase = true))
                            }
                        }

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
                                blurRadius = (bgConfig.blurStrengthDp + 4f).dp,
                                tintAlpha = 0.12f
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
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Liquid AppOps",
                                                color = LiquidPalette.TextPrimary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Android 13 · 液态权限与审计中枢",
                                                color = LiquidPalette.TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))

                                        // 调色盘按钮
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                                .clickable { showAppearanceSheet = true }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Palette,
                                                contentDescription = "更换背景",
                                                tint = LiquidPalette.CyanGlow,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        val rootColor = when (hasRoot) {
                                            true -> LiquidPalette.EmeraldGlow
                                            false -> LiquidPalette.RoseGlow
                                            null -> LiquidPalette.AmberGlow
                                        }
                                        val rootText = when (hasRoot) {
                                            true -> "ROOT"
                                            false -> "无 SU"
                                            null -> "检测"
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(rootColor.copy(alpha = 0.18f))
                                                .border(1.dp, rootColor.copy(alpha = 0.65f), CircleShape)
                                                .clickable {
                                                    scope.launch {
                                                        val ok = RootAppOpsRepository.checkRootAvailable()
                                                        hasRoot = ok
                                                        if (ok) {
                                                            val msg = RootAppOpsRepository.unlockHighRefreshRateViaRoot(context.packageName)
                                                            Toast.makeText(context, "ROOT 已连接 · $msg", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            Toast.makeText(context, "未获取到 Root，请在 KernelSU 管理器中授予本应用权限", Toast.LENGTH_LONG).show()
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(rootColor)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = rootText,
                                                color = rootColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(Color.White.copy(alpha = 0.10f))
                                            .border(
                                                1.dp,
                                                Color.White.copy(alpha = 0.25f),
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
                                            text = "已加载 $filteredCount 个应用",
                                            color = LiquidPalette.TextSecondary,
                                            fontSize = 12.sp
                                        )
                                        FilterPill(
                                            label = if (showSystemApps) "含系统应用" else "仅第三方",
                                            selected = showSystemApps,
                                            onClick = { showSystemApps = !showSystemApps }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        BehaviorMonitorTopConsole(
                            topBarHazeState = topBarHazeState,
                            statusBarPad = statusBarPad,
                            blurRadiusDp = dynamicBlurDp,
                            apps = apps,
                            subTab = monitorSubTab,
                            onSubTabChange = { monitorSubTab = it },
                            onlyBackground = monitorOnlyBg,
                            onOnlyBackgroundChange = { monitorOnlyBg = it },
                            onlyRejected = monitorOnlyRejected,
                            onOnlyRejectedChange = { monitorOnlyRejected = it },
                            hideLocalLoopback = monitorHideLoopback,
                            onHideLocalLoopbackChange = { monitorHideLoopback = it },
                            onOpenAppearance = { showAppearanceSheet = true }
                        )
                    }

                    // 底部悬浮液态玻璃导航胶囊（权限控制 <-> 行为监测）
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = navBarPad + 14.dp, start = 42.dp, end = 42.dp)
                    ) {
                        LiquidGlassCard(
                            hazeState = topBarHazeState,
                            shape = CircleShape,
                            cornerRadiusDp = 32.dp,
                            blurRadius = (bgConfig.blurStrengthDp + 6f).dp,
                            tintAlpha = 0.16f,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BottomNavPillItem(
                                    label = "权限控制",
                                    icon = Icons.Rounded.Apps,
                                    selected = mainTab == 0,
                                    accentColor = LiquidPalette.CyanGlow,
                                    onClick = { mainTab = 0 },
                                    modifier = Modifier.weight(1f)
                                )
                                BottomNavPillItem(
                                    label = "行为监测",
                                    icon = Icons.Rounded.Radar,
                                    selected = mainTab == 1,
                                    accentColor = LiquidPalette.EmeraldGlow,
                                    onClick = {
                                        mainTab = 1
                                        scope.launch {
                                            BehaviorMonitorRepository.runFullProbeScan(context, apps, true)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                // 单应用权限详情页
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
                        LiquidWallpaperBackground(
                            config = bgConfig,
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
                                    top = statusBarPad + 214.dp,
                                    bottom = navBarPad + 28.dp,
                                    start = 16.dp,
                                    end = 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(visibleOps, key = { it.opName }) { op ->
                                    AppOpGlassItemCard(
                                        hazeState = bgHazeState,
                                        blurRadiusDp = dynamicBlurDp,
                                        item = op,
                                        onSelectMode = { newMode ->
                                            scope.launch {
                                                val ok = RootAppOpsRepository.setAppOpMode(currentApp.packageName, op.opName, newMode)
                                                // 立即从系统重新拉取真实生效的 AppOps 状态，杜绝表面修改但实际未生效
                                                val refreshed = RootAppOpsRepository.getAppOpsForPackage(currentApp.packageName)
                                                if (refreshed.isNotEmpty()) {
                                                    appOpsList = refreshed
                                                } else if (ok) {
                                                    appOpsList = appOpsList.map {
                                                        if (it.opName == op.opName) it.copy(mode = newMode) else it
                                                    }
                                                }
                                                if (ok) {
                                                    if (op.opName == "MANAGE_EXTERNAL_STORAGE" && newMode == OpMode.ALLOW) {
                                                        Toast.makeText(
                                                            context,
                                                            "已同步放行全部存储与传统读写隔离策略",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                } else {
                                                    Toast.makeText(context, "执行失败，请点击顶栏 ROOT 标签检查授权", Toast.LENGTH_SHORT).show()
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
                            blurRadius = (bgConfig.blurStrengthDp + 4f).dp,
                            tintAlpha = 0.13f,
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
                                            .background(Color.White.copy(alpha = 0.14f))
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
                                        onClick = { showAppearanceSheet = true },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                    ) {
                                        Icon(Icons.Rounded.Palette, contentDescription = "换背景", tint = LiquidPalette.CyanGlow)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    IconButton(
                                        onClick = { openAppDetails(currentApp) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = LiquidPalette.CyanGlow)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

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

        // 液态玻璃外观与壁纸自定义弹窗
        AnimatedVisibility(
            visible = showAppearanceSheet,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showAppearanceSheet = false }
                    .padding(horizontal = 20.dp)
            ) {
                LiquidGlassCard(
                    hazeState = topBarHazeState,
                    shape = RoundedCornerShape(28.dp),
                    cornerRadiusDp = 28.dp,
                    blurRadius = 32.dp,
                    tintAlpha = 0.16f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = LiquidPalette.CyanGlow,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "液态玻璃与背景自定义",
                                    color = LiquidPalette.TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { showAppearanceSheet = false },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "关闭",
                                    tint = LiquidPalette.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            LiquidPalette.CyanGlow.copy(alpha = 0.35f),
                                            LiquidPalette.VioletGlow.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .clickable {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "从相册选择自定义壁纸图片",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "快速切换内置主题壁纸",
                            color = LiquidPalette.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val presets = buildList {
                                add(WallpaperPreset.AURORA_CYAN)
                                add(WallpaperPreset.SAKURA_NEON)
                                add(WallpaperPreset.SUNSET_AMBER)
                                add(WallpaperPreset.CYBER_MINT)
                                if (bgConfig.customBitmap != null) {
                                    add(WallpaperPreset.CUSTOM_IMAGE)
                                }
                            }
                            presets.forEach { preset ->
                                FilterPill(
                                    label = preset.label,
                                    selected = bgConfig.preset == preset,
                                    onClick = {
                                        BackgroundPreferences.savePreset(context, preset)
                                        bgConfig = bgConfig.copy(preset = preset)
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("背景遮罩压暗 (防浅色壁纸刺眼)", color = LiquidPalette.TextSecondary, fontSize = 12.sp)
                            Text("${(bgConfig.dimAlpha * 100).toInt()}%", color = LiquidPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = bgConfig.dimAlpha,
                            onValueChange = {
                                bgConfig = bgConfig.copy(dimAlpha = it)
                                BackgroundPreferences.saveDimAlpha(context, it)
                            },
                            valueRange = 0f..0.70f,
                            colors = SliderDefaults.colors(
                                thumbColor = LiquidPalette.CyanGlow,
                                activeTrackColor = LiquidPalette.CyanGlow,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("液化玻璃模糊半径", color = LiquidPalette.TextSecondary, fontSize = 12.sp)
                            Text("${bgConfig.blurStrengthDp.toInt()} dp", color = LiquidPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = bgConfig.blurStrengthDp,
                            onValueChange = {
                                bgConfig = bgConfig.copy(blurStrengthDp = it)
                                BackgroundPreferences.saveBlurStrength(context, it)
                            },
                            valueRange = 8f..38f,
                            colors = SliderDefaults.colors(
                                thumbColor = LiquidPalette.VioletGlow,
                                activeTrackColor = LiquidPalette.VioletGlow,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavPillItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) accentColor.copy(alpha = 0.28f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) accentColor.copy(alpha = 0.85f) else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accentColor else LiquidPalette.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) LiquidPalette.TextPrimary else LiquidPalette.TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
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
    blurRadiusDp: androidx.compose.ui.unit.Dp,
    app: AppInfoItem,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(20.dp),
        cornerRadiusDp = 20.dp,
        blurRadius = blurRadiusDp,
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
    val bgColor = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f)
    val borderColor = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f)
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
    blurRadiusDp: androidx.compose.ui.unit.Dp,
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
        blurRadius = blurRadiusDp,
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
                        .background(Color.White.copy(alpha = 0.12f))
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

            if (item.opName == "MANAGE_EXTERNAL_STORAGE") {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(LiquidPalette.CyanGlow.copy(alpha = 0.16f))
                        .border(1.dp, LiquidPalette.CyanGlow.copy(alpha = 0.50f), RoundedCornerShape(10.dp))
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
                            .background(if (isSelected) activeColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) activeColor else Color.White.copy(alpha = 0.18f),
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
