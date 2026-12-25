package com.omnicalc.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnicalc.app.engine.*
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.OmniKey
import com.omnicalc.app.ui.components.PillBadge
import com.omnicalc.app.ui.components.SectionCard
import com.omnicalc.app.ui.theme.LocalOmniColors
import java.math.BigDecimal
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import com.omnicalc.app.ui.theme.OmniIcons

@Composable
fun CurrencyScreen(
    vm: MainViewModel,
    onNotify: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val omni = LocalOmniColors.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    val settings by vm.settings.collectAsState()
    val snapshot by vm.currencySnapshot.collectAsState()
    val isRefreshing by vm.currencyLoading.collectAsState()
    val fxError by vm.currencyError.collectAsState()
    val amountStr by vm.currencyAmount.collectAsState()

    val fromCode = settings.currencyFrom
    val toCode = settings.currencyTo
    val fromInfo = remember(fromCode) { CurrencyEngine.infoFor(fromCode) }
    val toInfo = remember(toCode) { CurrencyEngine.infoFor(toCode) }

    var pickingForFrom by remember { mutableStateOf<Boolean?>(null) } // true = From, false = To
    var showKeypad by remember { mutableStateOf(false) }
    var swapTurns by remember { mutableStateOf(0f) }
    val swapRotation by animateFloatAsState(
        targetValue = swapTurns,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
        label = "fxSwapRotation"
    )

    // Auto-refresh once if never fetched live in this session and cache is stale (> 6h)
    LaunchedEffect(Unit) {
        val ageMs = System.currentTimeMillis() - snapshot.fetchedAtMillis
        if (snapshot.source != RateSource.LIVE && (snapshot.fetchedAtMillis == 0L || ageMs > 6 * 3600_000L)) {
            vm.refreshCurrencyRates(silent = true)
        }
    }

    val amountBd = remember(amountStr) {
        amountStr.replace(",", "").trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
    }

    val convertedBd = remember(amountBd, fromCode, toCode, snapshot.usdRates) {
        runCatching { CurrencyEngine.convert(amountBd, fromCode, toCode, snapshot.usdRates) }.getOrDefault(BigDecimal.ZERO)
    }
    val convertedFormatted = remember(convertedBd, toCode, settings.groupingStyle) {
        CurrencyEngine.formatAmount(convertedBd, toCode, settings.groupingStyle)
    }
    val forwardRate = remember(fromCode, toCode, snapshot.usdRates) {
        runCatching { CurrencyEngine.unitRate(fromCode, toCode, snapshot.usdRates) }.getOrDefault(BigDecimal.ONE)
    }
    val reverseRate = remember(toCode, fromCode, snapshot.usdRates) {
        runCatching { CurrencyEngine.unitRate(toCode, fromCode, snapshot.usdRates) }.getOrDefault(BigDecimal.ONE)
    }

    val sourceColor = when (snapshot.source) {
        RateSource.LIVE -> omni.accentEmerald
        RateSource.CACHED -> omni.accentAmber
        RateSource.OFFLINE -> cs.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- Status & Refresh Row ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = sourceColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, sourceColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            when (snapshot.source) {
                                RateSource.LIVE -> OmniIcons.CloudDone
                                RateSource.CACHED -> OmniIcons.CloudQueue
                                RateSource.OFFLINE -> OmniIcons.CloudOff
                            },
                            contentDescription = null,
                            tint = sourceColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(snapshot.source.label, style = MaterialTheme.typography.labelSmall, color = sourceColor)
                    }
                }
                Text(
                    snapshot.updatedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalIconButton(
                onClick = {
                    if (settings.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.refreshCurrencyRates(silent = false) { msg -> onNotify(msg) }
                },
                enabled = !isRefreshing,
                modifier = Modifier.size(34.dp)
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Rounded.Refresh, "Refresh live rates", modifier = Modifier.size(18.dp))
                }
            }
        }

        fxError?.let { err ->
            Text(
                err,
                style = MaterialTheme.typography.labelSmall,
                color = omni.accentAmber,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // --- Hero From / To Converter with Overlapping Swap FAB ---
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // FROM CARD
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { pickingForFrom = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(fromInfo.flag, fontSize = 18.sp)
                                    Column {
                                        Text(fromInfo.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(fromInfo.name, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                                    }
                                    Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                                }
                            }
                            Text("From", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' || it == '-' }
                                if (filtered.count { it == '.' } <= 1) vm.setCurrencyAmount(filtered)
                            },
                            prefix = {
                                Text(
                                    "${fromInfo.symbol} ",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary
                                )
                            },
                            textStyle = LocalTextStyle.current.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            trailingIcon = {
                                if (amountStr.isNotEmpty()) {
                                    IconButton(onClick = { vm.setCurrencyAmount("") }) {
                                        Icon(Icons.Rounded.Close, "Clear amount", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // TO CARD
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { pickingForFrom = false }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(toInfo.flag, fontSize = 18.sp)
                                    Column {
                                        Text(toInfo.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(toInfo.name, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                                    }
                                    Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(convertedFormatted))
                                        onNotify("Copied ${toInfo.symbol}$convertedFormatted $toCode")
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(OmniIcons.ContentCopy, "Copy converted", modifier = Modifier.size(17.dp), tint = cs.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        vm.sendToCalculator(convertedBd.stripTrailingZeros().toPlainString())
                                        onNotify("Sent to Calculator")
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(OmniIcons.OpenInNew, "Send to Calc", modifier = Modifier.size(17.dp), tint = cs.primary)
                                }
                            }
                        }

                        AnimatedContent(targetState = convertedFormatted, label = "fxResultAnim") { valStr ->
                            Text(
                                text = "${toInfo.symbol} $valStr",
                                fontFamily = FontFamily.Monospace,
                                fontSize = if (valStr.length > 16) 22.sp else 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            )
                        }

                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "1 $fromCode = ${toInfo.symbol}${CurrencyEngine.formatAmount(forwardRate, toCode, settings.groupingStyle, exactUnitRate = true)} $toCode",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                "1 $toCode = ${fromInfo.symbol}${CurrencyEngine.formatAmount(reverseRate, fromCode, settings.groupingStyle, exactUnitRate = true)} $fromCode",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = cs.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }

            // Floating Animated Swap Button
            FilledIconButton(
                onClick = {
                    if (settings.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    swapTurns += 180f
                    vm.swapCurrencies()
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .offset(y = (-6).dp)
                    .rotate(swapRotation)
            ) {
                Icon(OmniIcons.SwapVert, "Swap currencies", modifier = Modifier.size(22.dp))
            }
        }

        // --- Quick Amounts & Keypad Toggle ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillBadge(if (showKeypad) "Hide Pad" else "Keypad", active = showKeypad) { showKeypad = !showKeypad }
            val presets = if (settings.groupingStyle == GroupingStyle.INDIAN) {
                listOf("1" to "1", "10" to "10", "100" to "100", "1K" to "1000", "10K" to "10000", "1L" to "100000")
            } else {
                listOf("1" to "1", "10" to "10", "100" to "100", "1K" to "1000", "10K" to "10000", "100K" to "100000")
            }
            presets.forEach { (label, raw) ->
                PillBadge(label, active = amountStr == raw) { vm.setCurrencyAmount(raw) }
            }
        }

        // --- Optional Embedded Tactile Numeric Pad ---
        AnimatedVisibility(
            visible = showKeypad,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val haptics = settings.hapticsEnabled
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val keys = listOf(
                    listOf("7", "8", "9", "⌫"),
                    listOf("4", "5", "6", "00"),
                    listOf("1", "2", "3", "C"),
                    listOf("0", ".", "⇅", "=")
                )
                keys.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { k ->
                            val bg = when (k) {
                                "C" -> omni.clearKey
                                "⇅", "⌫", "00" -> omni.operatorKey
                                "=" -> omni.equalsKey
                                else -> omni.numberKey
                            }
                            val fg = when (k) {
                                "C" -> omni.clearKeyText
                                "⇅", "⌫", "00" -> omni.operatorKeyText
                                "=" -> omni.equalsKeyText
                                else -> omni.numberKeyText
                            }
                            OmniKey(
                                label = k,
                                containerColor = bg,
                                contentColor = fg,
                                fontSize = 18.sp,
                                cornerRadius = 14,
                                hapticsEnabled = haptics,
                                modifier = Modifier.weight(1f).height(46.dp),
                                onClick = {
                                    when (k) {
                                        "C" -> vm.setCurrencyAmount("")
                                        "⌫" -> vm.setCurrencyAmount(amountStr.dropLast(1))
                                        "⇅" -> { swapTurns += 180f; vm.swapCurrencies() }
                                        "=" -> {
                                            clipboard.setText(AnnotatedString(convertedFormatted))
                                            onNotify("Copied ${toInfo.symbol}$convertedFormatted $toCode")
                                        }
                                        "." -> if (!amountStr.contains(".")) vm.setCurrencyAmount(if (amountStr.isEmpty()) "0." else "$amountStr.")
                                        else -> if (amountStr.length < 18) {
                                            vm.setCurrencyAmount(if (amountStr == "0") k else amountStr + k)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // --- Multi-Currency Live Comparison List ---
        SectionCard(title = "Compare (${CurrencyEngine.availableCurrencies(snapshot.usdRates).size} available)") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CurrencyEngine.defaultWatchlist
                    .filter { it != fromCode && snapshot.usdRates.containsKey(it) }
                    .forEach { code ->
                        val info = CurrencyEngine.infoFor(code)
                        val conv = runCatching {
                            CurrencyEngine.convert(amountBd, fromCode, code, snapshot.usdRates)
                        }.getOrDefault(BigDecimal.ZERO)
                        val convStr = CurrencyEngine.formatAmount(conv, code, settings.groupingStyle)
                        val isTarget = code == toCode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isTarget) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainer,
                            border = if (isTarget) BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    vm.setCurrencyTo(code)
                                    onNotify("Target set to ${info.code} (${info.name})")
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(info.flag, fontSize = 19.sp)
                                    Column {
                                        Text(info.code, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text(info.name, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                                Text(
                                    "${info.symbol} $convStr",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isTarget) cs.primary else cs.onSurface
                                )
                            }
                        }
                    }
            }
        }

        // Attribution footer (free API terms)
        Text(
            text = "Rates via ExchangeRate-API open endpoint (free, no key) with local cache & built-in offline reference fallback.",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(14.dp))
    }

    // --- Searchable Currency Picker Bottom Sheet ---
    pickingForFrom?.let { forFrom ->
        CurrencyPickerSheet(
            title = if (forFrom) "Select Source Currency" else "Select Target Currency",
            currencies = remember(snapshot.usdRates) { CurrencyEngine.availableCurrencies(snapshot.usdRates) },
            selectedCode = if (forFrom) fromCode else toCode,
            baseCode = fromCode,
            usdRates = snapshot.usdRates,
            grouping = settings.groupingStyle,
            onSelect = { code ->
                if (forFrom) vm.setCurrencyFrom(code) else vm.setCurrencyTo(code)
                pickingForFrom = null
            },
            onDismiss = { pickingForFrom = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyPickerSheet(
    title: String,
    currencies: List<CurrencyInfo>,
    selectedCode: String,
    baseCode: String,
    usdRates: Map<String, BigDecimal>,
    grouping: GroupingStyle,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val filtered = remember(currencies, query) {
        if (query.isBlank()) currencies
        else currencies.filter {
            it.code.contains(query, true) || it.name.contains(query, true) || it.symbol.contains(query, true)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = cs.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 560.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search INR, USD, Euro, Dirham…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Clear search") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.code }) { item ->
                    val isSel = item.code == selectedCode
                    val rel = remember(baseCode, item.code, usdRates) {
                        runCatching {
                            CurrencyEngine.formatAmount(
                                CurrencyEngine.unitRate(baseCode, item.code, usdRates),
                                item.code, grouping, exactUnitRate = true
                            )
                        }.getOrDefault("—")
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) cs.primaryContainer else cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (isSel) cs.primary.copy(0.5f) else cs.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(item.code) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.flag, fontSize = 20.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${item.code}  •  ${item.symbol}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(item.name, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            Text(
                                "1 $baseCode = $rel",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSel) cs.onPrimaryContainer else cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
