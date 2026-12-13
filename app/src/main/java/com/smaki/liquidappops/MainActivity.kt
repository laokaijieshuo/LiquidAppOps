package com.smaki.liquidappops

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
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
import com.smaki.liquidappops.ui.theme.LiquidMotion
import com.smaki.liquidappops.ui.theme.LiquidNotice
import com.smaki.liquidappops.ui.theme.LiquidNoticeHost
import com.smaki.liquidappops.ui.theme.LiquidPalette
import com.smaki.liquidappops.ui.theme.LiquidSkeletonCard
import com.smaki.liquidappops.ui.theme.LiquidWallpaperBackground
import com.smaki.liquidappops.ui.theme.liquidPress
import com.smaki.liquidappops.ui.theme.rememberShimmerBrush
import com.smaki.liquidappops.ui.theme.rememberFps
import com.smaki.liquidappops.ui.theme.staggeredReveal
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHighRefreshRate()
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
     * 主动申请当前分辨率下的最高刷新率。
     *
     * MIUI / HyperOS 会把第三方应用默认按 60Hz 跑，即使系统已经解锁 120Hz；
     * 通过 preferredDisplayModeId 指定同分辨率下刷新率最高的 display mode，
     * 让 WindowManager 按这个 mode 合成。
     */
    @Suppress("DEPRECATION")
    private fun requestHighRefreshRate() {
        try {
            val currentDisplay = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                display
            } else {
                windowManager.defaultDisplay
            } ?: return
            val active = currentDisplay.mode ?: return
            val best = currentDisplay.supportedModes
                .filter {
                    it.physicalWidth == active.physicalWidth &&
                        it.physicalHeight == active.physicalHeight
                }
                .maxByOrNull { it.refreshRate } ?: return
            if (best.refreshRate <= active.refreshRate + 1f) return
            window.attributes = window.attributes.apply {
                preferredDisplayModeId = best.modeId
                preferredRefreshRate = best.refreshRate
            }
        } catch (_: Throwable) {
            // 个别机型不允许改 display mode，保持系统默认即可
        }
    }
}

@Composable
fun LiquidAppOpsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bgHazeState = remember { HazeState() }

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
LiquidNotice.success("已更换自定义相册壁纸")
                } else {
LiquidNotice.error("图片读取失败，换一张试试")
                }
            }
        }
    }

    var hasRoot by remember { mutableStateOf<Boolean?>(null) }
    var apps by remember { mutableStateOf<List<AppInfoItem>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var appFilter by remember { mutableIntStateOf(0) } // 0=全部 1=用户应用 2=系统应用

    val density = LocalDensity.current
    // 详情页顶栏真实高度：先给个保守初值，测到后再精确留位
    var detailHeaderHeight by remember { mutableStateOf(150.dp) }

    var selectedApp by remember { mutableStateOf<AppInfoItem?>(null) }
    var appOpsList by remember { mutableStateOf<List<AppOpItem>>(emptyList()) }
    var isLoadingOps by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("全部") }

    // 入场动画只在这个窗口内播放：之后列表滚动、新条目滑进来都不再逐个做动画，
    // 否则滚动过程中每绑一个新行就起一条动画，直接拖垮帧率。
    var revealWindow by remember { mutableStateOf(true) }
    LaunchedEffect(selectedApp?.packageName) {
        revealWindow = true
        delay(900)
        revealWindow = false
    }

    var showFps by remember { mutableStateOf(false) }
    val currentFps = rememberFps(showFps)

    LaunchedEffect(Unit) {
        // 先载入「这台 ROM 认哪些 op」的缓存，避免每次进来都重新探测
        RootAppOpsRepository.init(context)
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

    fun openAppDetails(app: AppInfoItem, resetCategory: Boolean = true) {
        selectedApp = app
        // 刷新时保留当前分类，只有真正切换到另一个应用才回到「全部」
        if (resetCategory) selectedCategory = "全部"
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
            transitionSpec = {
                val enteringDetail = targetState != null
                if (enteringDetail) {
                    (slideInHorizontally(
                        animationSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetX = { it / 12 }
                    ) + fadeIn(tween(220))) togetherWith
                        (fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(220)))
                } else {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(210, easing = FastOutSlowInEasing),
                            targetOffsetX = { it / 12 }
                        ) + fadeOut(tween(150)))
                }
            },
            label = "screen_switch"
        ) { currentApp ->
            if (currentApp == null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 顶栏/底栏只对「静止的壁纸」做模糊（bgHazeState），不再把整屏滚动内容
                    // 作为采样源 —— 否则每滚动一帧都要重录一张全屏图层再模糊两次，
                    // 120Hz 下这就是掉帧的主因。渐变壁纸下肉眼看不出区别。
                    Box(modifier = Modifier.fillMaxSize()) {
                        LiquidWallpaperBackground(
                            config = bgConfig,
                            modifier = Modifier
                                .fillMaxSize()
                                .haze(state = bgHazeState)
                        )

                        if (mainTab == 0) {
                            val filteredApps = remember(apps, searchQuery, appFilter) {
                                apps.filter { app ->
                                    appFilterMatches(app, appFilter) &&
                                        (searchQuery.isBlank() ||
                                            app.appName.contains(searchQuery, ignoreCase = true) ||
                                            app.packageName.contains(searchQuery, ignoreCase = true))
                                }
                            }

                            if (isLoadingApps) {
                                val shimmer = rememberShimmerBrush()
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = statusBarPad + 208.dp, start = 16.dp, end = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    repeat(6) {
                                        LiquidSkeletonCard(brush = shimmer)
                                    }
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
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    itemsIndexed(
                                        items = filteredApps,
                                        key = { _, app -> app.packageName }
                                    ) { index, app ->
                                        AppItemGlassRow(
                                            hazeState = bgHazeState,
                                            blurRadiusDp = dynamicBlurDp,
                                            app = app,
                                            motionEnabled = bgConfig.motionEnabled && revealWindow,
                                            revealIndex = index,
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
LiquidNotice.show("未找到应用：$pkg")
                                    }
                                }
                            )
                        }
                    }

                    // 顶层悬浮玻璃控制台（独立于 .haze(state = bgHazeState) 之外，避免自身被模糊遮挡）
                    if (mainTab == 0) {
                        val filteredCount = remember(apps, searchQuery, appFilter) {
                            apps.count { app ->
                                appFilterMatches(app, appFilter) &&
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
                                hazeState = bgHazeState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(188.dp)
                                    .staggeredReveal(
                                        index = 0,
                                        enabled = bgConfig.motionEnabled,
                                        distanceDp = -14f,
                                        durationMs = 480
                                    ),
                                shape = RoundedCornerShape(26.dp),
                                cornerRadiusDp = 26.dp,
                                blurRadius = (bgConfig.blurStrengthDp + 4f).dp,
                                tintAlpha = 0.12f,
                                sheen = bgConfig.motionEnabled
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 16.dp)
                                ) {
                                    val animatedCount by animateIntAsState(
                                        targetValue = filteredCount,
                                        animationSpec = tween(460, easing = FastOutSlowInEasing),
                                        label = "loaded_count"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(11.dp))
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
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(9.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Liquid AppOps",
                                                color = LiquidPalette.TextPrimary,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.2.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("权限中枢 · ${animatedCount} 个应用")
                                                    if (showFps) append(" · ${currentFps} FPS")
                                                },
                                                color = LiquidPalette.TextMuted,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.10f))
                                                .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                                                .liquidPress { showAppearanceSheet = true }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Palette,
                                                contentDescription = "更换背景",
                                                tint = LiquidPalette.CyanGlow,
                                                modifier = Modifier.size(16.dp)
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
                                                .background(rootColor.copy(alpha = 0.14f))
                                                .border(1.dp, rootColor.copy(alpha = 0.45f), CircleShape)
                                                .clickable {
                                                    scope.launch {
                                                        val ok = RootAppOpsRepository.checkRootAvailable()
                                                        hasRoot = ok
                                                        if (ok) {
LiquidNotice.success("ROOT 权限已连接")
                                                        } else {
LiquidNotice.error("未获取到 Root，请在 KernelSU / Magisk 里授予本应用权限")
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(rootColor)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = rootText,
                                                color = rootColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.weight(1f))

                                    val searchBorder by animateColorAsState(
                                        targetValue = if (searchFocused) {
                                            LiquidPalette.CyanGlow.copy(alpha = 0.85f)
                                        } else {
                                            Color.White.copy(alpha = 0.25f)
                                        },
                                        animationSpec = tween(LiquidMotion.BaseMs),
                                        label = "search_border"
                                    )
                                    val searchFill by animateColorAsState(
                                        targetValue = if (searchFocused) {
                                            LiquidPalette.CyanGlow.copy(alpha = 0.12f)
                                        } else {
                                            Color.White.copy(alpha = 0.10f)
                                        },
                                        animationSpec = tween(LiquidMotion.BaseMs),
                                        label = "search_fill"
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(searchFill)
                                            .border(
                                                1.dp,
                                                searchBorder,
                                                RoundedCornerShape(13.dp)
                                            )
                                            .padding(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = LiquidPalette.CyanGlow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "搜索应用名称或包名...",
                                                    color = LiquidPalette.TextMuted,
                                                    fontSize = 13.sp,
                                                    maxLines = 1
                                                )
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = LiquidPalette.TextPrimary,
                                                    fontSize = 13.sp
                                                ),
                                                cursorBrush = SolidColor(LiquidPalette.CyanGlow),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .onFocusChanged { searchFocused = it.isFocused }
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

                                    SegmentedFilter(
                                        options = listOf("全部", "用户", "系统"),
                                        selectedIndex = appFilter,
                                        onChange = { appFilter = it }
                                    )
                                }
                            }
                        }
                    } else {
                        BehaviorMonitorTopConsole(
                            bgHazeState = bgHazeState,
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
                            .padding(bottom = navBarPad + 12.dp, start = 58.dp, end = 58.dp)
                    ) {
                        LiquidGlassCard(
                            hazeState = bgHazeState,
                            shape = CircleShape,
                            cornerRadiusDp = 32.dp,
                            blurRadius = (bgConfig.blurStrengthDp + 4f).dp,
                            tintAlpha = 0.10f,
                            accentGlow = if (mainTab == 0) LiquidPalette.CyanGlow else LiquidPalette.EmeraldGlow,
                            sheen = bgConfig.motionEnabled,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NavPillTrack(
                                mainTab = mainTab,
                                motionEnabled = bgConfig.motionEnabled,
                                onSelectTab = { tab ->
                                    mainTab = tab
                                    if (tab == 1) {
                                        scope.launch {
                                            BehaviorMonitorRepository.runFullProbeScan(context, apps, true)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                // 单应用权限详情页
                val categories = remember(appOpsList) {
                    listOf("全部") + appOpsList.map { it.category }.distinct()
                }
                // 刷新后如果当前分类已经没有条目了，退回「全部」，避免出现空白页
                LaunchedEffect(categories) {
                    if (selectedCategory !in categories) selectedCategory = "全部"
                }
                val visibleOps = remember(appOpsList, selectedCategory) {
                    if (selectedCategory == "全部") appOpsList else appOpsList.filter { it.category == selectedCategory }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LiquidWallpaperBackground(
                            config = bgConfig,
                            modifier = Modifier
                                .fillMaxSize()
                                .haze(state = bgHazeState)
                        )

                        if (isLoadingOps) {
                            val shimmer = rememberShimmerBrush()
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = statusBarPad + 22.dp + detailHeaderHeight, start = 16.dp, end = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                repeat(5) {
                                    LiquidSkeletonCard(brush = shimmer)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    top = statusBarPad + 22.dp + detailHeaderHeight,
                                    bottom = navBarPad + 28.dp,
                                    start = 16.dp,
                                    end = 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(
                                    items = visibleOps,
                                    key = { _, op -> op.opName }
                                ) { index, op ->
                                    AppOpGlassItemCard(
                                        hazeState = bgHazeState,
                                        blurRadiusDp = dynamicBlurDp,
                                        item = op,
                                        motionEnabled = bgConfig.motionEnabled && revealWindow,
                                        revealIndex = index,
                                        onSelectMode = { newMode ->
                                            scope.launch {
                                                val result = RootAppOpsRepository.setAppOpModeDetailed(
                                                    currentApp.packageName,
                                                    op.opName,
                                                    newMode
                                                )
                                                // 无论成败都以系统回读结果为准重绘，不做“乐观更新”
                                                appOpsList = RootAppOpsRepository.getAppOpsForPackage(currentApp.packageName)
                                                val toast = when {
                                                    result.ok && result.detail == "已生效" -> "已生效"
                                                    result.ok -> result.detail
                                                    result.unsupported -> "这台机型不支持该 AppOp，请到系统权限页设置"
                                                    else -> result.detail.ifBlank { "写入失败" }
                                                }
if (result.ok) LiquidNotice.success(toast) else LiquidNotice.error(toast)
                                                if (result.unsupported && !isMiuiFamily()) {
                                                    openAppSystemSettings(context, currentApp.packageName)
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
                                                LiquidNotice.error("这台设备没有直接跳转该设置页的入口")
                                            }
                                        },
                                        onOpenVendorSettings = {
                                            if (!openMiuiAutostart(context, currentApp.packageName)) {
                                                LiquidNotice.error("没找到系统自启动管理页，已退回应用详情")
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
                            // 顶栏高度随内容（字体大小、长包名）变化，量出来再给列表留位，
                            // 避免写死数值不是压住列表就是空一大截
                            .onGloballyPositioned { coordinates ->
                                val measured = with(density) { coordinates.size.height.toDp() }
                                if (measured > 0.dp) detailHeaderHeight = measured
                            }
                    ) {
                        LiquidGlassCard(
                            hazeState = bgHazeState,
                            shape = RoundedCornerShape(24.dp),
                            cornerRadiusDp = 24.dp,
                            blurRadius = (bgConfig.blurStrengthDp + 4f).dp,
                            tintAlpha = 0.13f,
                            sheen = bgConfig.motionEnabled,
                            sheenOffsetMs = 400,
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredReveal(
                                    index = 0,
                                    enabled = bgConfig.motionEnabled,
                                    distanceDp = -14f,
                                    durationMs = 460
                                )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    GlassIconButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "返回",
                                        tint = LiquidPalette.TextPrimary,
                                        onClick = { selectedApp = null }
                                    )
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
                                    GlassIconButton(
                                        icon = Icons.Rounded.Refresh,
                                        contentDescription = "刷新权限状态",
                                        tint = LiquidPalette.CyanGlow,
                                        onClick = { openAppDetails(currentApp, resetCategory = false) }
                                    )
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
LiquidNotice.success("已忽略 $count 项高敏后台与剪贴板权限")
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
            enter = fadeIn(tween(200)) +
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { it / 12 }
                ) +
                scaleIn(initialScale = 0.93f, animationSpec = tween(260)),
            exit = fadeOut(tween(150)) +
                slideOutVertically(tween(190)) { it / 14 } +
                scaleOut(targetScale = 0.95f, animationSpec = tween(190))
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
                    hazeState = bgHazeState,
                    shape = RoundedCornerShape(28.dp),
                    cornerRadiusDp = 28.dp,
                    blurRadius = 32.dp,
                    tintAlpha = 0.16f,
                    sheen = bgConfig.motionEnabled,
                    sheenOffsetMs = 2200,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .heightIn(max = 620.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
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

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "液态动效",
                                    color = LiquidPalette.TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "列表入场 · 按压回弹 · 玻璃高光扫掠",
                                    color = LiquidPalette.TextMuted,
                                    fontSize = 10.5.sp
                                )
                            }
                            FilterPill(
                                label = if (bgConfig.motionEnabled) "已开启" else "已关闭",
                                selected = bgConfig.motionEnabled,
                                onClick = {
                                    val next = !bgConfig.motionEnabled
                                    bgConfig = bgConfig.copy(motionEnabled = next)
                                    BackgroundPreferences.saveMotionEnabled(context, next)
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "实时帧率",
                                    color = LiquidPalette.TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "排查掉帧时打开，显示在顶栏副标题里",
                                    color = LiquidPalette.TextMuted,
                                    fontSize = 10.5.sp
                                )
                            }
                            FilterPill(
                                label = if (showFps) "显示中" else "隐藏",
                                selected = showFps,
                                onClick = { showFps = !showFps }
                            )
                        }
                    }
                }
            }
        }

        // 应用内浮层提示（替代系统 Toast），浮在导航栏之上
        LiquidNoticeHost(
            modifier = Modifier.align(Alignment.BottomCenter),
            bottomPadding = navBarPad + 88.dp
        )
    }
}

/**
 * 底部导航胶囊：选中态是一块真正在滑动的玻璃指示器（Canvas 绘制），
 * 而不是两个静态色块切换 —— 这是"会呼吸的液态玻璃"最直观的一处。
 */
@Composable
private fun NavPillTrack(
    mainTab: Int,
    motionEnabled: Boolean,
    onSelectTab: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val indicator by animateFloatAsState(
        targetValue = mainTab.toFloat(),
        animationSpec = if (motionEnabled) {
            spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
        } else {
            tween(durationMillis = 0)
        },
        label = "nav_indicator_offset"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val slot = size.width / 2f
            val left = indicator.coerceIn(0f, 1f) * slot
            val accent = lerp(
                LiquidPalette.CyanGlow,
                LiquidPalette.EmeraldGlow,
                indicator.coerceIn(0f, 1f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.22f),
                        accent.copy(alpha = 0.07f)
                    ),
                    start = Offset(left, 0f),
                    end = Offset(left + slot, size.height)
                ),
                topLeft = Offset(left, 0f),
                size = Size(slot, size.height),
                cornerRadius = CornerRadius(size.height / 2f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.38f),
                        Color.White.copy(alpha = 0.06f)
                    ),
                    startY = 0f,
                    endY = size.height
                ),
                topLeft = Offset(left, 0f),
                size = Size(slot, size.height),
                cornerRadius = CornerRadius(size.height / 2f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            BottomNavPillItem(
                label = "权限控制",
                icon = Icons.Rounded.Apps,
                selected = mainTab == 0,
                accentColor = LiquidPalette.CyanGlow,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectTab(0)
                },
                modifier = Modifier.weight(1f)
            )
            BottomNavPillItem(
                label = "行为监测",
                icon = Icons.Rounded.Radar,
                selected = mainTab == 1,
                accentColor = LiquidPalette.EmeraldGlow,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectTab(1)
                },
                modifier = Modifier.weight(1f)
            )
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
    val iconTint by animateColorAsState(
        targetValue = if (selected) accentColor else LiquidPalette.TextSecondary,
        animationSpec = tween(LiquidMotion.BaseMs),
        label = "nav_icon_tint"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) LiquidPalette.TextPrimary else LiquidPalette.TextSecondary,
        animationSpec = tween(LiquidMotion.BaseMs),
        label = "nav_label_color"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "nav_icon_scale"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = labelColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

/** 统一的玻璃圆形小按钮：有底色、有描边、按下会弹性回缩。 */
@Composable
private fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    sizeDp: Int = 34,
    iconSizeDp: Int = 17,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            .liquidPress(scaleDown = 0.92f, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSizeDp.dp)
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
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            LiquidPalette.CyanGlow.copy(alpha = 0.35f),
                            LiquidPalette.VioletGlow.copy(alpha = 0.35f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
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
    motionEnabled: Boolean = true,
    revealIndex: Int = 0,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(18.dp),
        cornerRadiusDp = 18.dp,
        blurRadius = blurRadiusDp,
        tintAlpha = 0.06f,
        // 滚动列表里的行不做实时模糊，见 LiquidGlassCard 的 blur 参数说明
        blur = false,
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(index = revealIndex, enabled = motionEnabled)
            .liquidPress(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(app = app, sizeDp = 40)
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    color = LiquidPalette.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = app.packageName,
                    color = LiquidPalette.TextMuted.copy(alpha = 0.55f),
                    fontSize = 10.5.sp,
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
                tint = LiquidPalette.TextMuted.copy(alpha = 0.42f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** 分段筛选：三档玻璃滑块，比一个「仅第三方」开关更好懂，也更有质感。 */
@Composable
private fun SegmentedFilter(
    options: List<String>,
    selectedIndex: Int,
    onChange: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val position by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "segmented_position"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val slot = size.width / options.size
            val left = position.coerceIn(0f, (options.size - 1).toFloat()) * slot
            val inset = 2.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        LiquidPalette.CyanGlow.copy(alpha = 0.10f)
                    ),
                    startY = 0f,
                    endY = size.height
                ),
                topLeft = Offset(left + inset, inset),
                size = Size(slot - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(size.height / 2f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(left + inset, inset),
                size = Size(slot - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(size.height / 2f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) LiquidPalette.TextPrimary else LiquidPalette.TextMuted.copy(alpha = 0.7f),
                    animationSpec = tween(200),
                    label = "segmented_text_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onChange(index)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun appFilterMatches(app: AppInfoItem, filter: Int): Boolean = when (filter) {
    1 -> !app.isSystemApp
    2 -> app.isSystemApp
    else -> true
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(LiquidMotion.BaseMs),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
        animationSpec = tween(LiquidMotion.BaseMs),
        label = "pill_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) LiquidPalette.TextPrimary else LiquidPalette.TextSecondary,
        animationSpec = tween(LiquidMotion.BaseMs),
        label = "pill_text"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "pill_scale"
    )

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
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
    motionEnabled: Boolean = true,
    revealIndex: Int = 0,
    onSelectMode: (OpMode) -> Unit,
    onOpenSystemManageFiles: () -> Unit,
    onOpenVendorSettings: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val modes = listOf(OpMode.ALLOW, OpMode.FOREGROUND, OpMode.IGNORE, OpMode.DENY)
    val vendorManaged = item.vendorManaged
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
        // 列表里每张卡片都跑一条无限循环的高光，等于每帧都在重绘，滚动时直接吃掉帧率
        sheen = false,
        sheenOffsetMs = 900 + (revealIndex % 4) * 700,
        blur = false,
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(index = revealIndex, enabled = motionEnabled)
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

            if (vendorManaged) {
                VendorOpEntryRow(onOpenVendorSettings = onOpenVendorSettings)
            } else {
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
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) activeColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                        animationSpec = tween(LiquidMotion.BaseMs),
                        label = "mode_bg_${mode.name}"
                    )
                    val pillBorder by animateColorAsState(
                        targetValue = if (isSelected) activeColor else Color.White.copy(alpha = 0.18f),
                        animationSpec = tween(LiquidMotion.BaseMs),
                        label = "mode_border_${mode.name}"
                    )
                    val pillText by animateColorAsState(
                        targetValue = if (isSelected) activeColor else LiquidPalette.TextSecondary,
                        animationSpec = tween(LiquidMotion.BaseMs),
                        label = "mode_text_${mode.name}"
                    )
                    val pillScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.03f else 1f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
                        label = "mode_scale_${mode.name}"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .clip(RoundedCornerShape(11.dp))
                            .background(pillBg)
                            .border(
                                width = 1.dp,
                                color = pillBorder,
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onSelectMode(mode)
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = pillText,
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
}

/**
 * 只有确认「这台 ROM 改不了这个 op」时，才把四个模式按钮换成这一整条窄行。
 * 整行可点，直接跳系统安全中心对应的页面。
 */
@Composable
private fun VendorOpEntryRow(onOpenVendorSettings: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LiquidPalette.AmberGlow.copy(alpha = 0.09f))
            .border(1.dp, LiquidPalette.AmberGlow.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
            .liquidPress(scaleDown = 0.985f, onClick = onOpenVendorSettings)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = LiquidPalette.AmberGlow,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = "本机型不支持修改 · 点此去系统安全中心",
            color = LiquidPalette.AmberGlow.copy(alpha = 0.92f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = LiquidPalette.AmberGlow.copy(alpha = 0.6f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun NoticeActionChip(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
            .liquidPress(scaleDown = 0.94f, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

private fun isMiuiFamily(): Boolean {
    val signature = (Build.MANUFACTURER + Build.BRAND + Build.DISPLAY + Build.PRODUCT).lowercase()
    return signature.contains("xiaomi") || signature.contains("redmi") ||
        signature.contains("poco") || signature.contains("miui") || signature.contains("hyperos")
}

private fun openMiuiAutostart(context: Context, packageName: String): Boolean {
    val candidates = listOf(
        Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            )
        ),
        Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.permissions.PermissionsEditorActivity"
            )
        ).putExtra("extra_pkgname", packageName)
    )
    for (intent in candidates) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return true
        } catch (_: Exception) {
            // 试下一个入口
        }
    }
    return openAppSystemSettings(context, packageName)
}

private fun openAppSystemSettings(context: Context, packageName: String): Boolean {
    return try {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (_: Exception) {
        false
    }
}
