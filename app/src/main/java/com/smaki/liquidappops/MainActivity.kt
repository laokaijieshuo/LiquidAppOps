package com.smaki.liquidappops

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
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
                    surface = Color(0xFF101828)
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
    val hazeState = remember { HazeState() }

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

    Box(modifier = Modifier.fillMaxSize()) {
        // Dynamic Aurora Background registered as Haze source
        LiquidAuroraBackground(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
        )

        val statusBarPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        AnimatedContent(
            targetState = selectedApp,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "screen_switch"
        ) { currentApp ->
            if (currentApp == null) {
                // App List Screen
                val filteredApps = remember(apps, searchQuery, showSystemApps) {
                    apps.filter { app ->
                        (showSystemApps || !app.isSystemApp) &&
                            (searchQuery.isBlank() ||
                                app.appName.contains(searchQuery, ignoreCase = true) ||
                                app.packageName.contains(searchQuery, ignoreCase = true))
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = statusBarPad + 12.dp, start = 16.dp, end = 16.dp)
                ) {
                    // Header Glass Card
                    LiquidGlassCard(
                        hazeState = hazeState,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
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
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Liquid AppOps",
                                            color = LiquidPalette.TextPrimary,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Android 13 / MIUI 14 液态玻璃权限控制器",
                                            color = LiquidPalette.TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                // Root Status Pill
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
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(rootColor.copy(alpha = 0.22f))
                                        .border(1.dp, rootColor.copy(alpha = 0.65f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = rootText,
                                        color = rootColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Search Input
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Text("搜索应用名称或包名...", color = LiquidPalette.TextMuted, fontSize = 14.sp)
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = LiquidPalette.CyanGlow)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, tint = LiquidPalette.TextSecondary)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = LiquidPalette.TextPrimary,
                                    unfocusedTextColor = LiquidPalette.TextPrimary,
                                    focusedBorderColor = LiquidPalette.CyanGlow.copy(alpha = 0.7f),
                                    unfocusedBorderColor = LiquidPalette.GlassBorderSubtle,
                                    focusedContainerColor = Color(0x22000000),
                                    unfocusedContainerColor = Color(0x18000000)
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "共 ${filteredApps.size} 个应用",
                                    color = LiquidPalette.TextMuted,
                                    fontSize = 12.sp
                                )
                                FilterPill(
                                    label = if (showSystemApps) "已含系统应用" else "仅第三方应用",
                                    selected = showSystemApps,
                                    onClick = { showSystemApps = !showSystemApps }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isLoadingApps) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LiquidPalette.CyanGlow)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = navBarPad + 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                LiquidGlassCard(
                                    hazeState = hazeState,
                                    shape = RoundedCornerShape(20.dp),
                                    blurRadius = 18.dp,
                                    tintAlpha = 0.13f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openAppDetails(app) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.radialGradient(
                                                        listOf(
                                                            LiquidPalette.CyanGlow.copy(alpha = 0.35f),
                                                            LiquidPalette.VioletGlow.copy(alpha = 0.25f)
                                                        )
                                                    )
                                                )
                                                .border(1.dp, LiquidPalette.GlassBorderBright, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = app.appName.take(1).uppercase(),
                                                color = LiquidPalette.TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                        }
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
                                            Text(
                                                text = app.packageName,
                                                color = LiquidPalette.TextMuted,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (app.isSystemApp) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0x28FBBF24))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text("系统", color = LiquidPalette.AmberGlow, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // AppOps Detail Screen
                val categories = remember(appOpsList) {
                    listOf("全部") + appOpsList.map { it.category }.distinct()
                }
                val visibleOps = remember(appOpsList, selectedCategory) {
                    if (selectedCategory == "全部") appOpsList else appOpsList.filter { it.category == selectedCategory }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = statusBarPad + 12.dp, start = 16.dp, end = 16.dp)
                ) {
                    // Top Detail Glass Card
                    LiquidGlassCard(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = { selectedApp = null },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x24FFFFFF))
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "返回",
                                        tint = LiquidPalette.TextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentApp.appName,
                                        color = LiquidPalette.TextPrimary,
                                        fontSize = 17.sp,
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
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x24FFFFFF))
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = LiquidPalette.CyanGlow)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // One-click Privacy Hardening Button
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                LiquidPalette.CyanGlow.copy(alpha = 0.32f),
                                                LiquidPalette.VioletGlow.copy(alpha = 0.32f)
                                            )
                                        )
                                    )
                                    .border(1.dp, LiquidPalette.GlassBorderBright, RoundedCornerShape(14.dp))
                                    .clickable {
                                        scope.launch {
                                            val count = RootAppOpsRepository.applyPrivacyHardeningPreset(currentApp.packageName)
                                            Toast.makeText(context, "已忽略 $count 项高敏后台与剪贴板权限", Toast.LENGTH_SHORT).show()
                                            appOpsList = RootAppOpsRepository.getAppOpsForPackage(currentApp.packageName)
                                        }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = LiquidPalette.CyanGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "一键防毒瘤预设（忽略剪贴板 / 后台运行 / 唤醒锁）",
                                        color = LiquidPalette.TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Category Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isLoadingOps) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LiquidPalette.CyanGlow)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = navBarPad + 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleOps, key = { it.opName }) { op ->
                                AppOpGlassItemCard(
                                    hazeState = hazeState,
                                    item = op,
                                    onSelectMode = { newMode ->
                                        scope.launch {
                                            val ok = RootAppOpsRepository.setAppOpMode(currentApp.packageName, op.opName, newMode)
                                            if (ok) {
                                                appOpsList = appOpsList.map {
                                                    if (it.opName == op.opName) it.copy(mode = newMode) else it
                                                }
                                            } else {
                                                Toast.makeText(context, "修改失败，请检查 Root 授权", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val bgColor = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.28f) else Color(0x1EFFFFFF)
    val borderColor = if (selected) LiquidPalette.CyanGlow.copy(alpha = 0.8f) else LiquidPalette.GlassBorderSubtle
    val textColor = if (selected) LiquidPalette.TextPrimary else LiquidPalette.TextSecondary

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = label, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AppOpGlassItemCard(
    hazeState: HazeState,
    item: AppOpItem,
    onSelectMode: (OpMode) -> Unit
) {
    val modes = listOf(OpMode.ALLOW, OpMode.FOREGROUND, OpMode.IGNORE, OpMode.DENY)

    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(20.dp),
        blurRadius = 18.dp,
        tintAlpha = 0.14f,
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
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = item.opName,
                        color = LiquidPalette.CyanGlow.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x22FFFFFF))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(text = item.category, color = LiquidPalette.TextSecondary, fontSize = 10.sp)
                }
            }

            if (item.lastAccessInfo.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.lastAccessInfo,
                    color = LiquidPalette.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Selector Row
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) activeColor.copy(alpha = 0.28f) else Color(0x16FFFFFF))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) activeColor else LiquidPalette.GlassBorderSubtle,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (isSelected) activeColor else LiquidPalette.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
