package com.omnicalc.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnicalc.app.data.*
import com.omnicalc.app.engine.*
import com.omnicalc.app.ui.theme.LocalOmniColors
import java.math.BigInteger

val LocalNotifier = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
fun OmniKey(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color,
    fontSize: TextUnit = 22.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    cornerRadius: Int = 22,
    hapticsEnabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 750f),
        label = "keyScale"
    )
    Surface(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(cornerRadius.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() },
                    onLongPress = if (onLongClick != null) {
                        {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    } else null
                )
            },
        color = if (pressed) containerColor.copy(alpha = 0.82f) else containerColor,
        shape = RoundedCornerShape(cornerRadius.dp),
        border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.65f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = contentColor,
                fontSize = fontSize,
                fontWeight = fontWeight,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PillBadge(
    text: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val bg = if (active) cs.primaryContainer else cs.surfaceContainerHigh
    val fg = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = bg,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (active) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant)
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            content()
        }
    }
}

@Composable
fun ResultBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    onSendToCalc: (() -> Unit)? = null
) {
    val clipboard = LocalClipboardManager.current
    val notify = LocalNotifier.current
    val cs = MaterialTheme.colorScheme
    val omni = LocalOmniColors.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            kotlinx.coroutines.delay(1200)
            copied = false
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = accent
                )
            }
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(value))
                    copied = true
                    notify("Copied $label")
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    if (copied) "Copied" else "Copy",
                    tint = if (copied) omni.accentEmerald else cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (onSendToCalc != null) {
                IconButton(onClick = onSendToCalc, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Use in Calc", tint = cs.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
    history: List<HistoryEntry>,
    onDismiss: () -> Unit,
    onReuse: (HistoryEntry, Boolean) -> Unit,
    onPin: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onClear: (Boolean) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var pinnedOnly by remember { mutableStateOf(false) }
    val filtered = remember(history, query, pinnedOnly) {
        history.filter {
            (!pinnedOnly || it.pinned) &&
                (query.isBlank() || it.expression.contains(query, true) || it.result.contains(query, true))
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 560.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("History (${history.size})", style = MaterialTheme.typography.headlineMedium)
                Row {
                    FilterChip(
                        selected = pinnedOnly,
                        onClick = { pinnedOnly = !pinnedOnly },
                        label = { Text("Pinned") },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, null, Modifier.size(16.dp)) }
                    )
                    Spacer(Modifier.width(6.dp))
                    TextButton(onClick = { onClear(true) }) { Text("Clear") }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search expressions or results…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Text("No history entries yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(filtered, key = { it.id }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (entry.pinned) MaterialTheme.colorScheme.primary.copy(0.45f) else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        entry.expression,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).clickable { onReuse(entry, true); onDismiss() }
                                    )
                                    PillBadge(entry.mode)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "= ${entry.result}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { onReuse(entry, false); onDismiss() }
                                )
                                entry.altFraction?.let {
                                    Text("≈ $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    IconButton(onClick = { onPin(entry.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(
                                            Icons.Rounded.PushPin, null,
                                            tint = if (entry.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(entry.fullResult)) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.ContentCopy, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onDelete(entry.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorySheet(
    slots: List<MemorySlot>,
    onDismiss: () -> Unit,
    onStore: (String) -> Unit,
    onRecall: (String) -> Unit,
    onClear: () -> Unit
) {
    var name by remember { mutableStateOf("M${slots.size + 1}") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Memory Registers", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onClear) { Text("Clear All") }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(10) },
                    label = { Text("Slot Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { onStore(name.ifBlank { "M1" }); name = "M${slots.size + 2}" }) {
                    Text("Store Current")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (slots.isEmpty()) {
                Text("No saved memory slots yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp))
            } else {
                slots.forEach { slot ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onRecall(slot.name); onDismiss() }
                    ) {
                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(slot.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            Text(slot.value, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onClearCurrencyCache: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var customPrec by remember(settings.precision) { mutableStateOf(settings.precision.toString()) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = cs.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("OmniCalc Settings", style = MaterialTheme.typography.headlineMedium)

            SectionCard(title = "Theme") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemePreset.entries.forEach { preset ->
                        val swatch = when (preset) {
                            ThemePreset.OBSIDIAN -> Color(0xFF38BDF8)
                            ThemePreset.AMOLED -> Color(0xFF34D399)
                            ThemePreset.MIDNIGHT -> Color(0xFFFB7185)
                            ThemePreset.DYNAMIC -> cs.secondary
                            ThemePreset.PAPER -> Color(0xFF1D4ED8)
                        }
                        FilterChip(
                            selected = settings.themePreset == preset,
                            onClick = { onUpdate { it.copy(themePreset = preset) } },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                )
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }
            }

            SectionCard(title = "Precision (Very Few Limits!)") {
                Text(
                    "Internal working precision: ${settings.precision} digits (up to 5,000)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
                Slider(
                    value = settings.precision.coerceIn(10, 500).toFloat(),
                    onValueChange = { v -> onUpdate { it.copy(precision = v.toInt()) } },
                    valueRange = 10f..500f
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(50, 100, 500, 1000, 2000).forEach { p ->
                        PillBadge("$p", active = settings.precision == p) {
                            onUpdate { it.copy(precision = p) }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customPrec,
                        onValueChange = { customPrec = it.filter(Char::isDigit).take(4) },
                        label = { Text("Custom (10–5000)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(onClick = {
                        customPrec.toIntOrNull()?.let { p ->
                            onUpdate { it.copy(precision = p.coerceIn(10, 5000)) }
                        }
                    }) { Text("Apply") }
                }
                Spacer(Modifier.height(8.dp))
                Text("Display significant digits: ${settings.displayDigits}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Slider(
                    value = settings.displayDigits.toFloat(),
                    onValueChange = { v -> onUpdate { it.copy(displayDigits = v.toInt()) } },
                    valueRange = 6f..40f
                )
            }

            SectionCard(title = "Number Formatting & Angle") {
                Text("Display mode", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NumberFormatMode.entries.forEach { m ->
                        FilterChip(
                            selected = settings.formatMode == m,
                            onClick = { onUpdate { it.copy(formatMode = m) } },
                            label = { Text(m.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Digit grouping", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GroupingStyle.entries.forEach { g ->
                        FilterChip(
                            selected = settings.groupingStyle == g,
                            onClick = { onUpdate { it.copy(groupingStyle = g) } },
                            label = { Text(g.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Angle unit", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    AngleUnit.entries.forEach { u ->
                        FilterChip(
                            selected = settings.angleUnit == u,
                            onClick = { onUpdate { it.copy(angleUnit = u) } },
                            label = { Text(u.label) }
                        )
                    }
                }
            }

            SectionCard(title = "Behavior") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Haptic feedback")
                    Switch(checked = settings.hapticsEnabled, onCheckedChange = { v -> onUpdate { it.copy(hapticsEnabled = v) } })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-close parentheses")
                    Switch(checked = settings.autoCloseParens, onCheckedChange = { v -> onUpdate { it.copy(autoCloseParens = v) } })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Prefer exact fractions")
                    Switch(checked = settings.fractionPreferred, onCheckedChange = { v -> onUpdate { it.copy(fractionPreferred = v) } })
                }
            }

            SectionCard(title = "Currency Rates") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Cached FX snapshot", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Free open.er-api.com feed with offline fallback",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = onClearCurrencyCache) {
                        Text("Clear Cache")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultInspectorSheet(
    rawValue: String,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme
    val omni = LocalOmniColors.current
    val cleanDigits = remember(rawValue) { rawValue.filter { it.isDigit() } }
    val isPureInt = remember(rawValue) { Regex("""^-?[0-9,\s]+$""").matches(rawValue.trim()) }
    val trailingZeros = remember(cleanDigits) { cleanDigits.reversed().takeWhile { it == '0' }.length }
    var primalityMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = cs.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Full Result Inspector", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = { clipboard.setText(AnnotatedString(rawValue)) }) {
                    Icon(Icons.Rounded.ContentCopy, "Copy Full Result")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBadge("${cleanDigits.length} digits", active = true)
                if (isPureInt) PillBadge("$trailingZeros trailing zeros")
                if (isPureInt && cleanDigits.length <= 2000) {
                    PillBadge(primalityMsg ?: "Check prime") {
                        val bi = runCatching { BigInteger(rawValue.replace(",", "").replace(" ", "")) }.getOrNull()
                        primalityMsg = if (bi != null && NumberTheory.isPrime(bi)) "PRIME ✓" else "Composite"
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, omni.accentCyan.copy(0.3f)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 380.dp)
            ) {
                Text(
                    text = rawValue,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, lineHeight = 22.sp),
                    color = cs.onSurface,
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(14.dp)
                )
            }
        }
    }
}
