package com.omnicalc.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.omnicalc.app.data.AppMode
import com.omnicalc.app.engine.*
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.LocalNotifier
import com.omnicalc.app.ui.components.SectionCard
import java.math.BigDecimal

@Composable
fun ConverterScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    val notify = LocalNotifier.current
    val settings by vm.settings.collectAsState()
    var tab by remember { mutableStateOf(0) } // 0 = Units, 1 = Constants

    var selectedCatIdx by remember { mutableStateOf(0) }
    val category = UnitConverter.categories[selectedCatIdx]
    var fromUnitCode by remember(selectedCatIdx) { mutableStateOf(category.units.first().code) }
    val fromUnit = category.units.firstOrNull { it.code == fromUnitCode } ?: category.units.first()
    var inputStr by remember { mutableStateOf("1") }
    var constSearch by remember { mutableStateOf("") }

    val parsedInput = remember(inputStr) {
        runCatching { BigDecimal(inputStr.trim()) }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                SegmentedButton(selected = tab == 0, onClick = { tab = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text("Units (14)", maxLines = 1)
                }
                SegmentedButton(selected = tab == 1, onClick = { tab = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text("Constants (28)", maxLines = 1)
                }
            }
            FilledTonalIconButton(
                onClick = { vm.selectMode(AppMode.CURRENCY) },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.CurrencyExchange, "Open Currency Converter", tint = cs.primary, modifier = Modifier.size(20.dp))
            }
        }

        if (tab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UnitConverter.categories.forEachIndexed { idx, cat ->
                    FilterChip(
                        selected = selectedCatIdx == idx,
                        onClick = { selectedCatIdx = idx },
                        label = { Text(cat.name) }
                    )
                }
            }

            SectionCard(title = "${category.name} Input") {
                OutlinedTextField(
                    value = inputStr,
                    onValueChange = { inputStr = it },
                    label = { Text("Value in ${fromUnit.name} (${fromUnit.code})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    singleLine = true,
                    trailingIcon = {
                        if (inputStr.isNotEmpty()) {
                            IconButton(onClick = { inputStr = "" }) {
                                Icon(Icons.Rounded.Close, "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    category.units.forEach { u ->
                        FilterChip(
                            selected = u.code == fromUnit.code,
                            onClick = { fromUnitCode = u.code },
                            label = { Text(u.code) }
                        )
                    }
                }
            }

            SectionCard(title = "All Conversions (tap to copy)") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    category.units.forEach { target ->
                        val converted = if (parsedInput != null) {
                            runCatching {
                                NumberFormatter.formatDecimal(
                                    UnitConverter.convert(parsedInput, fromUnit, target, 20),
                                    NumberFormatMode.AUTO, 12, 4, settings.groupingStyle
                                )
                            }.getOrDefault("Error")
                        } else "—"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (target.code == fromUnit.code) cs.primaryContainer.copy(0.45f) else cs.surfaceContainer,
                            border = if (target.code == fromUnit.code) BorderStroke(1.dp, cs.primary.copy(0.45f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(converted))
                                    notify("Copied $converted ${target.code}")
                                }
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(target.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(target.code, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                                Text(
                                    converted,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary
                                )
                            }
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = constSearch,
                onValueChange = { constSearch = it },
                placeholder = { Text("Search constants (Planck, speed, electron…)") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (constSearch.isNotEmpty()) {
                        IconButton(onClick = { constSearch = "" }) {
                            Icon(Icons.Rounded.Close, "Clear search", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            val filtered = PhysicalConstants.all.filter {
                constSearch.isBlank() || it.name.contains(constSearch, true) ||
                    it.symbol.contains(constSearch, true) || it.category.contains(constSearch, true)
            }
            filtered.forEach { c ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.secondaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(c.symbol, fontWeight = FontWeight.Bold, color = cs.onSecondaryContainer)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${c.value} ${c.unit}".trim(),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.primary
                            )
                            Text(c.category, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(c.value))
                            notify("Copied ${c.symbol} = ${c.value}")
                        }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ContentCopy, "Copy", Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            vm.sendToCalculator(c.exprToken)
                            notify("Inserted ${c.symbol} into Calculator")
                        }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Insert", Modifier.size(18.dp), tint = cs.primary)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
