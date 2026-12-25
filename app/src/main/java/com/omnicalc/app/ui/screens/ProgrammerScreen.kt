package com.omnicalc.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnicalc.app.engine.BitWidth
import com.omnicalc.app.engine.NumberFormatter
import com.omnicalc.app.engine.ProgrammerEngine
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.LocalNotifier
import com.omnicalc.app.ui.components.OmniKey
import com.omnicalc.app.ui.components.PillBadge
import com.omnicalc.app.ui.components.SectionCard
import com.omnicalc.app.ui.theme.LocalOmniColors
import java.math.BigInteger

@Composable
fun ProgrammerScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val omni = LocalOmniColors.current
    val clipboard = LocalClipboardManager.current
    val notify = LocalNotifier.current

    val settings by vm.settings.collectAsState()
    val value by vm.progValue.collectAsState()
    val width by vm.progBitWidth.collectAsState()
    val signed by vm.progSigned.collectAsState()
    val activeBase by vm.progBase.collectAsState()

    var pendingOp by remember { mutableStateOf<String?>(null) }
    var accumulator by remember { mutableStateOf<BigInteger?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }
    var lowerTab by remember { mutableStateOf(0) } // 0 = Keypad (default), 1 = Bit Grid

    val unsigned = remember(value, width) { ProgrammerEngine.toUnsignedBits(width, value) }
    val hexStr = remember(unsigned) { ProgrammerEngine.formatGrouped(unsigned.toString(16).uppercase(), 4) }
    val decStr = remember(value, settings.groupingStyle) { NumberFormatter.groupSignedInt(value.toString(10), settings.groupingStyle) }
    val octStr = remember(unsigned) { ProgrammerEngine.formatGrouped(unsigned.toString(8), 3) }
    val binStr = remember(unsigned, width) {
        val raw = unsigned.toString(2)
        val pad = if (width.bits != null && width.bits!! <= 64) raw.padStart(width.bits!!, '0') else raw
        ProgrammerEngine.formatGrouped(pad, 4)
    }

    fun appendDigit(ch: String) {
        val base = activeBase
        val cur = if (resetOnNextDigit) BigInteger.ZERO else value
        resetOnNextDigit = false
        val digitVal = ch.toInt(16)
        if (digitVal >= base) return
        val next = if (cur.signum() < 0) cur.multiply(BigInteger.valueOf(base.toLong())).subtract(BigInteger.valueOf(digitVal.toLong()))
        else cur.multiply(BigInteger.valueOf(base.toLong())).add(BigInteger.valueOf(digitVal.toLong()))
        vm.setProgValue(next)
    }

    fun applyBinary(op: String) {
        val a = accumulator
        if (a != null && pendingOp != null && !resetOnNextDigit) {
            val res = computeProgOp(a, value, pendingOp!!)
            vm.setProgValue(res)
            accumulator = res
        } else {
            accumulator = value
        }
        pendingOp = op
        resetOnNextDigit = true
    }

    fun finishOp() {
        val a = accumulator ?: return
        val op = pendingOp ?: return
        vm.setProgValue(computeProgOp(a, value, op))
        accumulator = null
        pendingOp = null
        resetOnNextDigit = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // --- PINNED Bit Width & Signedness Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillBadge(if (signed) "SIGNED" else "UNSIGNED", active = signed) { vm.toggleProgSigned() }
            BitWidth.entries.forEach { bw ->
                PillBadge(bw.label, active = width == bw) { vm.setProgBitWidth(bw) }
            }
        }

        // --- PINNED Live Base Readout Card (always visible while inputting or flipping bits!) ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (accumulator != null && pendingOp != null) {
                    val accDisp = if (activeBase == 10) {
                        NumberFormatter.groupSignedInt(accumulator!!.toString(10), settings.groupingStyle)
                    } else {
                        accumulator!!.toString(activeBase).uppercase()
                    }
                    Text(
                        text = "$accDisp  $pendingOp",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = cs.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }

                val rows = listOf(
                    Triple(16, "HEX", hexStr),
                    Triple(10, "DEC", decStr),
                    Triple(8, "OCT", octStr),
                    Triple(2, "BIN", binStr)
                )
                rows.forEach { (base, label, formatted) ->
                    val isSel = activeBase == base
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainer,
                        border = if (isSel) BorderStroke(1.dp, cs.primary.copy(0.65f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                vm.setProgBase(base)
                            }
                    ) {
                        Row(
                            Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.width(34.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    formatted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = if (base == 2 && formatted.length > 28) 12.sp else 14.sp,
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (isSel) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 4.dp, end = 2.dp)
                                        .width(2.dp)
                                        .height(14.dp)
                                        .background(cs.primary)
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(formatted.replace(" ", "").replace(",", "")))
                                    notify("Copied $label")
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy $label",
                                    tint = if (isSel) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Compact bit analytics row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PillBadge("POP: ${ProgrammerEngine.popCount(width, value)}")
                    if (width.bits != null) PillBadge("CLZ: ${ProgrammerEngine.leadingZeros(width, value)}")
                    PillBadge("CTZ: ${ProgrammerEngine.trailingZeros(value)}")
                    PillBadge("BITS: ${unsigned.bitLength()}")
                }
            }
        }

        // --- Switcher keeping BOTH Keypad and Bit Grid immediately below the pinned display ---
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().height(38.dp)) {
            SegmentedButton(
                selected = lowerTab == 0,
                onClick = { lowerTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) {
                Text("Keypad", style = MaterialTheme.typography.labelMedium)
            }
            SegmentedButton(
                selected = lowerTab == 1,
                onClick = { lowerTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) {
                Text("Bit Grid (${(width.bits ?: 64).coerceAtMost(64)})", style = MaterialTheme.typography.labelMedium)
            }
        }

        // --- Bottom Workspace (zero scrolling needed for Keypad!) ---
        if (lowerTab == 0) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val opsH = 36.dp
                val availForPad = (maxHeight - opsH - 26.dp).coerceAtLeast(160.dp)
                val padKeyH = (availForPad / 4f).coerceIn(38.dp, 58.dp)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Bitwise Operations Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(opsH)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("AND", "OR", "XOR", "NAND", "NOR", "<<", ">>").forEach { op ->
                            FilledTonalButton(
                                onClick = { applyBinary(op) },
                                modifier = Modifier.height(34.dp),
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp)
                            ) {
                                Text(op, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                            }
                        }
                        FilledTonalButton(
                            onClick = { vm.setProgValue(ProgrammerEngine.not(width, value, signed)) },
                            modifier = Modifier.height(34.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp)
                        ) { Text("NOT", fontSize = 12.sp) }
                        FilledTonalButton(
                            onClick = { vm.setProgValue(ProgrammerEngine.rotateLeft(width, value, 1, signed)) },
                            modifier = Modifier.height(34.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp)
                        ) { Text("ROL", fontSize = 12.sp) }
                        FilledTonalButton(
                            onClick = { vm.setProgValue(ProgrammerEngine.rotateRight(width, value, 1, signed)) },
                            modifier = Modifier.height(34.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp)
                        ) { Text("ROR", fontSize = 12.sp) }
                        FilledTonalButton(
                            onClick = { vm.setProgValue(ProgrammerEngine.byteSwap(width, value, signed)) },
                            modifier = Modifier.height(34.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp)
                        ) { Text("BSWAP", fontSize = 12.sp) }
                    }

                    // Hex / Arithmetic Keypad pinned visibly beneath the readout
                    val rows = listOf(
                        listOf("A", "B", "C", "D", "E", "F"),
                        listOf("7", "8", "9", "÷", "AC", "⌫"),
                        listOf("4", "5", "6", "×", "−", "+"),
                        listOf("1", "2", "3", "0", "±", "=")
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom)
                    ) {
                        rows.forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { key ->
                                    val isHexOrDigit = key.length == 1 && key[0] in "0123456789ABCDEF"
                                    val enabled = !isHexOrDigit || key.toInt(16) < activeBase
                                    val bg = when {
                                        key == "=" -> omni.equalsKey
                                        key == "AC" -> omni.clearKey
                                        key in listOf("÷", "×", "−", "+") -> omni.operatorKey
                                        isHexOrDigit && !enabled -> cs.surfaceContainerLowest
                                        isHexOrDigit -> omni.numberKey
                                        else -> omni.functionKey
                                    }
                                    val fg = when {
                                        key == "=" -> omni.equalsKeyText
                                        key == "AC" -> omni.clearKeyText
                                        key in listOf("÷", "×", "−", "+") -> omni.operatorKeyText
                                        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.25f)
                                        else -> cs.onSurface
                                    }
                                    OmniKey(
                                        label = key,
                                        containerColor = bg,
                                        contentColor = fg,
                                        fontSize = 16.sp,
                                        cornerRadius = 13,
                                        hapticsEnabled = settings.hapticsEnabled,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(padKeyH),
                                        onClick = {
                                            when (key) {
                                                "AC" -> { vm.setProgValue(BigInteger.ZERO); accumulator = null; pendingOp = null }
                                                "⌫" -> vm.setProgValue(value.divide(BigInteger.valueOf(activeBase.toLong())))
                                                "±" -> vm.setProgValue(value.negate())
                                                "=" -> finishOp()
                                                "+", "−", "×", "÷" -> applyBinary(key)
                                                else -> if (enabled) appendDigit(key)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Interactive Bit Toggle Grid directly under pinned readout (scrollable if needed)
            val displayBits = (width.bits ?: 64).coerceAtMost(64)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                SectionCard(title = "Tap any bit to flip ($displayBits bits)") {
                    val nibbles = displayBits / 4
                    val rowsOfNibbles = (nibbles + 3) / 4
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (r in 0 until rowsOfNibbles) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                for (nCol in 0 until 4) {
                                    val nibIdx = (rowsOfNibbles - 1 - r) * 4 + (3 - nCol)
                                    if (nibIdx < nibbles) {
                                        val startBit = nibIdx * 4
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                for (b in 3 downTo 0) {
                                                    val bitPos = startBit + b
                                                    val isSet = unsigned.testBit(bitPos)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(width = 18.dp, height = 26.dp)
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .background(if (isSet) cs.primary else cs.surfaceContainerHighest)
                                                            .clickable { vm.toggleProgBit(bitPos) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            if (isSet) "1" else "0",
                                                            fontSize = 11.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSet) cs.onPrimary else cs.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                "$startBit",
                                                fontSize = 9.sp,
                                                color = cs.onSurfaceVariant.copy(alpha = 0.7f),
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.width(76.dp))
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

private fun computeProgOp(a: BigInteger, b: BigInteger, op: String): BigInteger = when (op) {
    "+" -> a.add(b)
    "−" -> a.subtract(b)
    "×" -> a.multiply(b)
    "÷" -> if (b.signum() == 0) BigInteger.ZERO else a.divide(b)
    "AND" -> a.and(b)
    "OR" -> a.or(b)
    "XOR" -> a.xor(b)
    "NAND" -> a.and(b).not()
    "NOR" -> a.or(b).not()
    "<<" -> a.shiftLeft(b.toInt().coerceIn(0, 1024))
    ">>" -> a.shiftRight(b.toInt().coerceIn(0, 1024))
    else -> b
}
