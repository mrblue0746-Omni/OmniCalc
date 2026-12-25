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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import com.omnicalc.app.ui.theme.OmniIcons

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
    var traceY by remember { mutableStateOf<Double?>(null) }
    var newSliderName by remember { mutableStateOf("") }
    var sliderError by remember { mutableStateOf<String?>(null) }
    var editingSlider by remember { mutableStateOf<com.omnicalc.app.data.GraphSlider?>(null) }

    val sliderVars = remember(sliders) {
        sliders.associate { it.name to it.value }
    }
    val compiledExprs = remember(equations) {
        equations.associate { eq ->
            eq.id to (vm.engine.compileDouble(eq.expr) to vm.engine.compileDouble(eq.exprY))
        }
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
                                    val h = size.height
                                    traceX = centerX + (change.position.x - w / 2.0) / scale
                                    traceY = centerY - (change.position.y - h / 2.0) / scale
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

                    // Plot all visible equations using pre-compiled ASTs (zero per-sample tokenization)
                    val evalVars = HashMap<String, Double>(sliderVars.size + 4)
                    equations.filter { it.visible && it.expr.isNotBlank() }.forEach { eq ->
                        val pair = compiledExprs[eq.id] ?: return@forEach
                        val compX = pair.first ?: return@forEach
                        val compY = pair.second
                        val curveColor = Color(eq.colorHex)
                        val path = Path()
                        var started = false
                        var prevY = Double.NaN
                        evalVars.clear()
                        evalVars.putAll(sliderVars)
                        when (eq.type) {
                            GraphPlotType.CARTESIAN -> {
                                val samples = 420
                                for (i in 0..samples) {
                                    val x = minX + (maxX - minX) * i / samples
                                    evalVars["x"] = x
                                    val y = vm.engine.evalCompiled(compX, evalVars, AngleUnit.RAD)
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
                            GraphPlotType.CARTESIAN_Y -> {
                                val samples = 420
                                var prevX = Double.NaN
                                for (i in 0..samples) {
                                    val y = minY + (maxY - minY) * i / samples
                                    evalVars["y"] = y
                                    val x = vm.engine.evalCompiled(compX, evalVars, AngleUnit.RAD)
                                    if (!x.isFinite() || abs(x - centerX) > (maxX - minX) * 8) {
                                        started = false
                                        prevX = Double.NaN
                                        continue
                                    }
                                    // Y-intercept highlight when x crosses 0
                                    if (prevX.isFinite() && prevX * x <= 0.0 && abs(prevX - x) < (maxX - minX) * 0.5) {
                                        val frac = abs(prevX) / (abs(prevX) + abs(x)).coerceAtLeast(1e-12)
                                        val ry = minY + (maxY - minY) * (i - 1 + frac) / samples
                                        val rsy = (h / 2.0 - (ry - centerY) * scale).toFloat()
                                        if (originX in 0f..w) {
                                            drawCircle(bgHighlight, radius = 7f, center = Offset(originX, rsy))
                                            drawCircle(curveColor, radius = 4.5f, center = Offset(originX, rsy))
                                        }
                                    }
                                    val sx = (w / 2.0 + (x - centerX) * scale).toFloat()
                                    val sy = (h / 2.0 - (y - centerY) * scale).toFloat()
                                    if (!started || (prevX.isFinite() && abs(x - prevX) > (maxX - minX) * 2.5)) {
                                        path.moveTo(sx, sy)
                                        started = true
                                    } else {
                                        path.lineTo(sx, sy)
                                    }
                                    prevX = x
                                }
                            }
                            GraphPlotType.POLAR -> {
                                val samples = 600
                                val maxT = 6.0 * PI
                                for (i in 0..samples) {
                                    val t = maxT * i / samples
                                    evalVars["theta"] = t
                                    evalVars["t"] = t
                                    evalVars["x"] = t
                                    val r = vm.engine.evalCompiled(compX, evalVars, AngleUnit.RAD)
                                    if (!r.isFinite() || abs(r) > 1000) { started = false; continue }
                                    val x = r * cos(t)
                                    val y = r * sin(t)
                                    val sx = (w / 2.0 + (x - centerX) * scale).toFloat()
                                    val sy = (h / 2.0 - (y - centerY) * scale).toFloat()
                                    if (!started) { path.moveTo(sx, sy); started = true } else path.lineTo(sx, sy)
                                }
                            }
                            GraphPlotType.PARAMETRIC -> {
                                if (compY == null) return@forEach
                                val samples = 500
                                val tMin = -2.0 * PI
                                val tMax = 2.0 * PI
                                for (i in 0..samples) {
                                    val t = tMin + (tMax - tMin) * i / samples
                                    evalVars["t"] = t
                                    evalVars["x"] = t
                                    val x = vm.engine.evalCompiled(compX, evalVars, AngleUnit.RAD)
                                    val y = vm.engine.evalCompiled(compY, evalVars, AngleUnit.RAD)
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
                        val cartesianXEqs = equations.filter { it.visible && it.type == GraphPlotType.CARTESIAN && it.expr.isNotBlank() }
                        val cartesianYEqs = equations.filter { it.visible && it.type == GraphPlotType.CARTESIAN_Y && it.expr.isNotBlank() }
                        if (cartesianXEqs.isNotEmpty()) {
                            val tx = traceX!!
                            val sx = (w / 2.0 + (tx - centerX) * scale).toFloat()
                            drawLine(axisColor.copy(alpha = 0.5f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 2f)
                            evalVars.clear()
                            evalVars.putAll(sliderVars)
                            evalVars["x"] = tx
                            cartesianXEqs.forEach { eq ->
                                val comp = compiledExprs[eq.id]?.first ?: return@forEach
                                val ty = vm.engine.evalCompiled(comp, evalVars, AngleUnit.RAD)
                                if (ty.isFinite()) {
                                    val sy = (h / 2.0 - (ty - centerY) * scale).toFloat()
                                    drawCircle(Color(eq.colorHex), radius = 9f, center = Offset(sx, sy))
                                    drawCircle(Color.White, radius = 4f, center = Offset(sx, sy))
                                }
                            }
                        }
                        if (cartesianYEqs.isNotEmpty() && traceY != null) {
                            val ty = traceY!!
                            val sy = (h / 2.0 - (ty - centerY) * scale).toFloat()
                            drawLine(axisColor.copy(alpha = 0.5f), Offset(0f, sy), Offset(w, sy), strokeWidth = 2f)
                            evalVars.clear()
                            evalVars.putAll(sliderVars)
                            evalVars["y"] = ty
                            cartesianYEqs.forEach { eq ->
                                val comp = compiledExprs[eq.id]?.first ?: return@forEach
                                val tx = vm.engine.evalCompiled(comp, evalVars, AngleUnit.RAD)
                                if (tx.isFinite()) {
                                    val sx = (w / 2.0 + (tx - centerX) * scale).toFloat()
                                    drawCircle(Color(eq.colorHex), radius = 9f, center = Offset(sx, sy))
                                    drawCircle(Color.White, radius = 4f, center = Offset(sx, sy))
                                }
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
                        if (!traceMode) {
                            traceX = null
                            traceY = null
                        }
                    }
                    PillBadge("Reset") { centerX = 0.0; centerY = 0.0; scale = 55.0 }
                }

                // Live trace coordinate readout
                if (traceMode && traceX != null) {
                    val firstXEq = equations.firstOrNull { it.visible && it.type == GraphPlotType.CARTESIAN && it.expr.isNotBlank() }
                    val firstYEq = equations.firstOrNull { it.visible && it.type == GraphPlotType.CARTESIAN_Y && it.expr.isNotBlank() }
                    val lines = buildList {
                        if (firstXEq != null) {
                            val tx = traceX!!
                            val comp = compiledExprs[firstXEq.id]?.first
                            val ty = comp?.let { vm.engine.evalCompiled(it, sliderVars + ("x" to tx), AngleUnit.RAD) }
                            add("x = ${formatTick(tx, grouping)}" + (if (ty != null && ty.isFinite()) "   y = ${formatTick(ty, grouping)}" else ""))
                        }
                        if (firstYEq != null && traceY != null) {
                            val ty = traceY!!
                            val comp = compiledExprs[firstYEq.id]?.first
                            val tx = comp?.let { vm.engine.evalCompiled(it, sliderVars + ("y" to ty), AngleUnit.RAD) }
                            add("y = ${formatTick(ty, grouping)}" + (if (tx != null && tx.isFinite()) "   x = ${formatTick(tx, grouping)}" else ""))
                        }
                        if (isEmpty()) {
                            add("x = ${formatTick(traceX!!, grouping)}" + (if (traceY != null) "   y = ${formatTick(traceY!!, grouping)}" else ""))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceContainerHigh.copy(alpha = 0.92f),
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                    ) {
                        Text(
                            text = lines.joinToString("\n"),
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
                "Side Parabola" to { vm.addEquation("0.2*y^2 - 2", GraphPlotType.CARTESIAN_Y) },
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
                            val hint = when (eq.type) {
                                GraphPlotType.CARTESIAN -> "e.g. a*sin(b*x)"
                                GraphPlotType.CARTESIAN_Y -> "e.g. 0.2*y^2 - 2"
                                GraphPlotType.POLAR -> "e.g. 2+cos(4*t)"
                                GraphPlotType.PARAMETRIC -> "e.g. 3*cos(2*t)"
                            }
                            OutlinedTextField(
                                value = eq.expr,
                                onValueChange = { txt -> vm.updateEquation(eq.id) { it.copy(expr = txt) } },
                                label = { Text(eq.type.label) },
                                placeholder = { Text(hint, fontFamily = FontFamily.Monospace, fontSize = 13.sp) },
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { vm.addEquation("", GraphPlotType.CARTESIAN) }, modifier = Modifier.weight(1f)) {
                            Text("+ y=f(x)")
                        }
                        FilledTonalButton(onClick = { vm.addEquation("", GraphPlotType.CARTESIAN_Y) }, modifier = Modifier.weight(1f)) {
                            Text("+ x=f(y)")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { vm.addEquation("2+cos(4*t)", GraphPlotType.POLAR) }, modifier = Modifier.weight(1f)) {
                            Text("+ Polar")
                        }
                        FilledTonalButton(onClick = { vm.addEquation("3*cos(2*t)", GraphPlotType.PARAMETRIC) }, modifier = Modifier.weight(1f)) {
                            Text("+ Param")
                        }
                    }
                }
            }
        }

        // --- Parameter Sliders ---
        SectionCard(title = "Live Parameter Sliders") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Use parameter names in any equation (e.g. a*cos(b*x)).",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    TextButton(
                        onClick = {
                            vm.resetSliders()
                            sliderError = null
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(OmniIcons.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (sliders.isEmpty()) {
                    Text(
                        "No parameters. Add one below or tap Reset for defaults (a, b).",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
                sliders.forEach { sl ->
                    val tokenRegex = remember(sl.name) { Regex("\\b${Regex.escape(sl.name)}\\b(?!\\s*\\()") }
                    val usedVisible = remember(sl.name, equations) {
                        equations.any { eq ->
                            eq.visible && (tokenRegex.containsMatchIn(eq.expr) || (eq.type == GraphPlotType.PARAMETRIC && tokenRegex.containsMatchIn(eq.exprY)))
                        }
                    }
                    val usedHidden = remember(sl.name, equations, usedVisible) {
                        !usedVisible && equations.any { eq ->
                            !eq.visible && (tokenRegex.containsMatchIn(eq.expr) || (eq.type == GraphPlotType.PARAMETRIC && tokenRegex.containsMatchIn(eq.exprY)))
                        }
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                modifier = Modifier
                                    .width(86.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { editingSlider = sl }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "${sl.name} = ${String.format(Locale.US, "%.2f", sl.value)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                    color = if (usedVisible) cs.secondary else cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    "${formatTick(sl.min, grouping)}..${formatTick(sl.max, grouping)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = FontFamily.Monospace),
                                    color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                                    maxLines = 1
                                )
                            }
                            Slider(
                                value = sl.value.toFloat().coerceIn(sl.min.toFloat(), sl.max.toFloat()),
                                onValueChange = { vm.updateSlider(sl.name, it.toDouble()) },
                                valueRange = sl.min.toFloat()..sl.max.toFloat(),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { vm.removeSlider(sl.name) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, "Delete parameter ${sl.name}", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (!usedVisible) {
                            Text(
                                text = if (usedHidden) "In a hidden equation — tap its color dot above to show."
                                else "Not used in any visible equation (try e.g. ${sl.name}*x).",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newSliderName,
                        onValueChange = {
                            newSliderName = it.filter(Char::isLetter).take(3)
                            sliderError = null
                        },
                        label = { Text("Add param (e.g. k)") },
                        isError = sliderError != null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val err = vm.addSlider(newSliderName)
                        sliderError = err
                        if (err == null) newSliderName = ""
                    }) { Text("Add") }
                }
                sliderError?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = cs.error)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    editingSlider?.let { target ->
        var minTxt by remember(target.name) { mutableStateOf(target.min.toString()) }
        var maxTxt by remember(target.name) { mutableStateOf(target.max.toString()) }
        var rangeErr by remember(target.name) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { editingSlider = null },
            title = { Text("Range for '${target.name}'") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minTxt,
                        onValueChange = { minTxt = it; rangeErr = null },
                        label = { Text("Min") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                        )
                    )
                    OutlinedTextField(
                        value = maxTxt,
                        onValueChange = { maxTxt = it; rangeErr = null },
                        label = { Text("Max") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                        )
                    )
                    rangeErr?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = cs.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val mn = minTxt.trim().toDoubleOrNull()
                    val mx = maxTxt.trim().toDoubleOrNull()
                    if (mn == null || mx == null) {
                        rangeErr = "Enter valid numbers"
                    } else {
                        val err = vm.updateSliderRange(target.name, mn, mx)
                        if (err != null) rangeErr = err else editingSlider = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingSlider = null }) { Text("Cancel") }
            }
        )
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
