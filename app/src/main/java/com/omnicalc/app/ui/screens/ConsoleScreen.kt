package com.omnicalc.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.PillBadge
import com.omnicalc.app.ui.components.ResultInspectorSheet

@Composable
fun ConsoleScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    val entries by vm.consoleEntries.collectAsState()
    var input by remember { mutableStateOf("") }
    var inspectTarget by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) listState.animateScrollToItem(entries.lastIndex)
    }

    val samples = listOf(
        "500!",
        "pi",
        "sderiv(x^4 + sin(x)*cos(x), x)",
        "integrate(x^2, x, 0, 3)",
        "solve(x^3 - 6*x^2 + 11*x - 6, 0.5, 1.5)",
        "polyroots(1, 0, 1)",
        "f(x) = x^2 + 3*x + 1",
        "factor(2^64 - 1)",
        "sum(1/k^2, k, 1, 100)",
        "e^(i*pi) + 1",
        "tobase(255, 2)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Unlimited Math REPL & CAS",
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface
            )
            TextButton(onClick = { vm.clearConsole() }) {
                Icon(Icons.Rounded.DeleteSweep, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear")
            }
        }

        // Quick command chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            samples.forEach { cmd ->
                SuggestionChip(
                    onClick = { input = cmd },
                    label = { Text(cmd, fontFamily = FontFamily.Monospace, fontSize = 11.sp) }
                )
            }
        }

        // Output Notebook List
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (entry.isError) cs.error.copy(0.5f) else cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "> ${entry.input}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.weight(1f).clickable { input = entry.input }
                            )
                            IconButton(onClick = { clipboard.setText(AnnotatedString(entry.output)) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ContentCopy, "Copy", Modifier.size(15.dp), tint = cs.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        val previewOut = if (entry.output.length > 260) entry.output.take(260) + "…" else entry.output
                        Text(
                            text = previewOut,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (entry.isError) cs.error else cs.primary
                        )
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            entry.altInfo?.let { PillBadge(it) }
                            if (entry.output.length > 260) {
                                PillBadge("Inspect Full (${entry.output.length} chars)", active = true) {
                                    inspectTarget = entry.output
                                }
                            }
                        }
                    }
                }
            }
        }

        // Input Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Type any expression, f(x)=…, integrate(…), factor(…)") },
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (input.isNotBlank()) { vm.evalConsole(input); input = "" }
                }),
                modifier = Modifier.weight(1f)
            )
            FilledIconButton(
                onClick = { if (input.isNotBlank()) { vm.evalConsole(input); input = "" } },
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Run")
            }
        }
    }

    inspectTarget?.let {
        ResultInspectorSheet(it) { inspectTarget = null }
    }
}
