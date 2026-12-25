package com.omnicalc.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnicalc.app.data.GraphPlotType
import com.omnicalc.app.engine.AngleUnit
import com.omnicalc.app.engine.GroupingStyle
import com.omnicalc.app.engine.NumberFormatMode
import com.omnicalc.app.engine.NumberFormatter
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.PillBadge
import com.omnicalc.app.ui.components.SectionCard
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.*

@Composable
fun GraphScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val settings by vm.settings.collectAsState()
    val grouping = settings.groupingStyle
    val equations by vm.equations.collectAsState()
    val sliders by vm.sliders.collectAsState()

    var centerX by remember { mutableStateOf(0.0) }
    var centerY by remember { mutableStateOf(0.0) }
    var scale by remember { mutableStateOf(55.0) } // pixels per unit
    var traceMode by remember { mutableStateOf(false) }
    var traceX by remember { mutableStateOf<Double?>(null) }
    var newSliderName by remember { mutableStateOf("") }

    val sliderVars = remember(sliders) {
        sliders.associate { it.name to it.value }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- Interactive Graph Canvas ---
        Surface(
            modifier = Modifier.fillMaxWidth().height(340.dp),
            shape = RoundedCornerShape(24.dp),
            color = cs.surfaceContainerLowest,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Box(Modifier.fillMaxSize()) {
                val gridColor = cs.outlineVariant.copy(alpha = 0.65f)
                val axisColor = cs.onSurfaceVariant.copy(alpha = 0.85f)
                val labelColor = cs.onSurfaceVariant
                val bgHighlight = cs.surface

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(traceMode) {
                            if (traceMode) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val w = size.width
                                    val mathX = centerX + (change.position.x - w / 2.0) / scale
                                    traceX = mathX
                                }
                            } else {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(5.0, 2000.0)
                                    centerX -= pan.x / scale
                                    centerY += pan.y / scale
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val originX = (w / 2.0 - centerX * scale).toFloat()
                    val originY = (h / 2.0 + centerY * scale).toFloat()

                    val minX = centerX - (w / 2.0) / scale
                    val maxX = centerX + (w / 2.0) / scale
                    val minY = centerY - (h / 2.0) / scale
                    val maxY = centerY + (h / 2.0) / scale

                    // Adaptive grid spacing
                    val targetUnits = 75.0 / scale
                    val pow10 = 10.0.pow(floor(log10(targetUnits)))
                    val step = when {
                        targetUnits / pow10 < 2.0 -> pow10
                        targetUnits / pow10 < 5.0 -> 2.0 * pow10
                        else -> 5.0 * pow10
                    }

                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.argb(
                            180,
                            (labelColor.red * 255).toInt(),
                            (labelColor.green * 255).toInt(),
                            (labelColor.blue * 255).toInt()
                        )
                        textSize = 26f
                        isAntiAlias = true
                    }

                    var gx = floor(minX / step) * step
                    while (gx <= maxX) {
                        val sx = (w / 2.0 + (gx - centerX) * scale).toFloat()
                        drawLine(gridColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                        if (abs(gx) > step * 0.1) {
                            val lbl = formatTick(gx, grouping)
                            drawContext.canvas.nativeCanvas.drawText(
                                lbl, sx + 4f, originY.coerceIn(28f, h - 8f) + 22f, paint
                            )
                        }
                        gx += step
                    }
                    var gy = floor(minY / step) * step
                    while (gy <= maxY) {
                        val sy = (h / 2.0 - (gy - centerY) * scale).toFloat()
                        drawLine(gridColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                        if (abs(gy) > step * 0.1) {
                            val lbl = formatTick(gy, grouping)
                            drawContext.canvas.nativeCanvas.drawText(
                                lbl, originX.coerceIn(6f, w - 58f) + 6f, sy - 6f, paint
                            )
                        }
                        gy += step
                    }

                    // Axes
                    if (originX in -4f..(w + 4f)) {
                        drawLine(axisColor, Offset(originX, 0f), Offset(originX, h), strokeWidth = 2.5f)
                    }
                    if (originY in -4f..(h + 4f)) {
                        drawLine(axisColor, Offset(0f, originY), Offset(w, originY), strokeWidth = 2.5f)
                    }

                    // Plot all visible equations
                    equations.filter { it.visible && it.expr.isNotBlank() }.forEach { eq ->
                        val curveColor = Color(eq.colorHex)
                        val path = Path()
                        var started = false
                        var prevY = Double.NaN
                        when (eq.type) {
                            GraphPlotType.CARTESIAN -> {
                                val samples = 420
                                for (i in 0..samples) {
                                    val x = minX + (maxX - minX) * i / samples
                                    val y = runCatching {
                                        vm.engine.evalDouble(eq.expr, sliderVars + ("x" to x), AngleUnit.RAD)
                                    }.getOrDefault(Double.NaN)
                                    if (!y.isFinite() || abs(y - centerY) > (maxY - minY) * 8) {
                                        started = false
                                        prevY = Double.NaN
                                        continue
                                    }
                                    // Root highlight when sign flips near 0
                                    if (prevY.isFinite() && prevY * y <= 0.0 && abs(prevY - y) < (maxY - minY) * 0.5) {
                                        val frac = abs(prevY) / (abs(prevY) + abs(y)).coerceAtLeast(1e-12)
                                        val rx = minX + (maxX - minX) * (i - 1 + frac) / samples
                                        val rsx = (w / 2.0 + (rx - centerX) * scale).toFloat()
                                        if (originY in 0f..h) {
                                            drawCircle(bgHighlight, radius = 7f, center = Offset(rsx, originY))
                                            drawCircle(curveColor, radius = 4.5f, center = Offset(rsx, originY))
                                        }
                                    }
                                    val sx = (w / 2.0 + (x - centerX) * scale).toFloat()
                                    val sy = (h / 2.0 - (y - centerY) * scale).toFloat()
                                    if (!started || (prevY.isFinite() && abs(y - prevY) > (maxY - minY) * 2.5)) {
                                        path.moveTo(sx, sy)
                                        started = true
                                    } else {
                                        path.lineTo(sx, sy)
                                    }
                                    prevY = y
                                }
                            }
                            GraphPlotType.POLAR -> {
                                val samples = 600
                                val maxT = 6.0 * PI
                                for (i in 0..samples) {
                                    val t = maxT * i / samples
                                    val r = runCatching {
                                        vm.engine.evalDouble(eq.expr, sliderVars + ("theta" to t) + ("t" to t) + ("x" to t), AngleUnit.RAD)
                                    }.getOrDefault(Double.NaN)
                                    if (!r.isFinite() || abs(r) > 1000) { started = false; continue }
                                    val x = r * cos(t)
                                    val y = r * sin(t)
                                    val sx = (w / 2.0 + (x - centerX) * scale).toFloat()
                                    val sy = (h / 2.0 - (y - centerY) * scale).toFloat()
                                    if (!started) { path.moveTo(sx, sy); started = true } else path.lineTo(sx, sy)
                                }
                            }
                            GraphPlotType.PARAMETRIC -> {
                                val samples = 500
                                val tMin = -2.0 * PI
                                val tMax = 2.0 * PI
                                for (i in 0..samples) {
                                    val t = tMin + (tMax - tMin) * i / samples
                                    val vars = sliderVars + ("t" to t) + ("x" to t)
                                    val x = runCatching { vm.engine.evalDouble(eq.expr, vars, AngleUnit.RAD) }.getOrDefault(Double.NaN)
                                    val y = runCatching { vm.engine.evalDouble(eq.exprY, vars, AngleUnit.RAD) }.getOrDefault(Double.NaN)
                                    if (!x.isFinite() || !y.isFinite()) { started = false; continue }
                                    val sx = (w / 2.0 + (x - centerX) * scale).toFloat()
                                    val sy = (h / 2.0 - (y - centerY) * scale).toFloat()
                                    if (!started) { path.moveTo(sx, sy); started = true } else path.lineTo(sx, sy)
                                }
                            }
                        }
                        drawPath(path, curveColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                    }

                    // Trace crosshair
                    if (traceMode && traceX != null) {
                        val tx = traceX!!
                        val sx = (w / 2.0 + (tx - centerX) * scale).toFloat()
                        drawLine(axisColor.copy(alpha = 0.5f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 2f)
                        equations.filter { it.visible && it.type == GraphPlotType.CARTESIAN && it.expr.isNotBlank() }.forEach { eq ->
                            val ty = runCatching {
                                vm.engine.evalDouble(eq.expr, sliderVars + ("x" to tx), AngleUnit.RAD)
                            }.getOrDefault(Double.NaN)
                            if (ty.isFinite()) {
                                val sy = (h / 2.0 - (ty - centerY) * scale).toFloat()
                                drawCircle(Color(eq.colorHex), radius = 9f, center = Offset(sx, sy))
                                drawCircle(Color.White, radius = 4f, center = Offset(sx, sy))
                            }
                        }
                    }
                }

                // Overlay controls
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillBadge(if (traceMode) "Trace ON" else "Pan/Zoom", active = traceMode) {
                        traceMode = !traceMode
                        if (!traceMode) traceX = null
                    }
                    PillBadge("Reset") { centerX = 0.0; centerY = 0.0; scale = 55.0 }
                }

                // Live trace coordinate readout
                if (traceMode && traceX != null) {
                    val tx = traceX!!
                    val firstEq = equations.firstOrNull { it.visible && it.type == GraphPlotType.CARTESIAN && it.expr.isNotBlank() }
                    val ty = firstEq?.let {
                        runCatching { vm.engine.evalDouble(it.expr, sliderVars + ("x" to tx), AngleUnit.RAD) }.getOrNull()
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceContainerHigh.copy(alpha = 0.92f),
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                    ) {
                        Text(
                            text = "x = ${formatTick(tx, grouping)}" + (if (ty != null && ty.isFinite()) "   y = ${formatTick(ty, grouping)}" else ""),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = cs.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // --- Quick Presets ---
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Wave" to { vm.addEquation("sin(x)*exp(-0.1*abs(x))", GraphPlotType.CARTESIAN) },
                "Cubic" to { vm.addEquation("x^3 - 3*x", GraphPlotType.CARTESIAN) },
                "Rose Polar" to { vm.addEquation("3*cos(5*t)", GraphPlotType.POLAR) },
                "Spiral" to { vm.addEquation("0.4*t", GraphPlotType.POLAR) },
                "Bell Curve" to { vm.addEquation("4*normpdf(x, 0, 1)", GraphPlotType.CARTESIAN) }
            ).forEach { (label, onAdd) ->
                SuggestionChip(onClick = onAdd, label = { Text("+ $label") })
            }
        }

        // --- Equations List ---
        SectionCard(title = "Equations") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                equations.forEach { eq ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (eq.visible) Color(eq.colorHex) else Color(eq.colorHex).copy(alpha = 0.25f))
                                .clickable { vm.updateEquation(eq.id) { it.copy(visible = !it.visible) } }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = eq.expr,
                                onValueChange = { txt -> vm.updateEquation(eq.id) { it.copy(expr = txt) } },
                                label = { Text(eq.type.label) },
                                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (eq.type == GraphPlotType.PARAMETRIC) {
                                Spacer(Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = eq.exprY,
                                    onValueChange = { txt -> vm.updateEquation(eq.id) { it.copy(exprY = txt) } },
                                    label = { Text("y(t)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        IconButton(onClick = { vm.removeEquation(eq.id) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Close, "Remove", tint = cs.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { vm.addEquation("", GraphPlotType.CARTESIAN) }, modifier = Modifier.weight(1f)) {
                        Text("+ y=f(x)")
                    }
                    FilledTonalButton(onClick = { vm.addEquation("2+cos(4*t)", GraphPlotType.POLAR) }, modifier = Modifier.weight(1f)) {
                        Text("+ Polar")
                    }
                    FilledTonalButton(onClick = { vm.addEquation("3*cos(2*t)", GraphPlotType.PARAMETRIC) }, modifier = Modifier.weight(1f)) {
                        Text("+ Param")
                    }
                }
            }
        }

        // --- Parameter Sliders ---
        SectionCard(title = "Live Parameter Sliders") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sliders.forEach { sl ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${sl.name} = ${String.format(Locale.US, "%.2f", sl.value)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.width(86.dp),
                            color = cs.secondary
                        )
                        Slider(
                            value = sl.value.toFloat(),
                            onValueChange = { vm.updateSlider(sl.name, it.toDouble()) },
                            valueRange = sl.min.toFloat()..sl.max.toFloat(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newSliderName,
                        onValueChange = { newSliderName = it.filter(Char::isLetter).take(3) },
                        label = { Text("Add param (e.g. k)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        vm.addSlider(newSliderName)
                        newSliderName = ""
                    }) { Text("Add") }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun formatTick(v: Double, grouping: GroupingStyle): String {
    if (abs(v) < 1e-9) return "0"
    return if (abs(v) >= 1e9 || abs(v) < 0.01) {
        String.format(Locale.US, "%.1e", v)
    } else if (abs(v) >= 1000) {
        NumberFormatter.formatDecimal(
            BigDecimal.valueOf(v),
            NumberFormatMode.AUTO,
            10,
            2,
            grouping
        )
    } else if (abs(v - round(v)) < 1e-6) {
        round(v).toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
    }
}
