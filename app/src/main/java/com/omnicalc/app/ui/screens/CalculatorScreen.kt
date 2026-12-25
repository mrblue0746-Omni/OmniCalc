package com.omnicalc.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.LocalNotifier
import com.omnicalc.app.ui.components.OmniKey
import com.omnicalc.app.ui.components.PillBadge
import com.omnicalc.app.ui.components.ResultInspectorSheet
import com.omnicalc.app.ui.theme.LocalOmniColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorScreen(
    vm: MainViewModel,
    onOpenSettings: () -> Unit,
    onOpenMemory: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val omni = LocalOmniColors.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val notify = LocalNotifier.current

    val settings by vm.settings.collectAsState()
    val expr by vm.expression.collectAsState()
    val preview by vm.preview.collectAsState()
    val lastSummary by vm.lastEvaluatedSummary.collectAsState()
    val altFrac by vm.lastAltFraction.collectAsState()
    val error by vm.calcError.collectAsState()
    val fullResult by vm.lastFullResult.collectAsState()
    val memory by vm.memory.collectAsState()

    var secondMode by remember { mutableStateOf(false) }
    var hypMode by remember { mutableStateOf(false) }
    var showInspector by remember { mutableStateOf(false) }

    val cursorTransition = rememberInfiniteTransition(label = "cursorBlink")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(animation = tween(550), repeatMode = RepeatMode.Reverse),
        label = "cursorAlpha"
    )

    val exprScroll = rememberScrollState()
    LaunchedEffect(expr) { exprScroll.animateScrollTo(exprScroll.maxValue) }

    // Refined slightly smaller display number sizing for balanced readability
    val displayFontSize = when {
        expr.length > 34 -> 18.sp
        expr.length > 22 -> 22.sp
        expr.length > 14 -> 28.sp
        else -> 34.sp
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        val totalH = maxHeight
        val outerGap = 6.dp
        val sciGap = 5.dp
        val keyGap = 6.dp

        // Guarantee visible display card + framed input field on every screen height
        val targetDisplayH = if (settings.scientificExpanded) {
            (totalH * 0.25f).coerceAtLeast(136.dp)
        } else {
            (totalH * 0.34f).coerceAtLeast(156.dp)
        }
        val memRowH = 32.dp
        val fixedOverhead = if (settings.scientificExpanded) {
            memRowH + (outerGap * 3) + (sciGap * 3) + (keyGap * 4)
        } else {
            memRowH + (outerGap * 2) + (keyGap * 4)
        }
        val keysBudget = (totalH - targetDisplayH - fixedOverhead).coerceAtLeast(210.dp)
        val sciKeyHeight = if (settings.scientificExpanded) {
            ((keysBudget * 0.39f) / 4f).coerceIn(28.dp, 40.dp)
        } else 0.dp
        val mainKeyHeight = if (settings.scientificExpanded) {
            ((keysBudget - sciKeyHeight * 4f) / 5f).coerceIn(36.dp, 54.dp)
        } else {
            (keysBudget / 5f).coerceIn(48.dp, 68.dp)
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(outerGap)
        ) {
            // --- Display Card (always visible with framed input field) ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 132.dp)
                    .weight(1f),
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Status pills & actions row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillBadge(settings.angleUnit.label, active = true) { vm.cycleAngleUnit() }
                        PillBadge("${settings.precision}d", active = settings.precision > 50) { onOpenSettings() }
                        PillBadge(
                            if (settings.fractionPreferred) "FRAC" else settings.formatMode.label,
                            active = settings.fractionPreferred
                        ) { vm.toggleFractionMode() }
                        if (memory.isNotEmpty()) {
                            PillBadge("M:${memory.size}", active = true) { onOpenMemory() }
                        }
                        Spacer(Modifier.width(2.dp))
                        IconButton(onClick = { vm.undo() }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, "Undo", tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { vm.redo() }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, "Redo", tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                val copyText = if (fullResult.isNotEmpty() && preview == null) fullResult else (preview ?: expr)
                                if (copyText.isNotEmpty()) {
                                    clipboard.setText(AnnotatedString(copyText))
                                    notify("Copied to clipboard")
                                }
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, "Copy", tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        }
                    }

                    // Previous calculation ghost line + framed input box + live preview
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End
                    ) {
                        if (lastSummary != null && totalH >= 580.dp) {
                            Text(
                                text = lastSummary!!,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(bottom = 3.dp, end = 4.dp)
                                    .clickable {
                                        val prevExpr = lastSummary!!.substringBefore(" = ").trim()
                                        if (prevExpr.isNotEmpty()) vm.setExpressionRaw(prevExpr)
                                    }
                            )
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                if (error != null) cs.error.copy(alpha = 0.7f) else cs.primary.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(exprScroll),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Text(
                                        text = if (expr.isEmpty()) "0" else expr,
                                        fontSize = displayFontSize,
                                        lineHeight = displayFontSize * 1.12f,
                                        fontWeight = FontWeight.Normal,
                                        fontFamily = FontFamily.SansSerif,
                                        color = if (expr.isEmpty()) cs.onSurfaceVariant.copy(alpha = 0.55f) else cs.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.End
                                    )
                                }
                                // Blinking cursor bar showing active input point
                                Box(
                                    modifier = Modifier
                                        .padding(start = 3.dp)
                                        .width(2.dp)
                                        .height(displayFontSize.value.dp * 0.85f)
                                        .alpha(cursorAlpha)
                                        .background(cs.primary)
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                altFrac?.let { frac ->
                                    PillBadge("= $frac", active = false) { vm.toggleFractionMode() }
                                }
                                if (fullResult.length > 18) {
                                    PillBadge("Inspect ${fullResult.filter(Char::isDigit).length}d", active = true) {
                                        showInspector = true
                                    }
                                }
                            }
                            if (error != null) {
                                Text(
                                    text = error!!,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End
                                )
                            } else {
                                AnimatedContent(targetState = preview, label = "calcPreview") { pv ->
                                    if (pv != null && pv != expr) {
                                        Text(
                                            text = "= $pv",
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = cs.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clickable { vm.evaluateExpression() }
                                        )
                                    } else {
                                        Text(
                                            text = "Hold ⌫ to clear",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- Quick Memory & Expand Bar ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(memRowH),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "MC" to { vm.memoryClear(); notify("Memory cleared") },
                    "MR" to { vm.memoryRecall() },
                    "M+" to { vm.memoryAdd(1); notify("Added to memory") },
                    "M−" to { vm.memoryAdd(-1); notify("Subtracted from memory") },
                    "MS" to { vm.memoryStore(); notify("Stored to memory") }
                ).forEach { (label, action) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cs.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = action)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                label,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (settings.scientificExpanded) cs.primaryContainer else cs.surfaceContainer,
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { vm.toggleScientificExpanded() }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Icon(
                            if (settings.scientificExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                            "Toggle Scientific Keys",
                            tint = if (settings.scientificExpanded) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // --- Expandable Scientific & Advanced Row Drawer ---
            AnimatedVisibility(
                visible = settings.scientificExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                val haptics = settings.hapticsEnabled
                Column(verticalArrangement = Arrangement.spacedBy(sciGap)) {
                    val sciRows = listOf(
                        listOf(
                            SciBtn(if (secondMode) "2nd✓" else "2nd", active = secondMode) { secondMode = !secondMode },
                            SciBtn(if (hypMode) "hyp✓" else "hyp", active = hypMode) { hypMode = !hypMode },
                            SciBtn(
                                label = when {
                                    hypMode && secondMode -> "asinh"
                                    hypMode -> "sinh"
                                    secondMode -> "sin⁻¹"
                                    else -> "sin"
                                }
                            ) {
                                vm.insertToken(
                                    when {
                                        hypMode && secondMode -> "asinh("
                                        hypMode -> "sinh("
                                        secondMode -> "asin("
                                        else -> "sin("
                                    }
                                )
                            },
                            SciBtn(
                                label = when {
                                    hypMode && secondMode -> "acosh"
                                    hypMode -> "cosh"
                                    secondMode -> "cos⁻¹"
                                    else -> "cos"
                                }
                            ) {
                                vm.insertToken(
                                    when {
                                        hypMode && secondMode -> "acosh("
                                        hypMode -> "cosh("
                                        secondMode -> "acos("
                                        else -> "cos("
                                    }
                                )
                            },
                            SciBtn(
                                label = when {
                                    hypMode && secondMode -> "atanh"
                                    hypMode -> "tanh"
                                    secondMode -> "tan⁻¹"
                                    else -> "tan"
                                }
                            ) {
                                vm.insertToken(
                                    when {
                                        hypMode && secondMode -> "atanh("
                                        hypMode -> "tanh("
                                        secondMode -> "atan("
                                        else -> "tan("
                                    }
                                )
                            }
                        ),
                        listOf(
                            SciBtn(if (secondMode) "eˣ" else "ln") { vm.insertToken(if (secondMode) "exp(" else "ln(") },
                            SciBtn(if (secondMode) "10ˣ" else "log") { vm.insertToken(if (secondMode) "10^(" else "log(") },
                            SciBtn(if (secondMode) "2ˣ" else "log₂") { vm.insertToken(if (secondMode) "2^(" else "log2(") },
                            SciBtn(if (secondMode) "∛" else "√") { vm.insertToken(if (secondMode) "cbrt(" else "sqrt(") },
                            SciBtn(if (secondMode) "x³" else "x²") { vm.insertToken(if (secondMode) "^3" else "^2") }
                        ),
                        listOf(
                            SciBtn(if (secondMode) "nPr" else "nCr") { vm.insertToken(if (secondMode) "nPr(" else "nCr(") },
                            SciBtn(if (secondMode) "Γ" else "n!") { vm.insertToken(if (secondMode) "gamma(" else "!") },
                            SciBtn(if (secondMode) "τ" else "π") { vm.insertToken(if (secondMode) "τ" else "π") },
                            SciBtn(if (secondMode) "φ" else "e") { vm.insertToken(if (secondMode) "φ" else "e") },
                            SciBtn(if (secondMode) "i" else "xʸ") { vm.insertToken(if (secondMode) "i" else "^") }
                        ),
                        listOf(
                            SciBtn(if (secondMode) "d/dx" else "∫") { vm.insertToken(if (secondMode) "deriv(" else "integrate(") },
                            SciBtn(if (secondMode) "lcm" else "gcd") { vm.insertToken(if (secondMode) "lcm(" else "gcd(") },
                            SciBtn(if (secondMode) "," else "abs") { vm.insertToken(if (secondMode) "," else "abs(") },
                            SciBtn(if (secondMode) "mod" else "Ans") { vm.insertToken(if (secondMode) "mod(" else "ans") },
                            SciBtn("x") { vm.insertToken("x") }
                        )
                    )
                    sciRows.forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sciGap)) {
                            row.forEach { btn ->
                                OmniKey(
                                    label = btn.label,
                                    containerColor = if (btn.active) cs.secondaryContainer else omni.functionKey,
                                    contentColor = if (btn.active) cs.onSecondaryContainer else omni.functionKeyText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    cornerRadius = 12,
                                    hapticsEnabled = haptics,
                                    modifier = Modifier.weight(1f).height(sciKeyHeight),
                                    onClick = btn.onClick
                                )
                            }
                        }
                    }
                }
            }

            // --- Main 4×5 Keypad (slightly refined smaller digits & operators) ---
            val haptics = settings.hapticsEnabled
            Column(verticalArrangement = Arrangement.spacedBy(keyGap)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                    OmniKey("AC", Modifier.weight(1f).height(mainKeyHeight), omni.clearKey, omni.clearKeyText, 17.sp, FontWeight.SemiBold, cornerRadius = 18, hapticsEnabled = haptics) { vm.clearAll() }
                    OmniKey("( )", Modifier.weight(1f).height(mainKeyHeight), omni.operatorKey, omni.operatorKeyText, 17.sp, cornerRadius = 18, hapticsEnabled = haptics) {
                        val opens = expr.count { it == '(' }
                        val closes = expr.count { it == ')' }
                        val lastChar = expr.lastOrNull()
                        if (opens > closes && lastChar != null && (lastChar.isDigit() || lastChar == ')' || lastChar == '!' || lastChar == 'π' || lastChar == 'e')) {
                            vm.insertToken(")")
                        } else {
                            vm.insertToken("(")
                        }
                    }
                    OmniKey("%", Modifier.weight(1f).height(mainKeyHeight), omni.operatorKey, omni.operatorKeyText, 19.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("%") }
                    OmniKey("÷", Modifier.weight(1f).height(mainKeyHeight), omni.operatorKey, omni.operatorKeyText, 22.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("÷") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                    OmniKey("7", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("7") }
                    OmniKey("8", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("8") }
                    OmniKey("9", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("9") }
                    OmniKey("×", Modifier.weight(1f).height(mainKeyHeight), omni.operatorKey, omni.operatorKeyText, 22.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("×") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                    OmniKey("4", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("4") }
                    OmniKey("5", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("5") }
                    OmniKey("6", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("6") }
                    OmniKey("−", Modifier.weight(1f).height(mainKeyHeight), omni.operatorKey, omni.operatorKeyText, 23.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("−") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                    OmniKey("1", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("1") }
                    OmniKey("2", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("2") }
                    OmniKey("3", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("3") }
                    OmniKey("+", Modifier.weight(1f).height(mainKeyHeight), omni.operatorKey, omni.operatorKeyText, 22.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("+") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                    OmniKey("0", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 20.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken("0") }
                    OmniKey(".", Modifier.weight(1f).height(mainKeyHeight), omni.numberKey, omni.numberKeyText, 23.sp, cornerRadius = 18, hapticsEnabled = haptics) { vm.insertToken(".") }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(mainKeyHeight)
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = {
                                    if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.backspace()
                                },
                                onLongClick = {
                                    if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    vm.clearAll()
                                    notify("Cleared")
                                }
                            ),
                        color = omni.numberKey,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, "Backspace (hold to clear)", tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                    OmniKey("=", Modifier.weight(1f).height(mainKeyHeight), omni.equalsKey, omni.equalsKeyText, 24.sp, FontWeight.Bold, cornerRadius = 18, hapticsEnabled = haptics) {
                        vm.evaluateExpression()
                    }
                }
            }
        }
    }

    if (showInspector && fullResult.isNotEmpty()) {
        ResultInspectorSheet(rawValue = fullResult) { showInspector = false }
    }
}

private data class SciBtn(val label: String, val active: Boolean = false, val onClick: () -> Unit)
