package com.omnicalc.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.omnicalc.app.data.AppMode
import com.omnicalc.app.data.ThemePreset
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.GuidesSheet
import com.omnicalc.app.ui.components.HistorySheet
import com.omnicalc.app.ui.components.LocalNotifier
import com.omnicalc.app.ui.components.MemorySheet
import com.omnicalc.app.ui.components.SettingsSheet
import com.omnicalc.app.ui.screens.*
import com.omnicalc.app.ui.theme.OmniCalcTheme
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import com.omnicalc.app.ui.theme.OmniIcons

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val settings by vm.settings.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (settings.themePreset) {
                ThemePreset.PAPER -> false
                ThemePreset.DYNAMIC -> systemDark
                else -> true
            }

            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                )
            }

            OmniCalcTheme(preset = settings.themePreset) {
                OmniCalcAppShell(vm)
            }
        }
    }
}

private fun modeIcon(mode: AppMode): ImageVector = when (mode) {
    AppMode.CALCULATOR -> OmniIcons.Calculate
    AppMode.GRAPH -> OmniIcons.ShowChart
    AppMode.PROGRAMMER -> OmniIcons.Memory
    AppMode.MATRIX -> OmniIcons.GridOn
    AppMode.STATS -> OmniIcons.BarChart
    AppMode.CONVERTER -> OmniIcons.SwapHoriz
    AppMode.CURRENCY -> OmniIcons.CurrencyExchange
    AppMode.FINANCE -> OmniIcons.AccountBalance
    AppMode.NUMBER_THEORY -> OmniIcons.Functions
    AppMode.CONSOLE -> OmniIcons.Terminal
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OmniCalcAppShell(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val mode by vm.currentMode.collectAsState()
    val settings by vm.settings.collectAsState()
    val history by vm.history.collectAsState()
    val memory by vm.memory.collectAsState()
    val isComputing by vm.isComputing.collectAsState()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val pillListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen || mode != AppMode.CALCULATOR) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            vm.selectMode(AppMode.CALCULATOR)
        }
    }

    val notify: (String) -> Unit = remember(snackbarHostState, scope) {
        { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    // Auto-scroll horizontal mode pill bar when mode changes (e.g. from drawer or shortcuts)
    LaunchedEffect(mode) {
        val idx = AppMode.entries.indexOf(mode)
        if (idx >= 0) pillListState.animateScrollToItem(idx)
    }

    var showHistory by remember { mutableStateOf(false) }
    var showMemory by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showGuides by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalNotifier provides notify) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(drawerContainerColor = cs.surfaceContainerLow, modifier = Modifier.width(304.dp)) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
                        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(cs.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("∞", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer)
                                }
                                Column {
                                    Text("OmniCalc", style = MaterialTheme.typography.headlineMedium)
                                    Text("Zero-limit math suite", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                        HorizontalDivider(color = cs.outlineVariant)
                        Spacer(Modifier.height(6.dp))
                        AppMode.entries.forEach { item ->
                            NavigationDrawerItem(
                                icon = { Icon(modeIcon(item), item.title) },
                                label = {
                                    Column {
                                        Text(item.title, fontWeight = FontWeight.Medium)
                                        Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    }
                                },
                                selected = mode == item,
                                onClick = {
                                    vm.selectMode(item)
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                            )
                        }
                        HorizontalDivider(color = cs.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))
                        NavigationDrawerItem(
                            icon = { Icon(OmniIcons.MenuBook, "Guides") },
                            label = {
                                Column {
                                    Text("Guides", fontWeight = FontWeight.Medium)
                                    Text("How to use every screen", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                            },
                            selected = showGuides,
                            onClick = {
                                showGuides = true
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = cs.background,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(14.dp),
                            containerColor = cs.surfaceContainerHighest,
                            contentColor = cs.onSurface
                        )
                    }
                },
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cs.background)
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { scope.launch { drawerState.open() } }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.Menu, "Modes Menu", tint = cs.onSurface)
                            }
                            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                                Text(
                                    mode.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = { showGuides = true }, modifier = Modifier.size(36.dp)) {
                                Icon(OmniIcons.MenuBook, "Guides", tint = cs.onSurfaceVariant)
                            }
                            IconButton(onClick = { showHistory = true }, modifier = Modifier.size(36.dp)) {
                                Icon(OmniIcons.History, "History", tint = cs.onSurfaceVariant)
                            }
                            Box(contentAlignment = Alignment.Center) {
                                IconButton(onClick = { showMemory = true }, modifier = Modifier.size(38.dp)) {
                                    Icon(
                                        OmniIcons.Bookmarks,
                                        if (memory.isNotEmpty()) "Memory (${memory.size} saved)" else "Memory",
                                        tint = if (memory.isNotEmpty()) cs.primary else cs.onSurfaceVariant
                                    )
                                }
                                if (memory.isNotEmpty()) {
                                    Badge(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-1).dp, y = 2.dp)
                                    ) {
                                        Text(
                                            if (memory.size > 99) "99+" else "${memory.size}",
                                            maxLines = 1,
                                            softWrap = false,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { showSettings = true }, modifier = Modifier.size(36.dp)) {
                                Icon(OmniIcons.Tune, "Settings", tint = cs.onSurfaceVariant)
                            }
                        }

                        // Auto-scrolling 1-tap horizontal mode switcher pills
                        LazyRow(
                            state = pillListState,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(AppMode.entries, key = { _, item -> item.name }) { _, item ->
                                val selected = mode == item
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) cs.primary else cs.surfaceContainer,
                                    border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                                    modifier = Modifier.clip(CircleShape).clickable { vm.selectMode(item) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            modeIcon(item), null,
                                            tint = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            item.shortTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) cs.onPrimary else cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Crossfade(targetState = mode, label = "modeSwitch") { active ->
                        when (active) {
                            AppMode.CALCULATOR -> CalculatorScreen(
                                vm = vm,
                                onOpenSettings = { showSettings = true }
                            )
                            AppMode.GRAPH -> GraphScreen(vm)
                            AppMode.PROGRAMMER -> ProgrammerScreen(vm)
                            AppMode.MATRIX -> MatrixScreen(vm)
                            AppMode.STATS -> StatsScreen(vm)
                            AppMode.CONVERTER -> ConverterScreen(vm)
                            AppMode.CURRENCY -> CurrencyScreen(vm, onNotify = notify)
                            AppMode.FINANCE -> FinanceScreen(vm)
                            AppMode.NUMBER_THEORY -> NumberTheoryScreen(vm)
                            AppMode.CONSOLE -> ConsoleScreen(vm)
                        }
                    }
                    if (isComputing) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .align(Alignment.TopCenter),
                            color = cs.primary,
                            trackColor = cs.surfaceContainer
                        )
                    }
                }
            }
        }

        if (showHistory) {
            HistorySheet(
                history = history,
                onDismiss = { showHistory = false },
                onReuse = { entry, useExpr -> vm.reuseHistory(entry, useExpr) },
                onPin = { vm.togglePinHistory(it) },
                onDelete = { vm.deleteHistory(it) },
                onClear = { vm.clearHistory(it) }
            )
        }
        if (showMemory) {
            MemorySheet(
                slots = memory,
                onDismiss = { showMemory = false },
                onStore = {
                    val err = vm.memoryStore(it)
                    notify(err ?: "Stored in $it")
                },
                onRecall = { vm.memoryRecall(it) },
                onClear = { vm.memoryClear(); notify("Memory cleared") }
            )
        }
        if (showSettings) {
            SettingsSheet(
                settings = settings,
                onUpdate = { vm.updateSettings(it) },
                onClearCurrencyCache = { vm.clearCurrencyCache(notify) },
                onDismiss = { showSettings = false }
            )
        }
        if (showGuides) {
            GuidesSheet(
                initialMode = mode,
                onTryExample = { targetMode, example ->
                    showGuides = false
                    vm.tryGuideExample(targetMode, example)
                },
                onDismiss = { showGuides = false }
            )
        }
    }
}
