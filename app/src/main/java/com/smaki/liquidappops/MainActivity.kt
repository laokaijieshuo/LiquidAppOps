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
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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
     * MIUI / HyperOS 默认可能把第三方应用按 60Hz 合成，即使系统已经解锁 120Hz。
     * 这里选「与当前分辨率相同、刷新率最高」的 display mode 交给 WindowManager，
     * 让系统按这个 mode 排帧。只改刷新率偏好，不动任何界面与动画。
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

/**
 * 排版比例（参考 iOS 26 的 SF/PingFang 层级）：字号少而准，靠字重和「墨/钛」两级颜色拉开层次。
 * 之前字号都挤在 10–14sp，标题只比正文大 1.5sp —— 这就是"排版烂"的根子。
 */
private object AppType {
    val LargeTitle = TextStyle(fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, lineHeight = 33.sp)
    val Title = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp, lineHeight = 26.sp)
    val Section = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp)
    val CardTitle = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp, lineHeight = 22.sp)
    val Body = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 21.sp)
    val Subhead = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp)
    val Caption = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp)
    val Footnote = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp)
    val Mono = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 0.2.sp
    )
}

@Composable
fun LiquidAppOpsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bgHazeState = remember { HazeState() }
    val topBarHazeState = remember { HazeState() }

    var bgConfig by remember { mutableStateOf(BackgroundPreferences.loadConfig(context)) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showPermissionBrowser by remember { mutableStateOf(false) }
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
    // 「按权限查看」的状态提升到这里：从它点进应用详情再返回时，仍在原来的分类/权限上
    val permissionBrowserState = remember { PermissionBrowserState() }
    var returnToPermissionBrowser by remember { mutableStateOf(false) }
    var pendingReopenBrowser by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    // 详情页顶栏卡片的「底边位置」（相对屏幕顶部，像素）。用底边而不是高度，
    // 才能把状态栏、外边距都算进去，避免列表第一项压到卡片上。
    var detailHeaderBottomPx by remember { mutableIntStateOf(0) }
    val detailListTop = if (detailHeaderBottomPx > 0) {
        with(density) { detailHeaderBottomPx.toDp() } + 16.dp
    } else {
        210.dp
    }

    var selectedApp by remember { mutableStateOf<AppInfoItem?>(null) }
    // 退出详情时 selectedApp 会立刻变成 null，但覆盖层还要滑出去，
    // 所以单独记住"最后打开的应用"，保证退场动画里内容还在。
    var lastDetailApp by remember { mutableStateOf<AppInfoItem?>(null) }
    LaunchedEffect(selectedApp) {
        if (selectedApp != null) lastDetailApp = selectedApp
    }
    var appOpsList by remember { mutableStateOf<List<AppOpItem>>(emptyList()) }
    var isLoadingOps by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("全部") }

    // 列表滚动位置提到页面切换之外保存：返回列表时不会跳回顶部重排一遍
    val appListState = rememberLazyListState()
    val detailListState = rememberLazyListState()

    // 大标题顶栏：滑过一段距离才收起（阈值+滞回，不会一像素就弹走），回顶部才放出来。
    // 收起时列表的顶部留白同步收回，所以不会出现空白带。
    var headerCollapsed by remember { mutableStateOf(false) }
    val headerCollapse by animateFloatAsState(
        targetValue = if (headerCollapsed) 1f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "header_collapse"
    )
    var detailHeaderCollapsed by remember { mutableStateOf(false) }
    val detailCollapse by animateFloatAsState(
        targetValue = if (detailHeaderCollapsed) 1f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "detail_header_collapse"
    )
    LaunchedEffect(Unit) {
        snapshotFlow {
            appListState.firstVisibleItemIndex to appListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (!headerCollapsed) {
                // 真正滑过第一张卡片、又往下 80px 才收（约 180px），不灵敏
                if (index >= 1 && offset > 80) headerCollapsed = true
            } else if (index == 0 && offset < 20) {
                headerCollapsed = false
            }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow {
            detailListState.firstVisibleItemIndex to detailListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (!detailHeaderCollapsed) {
                if (index >= 1 && offset > 70) detailHeaderCollapsed = true
            } else if (index == 0 && offset < 16) {
                detailHeaderCollapsed = false
            }
        }
    }
    // 换一个应用就回到顶部、重新展开
    LaunchedEffect(lastDetailApp?.packageName) {
        detailHeaderCollapsed = false
        detailListState.scrollToItem(0)
    }

    // 入场动画只在进入页面后的 0.9 秒内播放。之后滚动新绑定的行直接出现，
    // 不再各自起一条 alpha 动画（那会让每行都单独离屏合成，滚动时很吃帧）。
    var revealWindow by remember { mutableStateOf(true) }
    LaunchedEffect(selectedApp?.packageName) {
        if (selectedApp != null) {
            revealWindow = true
            delay(900)
            revealWindow = false
        } else {
            // 返回列表时不再重播入场动画：否则整屏重新淡入，看起来像又扫了一遍应用列表
            revealWindow = false
        }
    }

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
        // 普通列表进入详情时，不保留"返回权限查看弹窗"的意图（由弹窗入口另行设置）
        returnToPermissionBrowser = false
        selectedApp = app
        // 刷新时保留当前分类，只有真正切换到另一个应用才回到「全部」
        if (resetCategory) selectedCategory = "全部"
        isLoadingOps = true
        scope.launch {
            appOpsList = RootAppOpsRepository.getAppOpsForPackage(app.packageName)
            isLoadingOps = false
        }
    }

    fun closeAppDetail() {
        selectedApp = null
        if (returnToPermissionBrowser) {
            pendingReopenBrowser = true
        }
    }

    // 详情滑出后再把「按权限查看」弹窗接回来，保留之前选中的分类和权限
    LaunchedEffect(selectedApp, pendingReopenBrowser) {
        if (selectedApp == null && pendingReopenBrowser) {
            delay(300)
            showPermissionBrowser = true
            pendingReopenBrowser = false
        }
    }

    BackHandler(enabled = showAppearanceSheet || showPermissionBrowser || selectedApp != null || mainTab != 0) {
        when {
            showAppearanceSheet -> showAppearanceSheet = false
            selectedApp != null -> closeAppDetail()
            showPermissionBrowser -> {
                showPermissionBrowser = false
                returnToPermissionBrowser = false
            }
            mainTab != 0 -> mainTab = 0
        }
    }

    val statusBarPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dynamicBlurDp = bgConfig.blurStrengthDp.dp
    // 收起大标题后，列表顶部留白同步缩小（平滑过渡）
    val listTopPad = (statusBarPad + 232.dp) - ((statusBarPad + 232.dp) - (statusBarPad + 14.dp)) * headerCollapse
    val detailTopPad = detailListTop - (detailListTop - (statusBarPad + 14.dp)) * detailCollapse

    Box(modifier = Modifier.fillMaxSize()) {
        // 壁纸固定在最底层：转场时只有列表和详情在动，背景纹丝不动
        LiquidWallpaperBackground(
            config = bgConfig,
            modifier = Modifier.fillMaxSize()
        )

        // 进出应用用「整屏平移」而不是交叉淡化：两个页面全程都是不透明的，
        // 一左一右恰好拼满屏幕，任何一帧都不会露出底色，也不会出现半透明叠加。
        // 列表页常驻在底层，详情页作为覆盖层滑进来。
        // 这样任何一帧屏幕都是被填满的：左边露出的是同一个列表页，不会出现
        // "两页各带一份壁纸、中间露底色" 的黑缝和残影。
        // 进详情时列表整体向左推出、详情从右侧推进；返回时反向。
        val listShift by animateFloatAsState(
            targetValue = if (selectedApp != null) 1f else 0f,
            animationSpec = tween(300, easing = FastOutSlowInEasing),
            label = "list_shift"
        )
        val screenWidthPx = with(density) {
            androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = -listShift * screenWidthPx }
        ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 底层与滚动列表容器（作为顶栏与底栏的 Haze 实时折射采样源）
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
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
                                        .padding(top = listTopPad, start = 16.dp, end = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    repeat(6) {
                                        LiquidSkeletonCard(brush = shimmer)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = appListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        top = listTopPad,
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
                                            // 列表行数量多，模糊半径压到 14dp：视觉上几乎一致，
                                            // 但每帧的模糊开销大约少一半
                                            blurRadiusDp = minOf(dynamicBlurDp, 14.dp),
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

                    // 顶层悬浮玻璃控制台（独立于 .haze(state = topBarHazeState) 之外，避免自身被模糊遮挡）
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
                                // Haze 的模糊层有时会从卡片下边缘漏出一条不会动的糊带，裁掉
                                .clipToBounds()
                                // 收起：整块顶栏向上让位并淡出（列表留白同时收回）
                                .graphicsLayer {
                                    translationY = -headerCollapse * (statusBarPad.toPx() + 232.dp.toPx())
                                    alpha = 1f - headerCollapse
                                }
                        ) {
                            LiquidGlassCard(
                                hazeState = topBarHazeState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(212.dp)
                                    .staggeredReveal(
                                        index = 0,
                                        enabled = bgConfig.motionEnabled,
                                        distanceDp = -14f,
                                        durationMs = 480
                                    ),
                                shape = RoundedCornerShape(28.dp),
                                cornerRadiusDp = 28.dp,
                                blurRadius = (bgConfig.blurStrengthDp + 4f).dp,
                                tintAlpha = 0.12f,
                                sheen = bgConfig.motionEnabled,
                                // 顶栏压在滚动内容上：用深色实底代替"模糊内容"，
                                // 否则 Haze 会从卡片下边缘漏出一条不会动的糊带
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 18.dp, vertical = 14.dp)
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
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(9.dp))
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
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        // 工具栏一行只放小标（署名）和动作；大标题另起一行，像 iOS 的大标题导航
                                        Text(
                                            text = "权限中枢 · ${animatedCount} 个应用",
                                            color = LiquidPalette.TextMuted,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                                .liquidPress { showAppearanceSheet = true }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Palette,
                                                contentDescription = "更换背景",
                                                tint = LiquidPalette.TextPrimary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                                .liquidPress { showPermissionBrowser = true }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Security,
                                                contentDescription = "按权限查看",
                                                tint = LiquidPalette.TextPrimary,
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

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Liquid AppOps",
                                        color = LiquidPalette.TextPrimary,
                                        style = AppType.LargeTitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
                                            .height(44.dp)
                                            .clip(CircleShape)
                                            .background(searchFill)
                                            .border(
                                                1.dp,
                                                searchBorder,
                                                CircleShape
                                            )
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = LiquidPalette.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "搜索应用名称或包名...",
                                                    color = LiquidPalette.TextMuted,
                                                    fontSize = 15.sp,
                                                    maxLines = 1
                                                )
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = LiquidPalette.TextPrimary,
                                                    fontSize = 15.sp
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
                            .padding(bottom = navBarPad + 12.dp, start = 58.dp, end = 58.dp)
                    ) {
                        LiquidGlassCard(
                            hazeState = topBarHazeState,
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
                                motionEnabled = bgConfig.motionEnabled && revealWindow,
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
        }

        // 详情页覆盖层：从右滑入，退出时滑回右边。列表始终在下面，所以画面不会露底。
        AnimatedVisibility(
            visible = selectedApp != null,
            enter = slideInHorizontally(
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) { it },
            exit = slideOutHorizontally(
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) { it }
        ) {
            val detailApp = lastDetailApp
            if (detailApp != null) {
                // 单应用权限详情页
                val categories = remember(appOpsList) {
                    listOf("全部") + appOpsList.map { it.category }.distinct()
                }
                // 刷新后如果当前分类已经没有条目了，退回「全部」，避免出现空白页
                LaunchedEffect(categories) {
                    if (selectedCategory !in categories) selectedCategory = "全部"
                }
                // 系统不认的权限（自启动/关联启动这类）不再一条条列出来 ——
                // 它们点了也改不了，只会干扰阅读。统一收进列表顶部的一个大按钮，
                // 点了直接去这个应用的系统详情页。
                val systemManagedOps = remember(appOpsList) {
                    appOpsList.filter { it.vendorManaged }
                }
                val editableOps = remember(appOpsList) {
                    appOpsList.filter { !it.vendorManaged }
                }
                val visibleOps = remember(editableOps, selectedCategory) {
                    if (selectedCategory == "全部") editableOps
                    else editableOps.filter { it.category == selectedCategory }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        if (isLoadingOps) {
                            val shimmer = rememberShimmerBrush()
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = detailTopPad, start = 16.dp, end = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                repeat(5) {
                                    LiquidSkeletonCard(brush = shimmer)
                                }
                            }
                        } else {
                            LazyColumn(
                                state = detailListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    top = detailTopPad,
                                    bottom = navBarPad + 28.dp,
                                    start = 16.dp,
                                    end = 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 系统管的权限收成一个大按钮，放在最前面（只在「全部」里出现）
                                if (systemManagedOps.isNotEmpty() && selectedCategory == "全部") {
                                    item(key = "system_managed_entry") {
                                        SystemManagedEntryRow(
                                            hazeState = bgHazeState,
                                            count = systemManagedOps.size,
                                            motionEnabled = bgConfig.motionEnabled && revealWindow,
                                            onClick = {
                                                if (!openAppSystemSettings(context, detailApp.packageName)) {
                                                    LiquidNotice.error("这台设备没有可打开的应用详情页")
                                                }
                                            }
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items = visibleOps,
                                    key = { _, op -> op.opName }
                                ) { index, op ->
                                    AppOpGlassItemCard(
                                        hazeState = bgHazeState,
                                        blurRadiusDp = minOf(dynamicBlurDp, 14.dp),
                                        item = op,
                                        motionEnabled = bgConfig.motionEnabled && revealWindow,
                                        revealIndex = index,
                                        onSelectMode = { newMode ->
                                            scope.launch {
                                                val result = RootAppOpsRepository.setAppOpModeDetailed(
                                                    detailApp.packageName,
                                                    op.opName,
                                                    newMode
                                                )
                                                // 无论成败都以系统回读结果为准重绘，不做“乐观更新”
                                                appOpsList = RootAppOpsRepository.getAppOpsForPackage(detailApp.packageName)
                                                val toast = when {
                                                    result.ok && result.detail == "已生效" -> "已生效"
                                                    result.ok -> result.detail
                                                    result.unsupported -> "这台机型不支持该 AppOp，请到系统权限页设置"
                                                    else -> result.detail.ifBlank { "写入失败" }
                                                }
if (result.ok) LiquidNotice.success(toast) else LiquidNotice.error(toast)
                                               if (result.unsupported) {
                                                   openAppSystemSettings(context, detailApp.packageName)
                                                }
                                            }
                                        },
                                        onOpenSystemManageFiles = {
                                            try {
                                                val intent = Intent(
                                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                                    Uri.parse("package:${detailApp.packageName}")
                                                )
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                                LiquidNotice.error("这台设备没有直接跳转该设置页的入口")
                                            }
                                        },
                                        onOpenVendorSettings = {
                                            // 点的是某个具体权限，就该去这个应用的权限页，
                                            // 而不是一律跳"自启动管理"（那是另一码事）
                                            if (!openAppSystemSettings(context, detailApp.packageName)) {
                                                LiquidNotice.error("这台设备没有可打开的应用权限页")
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
                            // Haze 的模糊层有时会从卡片下边缘漏出一条不会动的糊带，裁掉
                            .clipToBounds()
                            // 顶栏高度随内容（字体大小、长包名）变化，量它的底边再给列表留位，
                            // 避免写死数值不是压住列表就是空一大截
                            .onGloballyPositioned { coordinates ->
                                // 用布局高度 + 固定顶距算底边：不用 boundsInRoot，
                                // 否则收起时 graphicsLayer 的位移会把测量值带歪
                                val topPx = with(density) { (statusBarPad + 10.dp).toPx() }
                                val bottom = (topPx + coordinates.size.height).toInt()
                                if (bottom > 0) detailHeaderBottomPx = bottom
                            }
                            .graphicsLayer {
                                translationY = -detailCollapse * detailHeaderBottomPx.toFloat()
                                alpha = 1f - detailCollapse
                            }
                    ) {
                        LiquidGlassCard(
                            hazeState = topBarHazeState,
                            shape = RoundedCornerShape(26.dp),
                            cornerRadiusDp = 26.dp,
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
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    GlassIconButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "返回",
                                        tint = LiquidPalette.TextPrimary,
                                        onClick = { closeAppDetail() }
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    AppIconBadge(app = detailApp, sizeDp = 44)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = detailApp.appName,
                                            color = LiquidPalette.TextPrimary,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.2).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${detailApp.packageName} · UID ${detailApp.uid}",
                                            color = LiquidPalette.TextMuted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    GlassIconButton(
                                        icon = Icons.Rounded.Refresh,
                                        contentDescription = "刷新权限状态",
                                        tint = LiquidPalette.CyanGlow,
                                        onClick = { openAppDetails(detailApp, resetCategory = false) }
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    LiquidPalette.CyanGlow.copy(alpha = 0.18f),
                                                    LiquidPalette.VioletGlow.copy(alpha = 0.18f)
                                                )
                                            )
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(16.dp))
                                        .clickable {
                                            scope.launch {
                                                val count = RootAppOpsRepository.applyPrivacyHardeningPreset(detailApp.packageName)
LiquidNotice.success("已忽略 $count 项高敏后台与剪贴板权限")
                                                appOpsList = RootAppOpsRepository.getAppOpsForPackage(detailApp.packageName)
                                            }
                                        }
                                        .padding(vertical = 11.dp, horizontal = 14.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = LiquidPalette.TextPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "一键防毒瘤（剪贴板 / 后台 / 唤醒锁 / 设备指纹 / 账户）",
                                        color = LiquidPalette.TextPrimary,
                                        fontSize = 13.5.sp,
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
            // 不做整块位移动画：那会看起来像"一大块灰色矩形往上滑"。改成淡入 + 轻微缩放。
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.97f, animationSpec = tween(170))
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.15f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showAppearanceSheet = false }
                    .padding(horizontal = 20.dp)
            ) {
                // 弹窗底板：用和其他玻璃卡片同一套「模糊底图 + 浅色罩」材质
                LiquidGlassCard(
                    hazeState = bgHazeState,
                    shape = RoundedCornerShape(28.dp),
                    cornerRadiusDp = 28.dp,
                    blurRadius = 24.dp,
                    tintAlpha = 0.12f,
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
                            GlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "关闭",
                                tint = LiquidPalette.TextPrimary,
                                sizeDp = 30,
                                iconSizeDp = 16,
                                onClick = { showAppearanceSheet = false }
                            )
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
                            Text("液态玻璃模糊强度", color = LiquidPalette.TextSecondary, fontSize = 12.sp)
                            Text(
                                "${bgConfig.blurStrengthDp.toInt()}",
                                color = LiquidPalette.CyanGlow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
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
                    }
                }
            }
        }

        // 按权限查看（从权限分类反查应用）
        AnimatedVisibility(
            visible = showPermissionBrowser,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.97f, animationSpec = tween(170))
        ) {
            PermissionBrowserSheet(
                apps = apps,
                appFilter = appFilter,
                state = permissionBrowserState,
                onDismiss = {
                    showPermissionBrowser = false
                    returnToPermissionBrowser = false
                },
                onOpenApp = { pkg ->
                    showPermissionBrowser = false
                    apps.firstOrNull { it.packageName == pkg }?.let { app ->
                        openAppDetails(app)
                        returnToPermissionBrowser = true
                    }
                }
            )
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
        shape = RoundedCornerShape(22.dp),
        cornerRadiusDp = 22.dp,
        blurRadius = blurRadiusDp,
        tintAlpha = 0.06f,
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(index = revealIndex, enabled = motionEnabled)
            .liquidPress(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(app = app, sizeDp = 44)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    color = LiquidPalette.TextPrimary,
                    style = AppType.CardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = app.packageName,
                    color = LiquidPalette.TextMuted.copy(alpha = 0.75f),
                    fontSize = 12.sp,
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
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text("系统", color = LiquidPalette.AmberGlow, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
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
            .height(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val slot = size.width / options.size
            val left = position.coerceIn(0f, (options.size - 1).toFloat()) * slot
            val inset = 2.dp.toPx()
            // iOS 26 的分段控件：选中项是一颗「墨色」胶囊，而不是彩色玻璃
            drawRoundRect(
                color = LiquidPalette.TextPrimary.copy(alpha = 0.92f),
                topLeft = Offset(left + inset, inset),
                size = Size(slot - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(size.height / 2f)
            )
        }
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) LiquidPalette.TextOnPrimary else LiquidPalette.TextMuted.copy(alpha = 0.85f),
                    animationSpec = tween(200),
                    label = "segmented_text_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // 这里必须关掉默认水波纹：它是矩形的，点一下就在选中项周围
                        // 留下一块白色方块（分段控件本身是胶囊，中间那段裁不到它）
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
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
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
        targetValue = if (selected) LiquidPalette.TextPrimary.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(LiquidMotion.BaseMs),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else Color.White.copy(alpha = 0.18f),
        animationSpec = tween(LiquidMotion.BaseMs),
        label = "pill_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) LiquidPalette.TextOnPrimary else LiquidPalette.TextSecondary,
        animationSpec = tween(LiquidMotion.BaseMs),
        label = "pill_text"
    )
    val scale by animateFloatAsState(
        targetValue = 1f,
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
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
        shape = RoundedCornerShape(22.dp),
        cornerRadiusDp = 22.dp,
        blurRadius = blurRadiusDp,
        tintAlpha = 0.09f,
        accentGlow = accentColor,
        sheen = motionEnabled,
        sheenOffsetMs = 900 + (revealIndex % 4) * 700,
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(index = revealIndex, enabled = motionEnabled)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = LiquidPalette.TextPrimary,
                        style = AppType.CardTitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.opName,
                        color = LiquidPalette.TextMuted,
                        style = AppType.Mono,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = item.category,
                        color = LiquidPalette.TextSecondary,
                        fontSize = 11.sp,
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
                    fontSize = 12.sp,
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

            Spacer(modifier = Modifier.height(12.dp))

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
                            .clip(RoundedCornerShape(13.dp))
                            .background(pillBg)
                            .border(
                                width = 1.dp,
                                color = pillBorder,
                                shape = RoundedCornerShape(13.dp)
                            )
                            .clickable {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onSelectMode(mode)
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = pillText,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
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
            text = "本机型不支持修改 · 点此打开该应用的权限页",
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

/**
 * 打开「这个应用自己的权限管理页」。
 *
 * 之前所有改不了的权限都跳去「自启动管理」，那是错的：用户点的是"后台弹出界面"、
 * "锁屏显示"这种具体权限，应该落在该应用的权限列表上，而不是另一个功能页。
 * 顺序：MIUI 应用权限页 → 系统应用详情页（兜底，所有 Android 都有）。
 */
private fun openAppPermissionSettings(context: Context, packageName: String): Boolean {
    val candidates = listOf(
        Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.permissions.PermissionsEditorActivity"
            )
        ).putExtra("extra_pkgname", packageName),
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        )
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
    return false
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

/** 列表顶部的大按钮：把系统不认的那几项权限收起来，统一点进应用详情页。 */
@Composable
private fun SystemManagedEntryRow(
    hazeState: HazeState,
    count: Int,
    motionEnabled: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(18.dp),
        cornerRadiusDp = 18.dp,
        blurRadius = 18.dp,
        tintAlpha = 0.08f,
        accentGlow = LiquidPalette.AmberGlow,
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(index = 0, enabled = motionEnabled)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .liquidPress(scaleDown = 0.985f, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(LiquidPalette.AmberGlow.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = LiquidPalette.AmberGlow,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$count 项权限由系统管理",
                    color = LiquidPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = "自启动 / 关联启动 / 锁屏显示等，需在系统里修改 · 点此打开应用详情",
                    color = LiquidPalette.TextMuted.copy(alpha = 0.65f),
                    fontSize = 10.5.sp,
                    maxLines = 2
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = LiquidPalette.AmberGlow.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * 「按权限查看」：从权限分类出发，列出该类下的操作，再反查哪些应用把这项设成了什么。
 * 点某个应用就跳到它的详情页。
 */
private class PermissionBrowserState {
    var category by mutableStateOf(RootAppOpsRepository.catalog.firstOrNull()?.category ?: "存储与媒体")
    var openedOp by mutableStateOf<RootAppOpsRepository.OpCatalogEntry?>(null)
    var loading by mutableStateOf(false)
    var result by mutableStateOf<Map<OpMode, List<String>>>(emptyMap())
}

@Composable
private fun PermissionBrowserSheet(
    apps: List<AppInfoItem>,
    appFilter: Int,
    state: PermissionBrowserState,
    onDismiss: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    // 状态放在外面（PermissionBrowserState），从应用详情返回时能原样回到之前那一层
    val category = state.category
    val openedOp = state.openedOp
    val loading = state.loading
    val result = state.result
    val scope = rememberCoroutineScope()
    val categories = remember { RootAppOpsRepository.catalog.map { it.category }.distinct() }
    val ops = remember(category) { RootAppOpsRepository.catalog.filter { it.category == category } }
    val nameOf = remember(apps) { apps.associate { it.packageName to it.appName } }
    // 主列表的「全部 / 用户 / 系统」筛选同样作用于这里列出的应用
    val allowedPackages = remember(apps, appFilter) {
        if (appFilter == 0) null
        else apps.filter { appFilterMatches(it, appFilter) }.map { it.packageName }.toSet()
    }
    val visibleResult = if (allowedPackages == null) {
        result
    } else {
        result.mapValues { (_, pkgs) -> pkgs.filter { it in allowedPackages } }
            .filterValues { it.isNotEmpty() }
    }
    val scopeLabel = when (appFilter) {
        1 -> "仅用户应用"
        2 -> "仅系统应用"
        else -> null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.15f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() }
            .padding(horizontal = 18.dp)
    ) {
        LiquidGlassCard(
            hazeState = HazeState(),
            shape = RoundedCornerShape(28.dp),
            cornerRadiusDp = 28.dp,
            blurRadius = 24.dp,
            tintAlpha = 0.12f,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (openedOp != null) {
                            GlassIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回",
                                tint = LiquidPalette.TextPrimary,
                                sizeDp = 28,
                                iconSizeDp = 15,
                                onClick = { state.openedOp = null }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = openedOp?.title ?: "按权限查看",
                            color = LiquidPalette.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        tint = LiquidPalette.TextPrimary,
                        sizeDp = 28,
                        iconSizeDp = 15,
                        onClick = onDismiss
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (openedOp == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterPill(
                                label = cat,
                                selected = category == cat,
                                onClick = { state.category = cat }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (scopeLabel != null) {
                        Text(
                            text = "只列出 $scopeLabel 的权限状态",
                            color = LiquidPalette.AmberGlow.copy(alpha = 0.85f),
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ops, key = { it.opName }) { entry ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .liquidPress(scaleDown = 0.985f) {
                                        state.openedOp = entry
                                        state.loading = true
                                        state.result = emptyMap()
                                        scope.launch {
                                            state.result = RootAppOpsRepository.appsForOp(entry.opName)
                                            state.loading = false
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        color = LiquidPalette.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.opName,
                                        color = LiquidPalette.CyanGlow.copy(alpha = 0.75f),
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = LiquidPalette.TextMuted.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = openedOp?.opName ?: "",
                        color = LiquidPalette.CyanGlow.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (loading) {
                        Box(modifier = Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LiquidPalette.CyanGlow, strokeWidth = 2.dp)
                        }
                    } else if (visibleResult.isEmpty()) {
                        Text(
                            text = if (scopeLabel != null) "当前筛选（${scopeLabel}）下没有应用把它设成非默认模式" else "没有任何应用把它设成非默认模式",
                            color = LiquidPalette.TextMuted,
                            fontSize = 12.sp
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            visibleResult.forEach { (mode, packages) ->
                                item(key = "head_${mode.name}") {
                                    Text(
                                        text = "${mode.label} · ${packages.size}",
                                        color = LiquidPalette.AmberGlow,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                                    )
                                }
                                items(packages, key = { "${mode.name}_$it" }) { pkg ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.04f))
                                            .liquidPress(scaleDown = 0.985f) { onOpenApp(pkg) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = nameOf[pkg] ?: pkg,
                                            color = LiquidPalette.TextPrimary,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = pkg,
                                            color = LiquidPalette.TextMuted.copy(alpha = 0.55f),
                                            fontSize = 9.5.sp,
                                            maxLines = 1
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
}