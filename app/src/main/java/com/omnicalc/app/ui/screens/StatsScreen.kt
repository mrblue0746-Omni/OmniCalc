package com.omnicalc.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.omnicalc.app.engine.DescriptiveStats
import com.omnicalc.app.engine.NumberFormatMode
import com.omnicalc.app.engine.NumberFormatter
import com.omnicalc.app.engine.RegressionResult
import com.omnicalc.app.engine.StatsEngine
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.ResultBox
import com.omnicalc.app.ui.components.SectionCard
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs

@Composable
fun StatsScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val settings by vm.settings.collectAsState()
    var tab by remember { mutableStateOf(0) } // 0=Describe, 1=Regression, 2=Distributions

    var dataInput by remember { mutableStateOf("12, 15, 18, 22, 22, 25, 29, 31, 35, 42") }
    var stats by remember { mutableStateOf<DescriptiveStats?>(null) }
    var statsErr by remember { mutableStateOf<String?>(null) }

    var pairsInput by remember { mutableStateOf("1, 2.3\n2, 4.1\n3, 5.9\n4, 8.2\n5, 9.8\n6, 12.1") }
    var regType by remember { mutableStateOf(0) }
    var regResult by remember { mutableStateOf<RegressionResult?>(null) }
    var regPoints by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }
    var regErr by remember { mutableStateOf<String?>(null) }

    var distType by remember { mutableStateOf(0) } // 0=Normal, 1=Binomial, 2=Poisson
    var p1 by remember { mutableStateOf("1.96") }
    var p2 by remember { mutableStateOf("0") }
    var p3 by remember { mutableStateOf("1") }
    var distOut by remember { mutableStateOf("") }

    fun fmt(v: Double?): String {
        if (v == null || !v.isFinite()) return "—"
        return if (v == 0.0 || (abs(v) >= 1e-4 && abs(v) < 1e12)) {
            NumberFormatter.formatDecimal(
                BigDecimal.valueOf(if (v == 0.0) 0.0 else v),
                NumberFormatMode.AUTO,
                6,
                4,
                settings.groupingStyle
            )
        } else {
            String.format(Locale.US, "%.6g", v)
        }
    }

    LaunchedEffect(Unit) {
        stats = runCatching {
            StatsEngine.describe(dataInput.split(Regex("[,\\s;]+")).mapNotNull { it.toDoubleOrNull() })
        }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Describe", "Regression", "Distributions").forEachIndexed { idx, lbl ->
                SegmentedButton(selected = tab == idx, onClick = { tab = idx }, shape = SegmentedButtonDefaults.itemShape(idx, 3)) {
                    Text(lbl, maxLines = 1)
                }
            }
        }

        when (tab) {
            0 -> {
                SectionCard(title = "Dataset (unlimited values)") {
                    OutlinedTextField(
                        value = dataInput,
                        onValueChange = { dataInput = it },
                        label = { Text("Paste CSV, spaces, or newlines") },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        try {
                            val nums = dataInput.split(Regex("[,\\s;]+")).filter { it.isNotBlank() }.map { it.toDouble() }
                            stats = StatsEngine.describe(nums)
                            statsErr = null
                        } catch (e: Exception) {
                            statsErr = e.message ?: "Invalid numbers"
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Analyze Dataset") }
                    statsErr?.let { Text(it, color = cs.error, modifier = Modifier.padding(top = 6.dp)) }
                }

                stats?.let { s ->
                    SectionCard(title = "Summary Statistics (n = ${s.count}) • tap value for Calc") {
                        val rows = listOf(
                            Triple("Mean", fmt(s.mean), s.mean),
                            Triple("Median", fmt(s.median), s.median),
                            Triple("Mode", if (s.mode.isEmpty()) "None" else s.mode.joinToString(", ") { fmt(it) }, s.mode.firstOrNull()),
                            Triple("Sum", fmt(s.sum), s.sum),
                            Triple("Std Dev (sample s)", fmt(s.stdSample), s.stdSample),
                            Triple("Std Dev (pop σ)", fmt(s.stdPop), s.stdPop),
                            Triple("Variance (sample s²)", fmt(s.varSample), s.varSample),
                            Triple("Variance (pop σ²)", fmt(s.varPop), s.varPop),
                            Triple("Min / Max", "${fmt(s.min)}  /  ${fmt(s.max)}", null),
                            Triple("Range", fmt(s.range), s.range),
                            Triple("Q1 / Q3 / IQR", "${fmt(s.q1)} / ${fmt(s.q3)} / ${fmt(s.iqr)}", null),
                            Triple("Geometric Mean", fmt(s.geoMean), s.geoMean),
                            Triple("Harmonic Mean", fmt(s.harmonicMean), s.harmonicMean),
                            Triple("Skewness", fmt(s.skewness), s.skewness),
                            Triple("Excess Kurtosis", fmt(s.kurtosis), s.kurtosis)
                        )
                        rows.forEach { (k, v, raw) ->
                            val rowMod = if (raw != null && raw.isFinite()) {
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.sendToCalculator(BigDecimal.valueOf(raw).stripTrailingZeros().toPlainString()) }
                                    .padding(vertical = 4.dp)
                            } else {
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            }
                            Row(rowMod, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), color = if (raw != null && raw.isFinite()) cs.primary else cs.onSurface)
                            }
                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
            }

            1 -> {
                SectionCard(title = "Curve Fitting & Regression") {
                    OutlinedTextField(
                        value = pairsInput,
                        onValueChange = { pairsInput = it },
                        label = { Text("x, y pairs (one per line)") },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Linear", "Quad", "Exp", "Log").forEachIndexed { i, lbl ->
                            FilterChip(selected = regType == i, onClick = { regType = i }, label = { Text(lbl) }, modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        try {
                            val pts = pairsInput.lines().filter { it.isNotBlank() }.map { line ->
                                val parts = line.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
                                parts[0].toDouble() to parts[1].toDouble()
                            }
                            regPoints = pts
                            val xs = pts.map { it.first }
                            val ys = pts.map { it.second }
                            regResult = when (regType) {
                                0 -> StatsEngine.linearRegression(xs, ys)
                                1 -> StatsEngine.quadraticRegression(xs, ys)
                                2 -> StatsEngine.exponentialRegression(xs, ys)
                                else -> StatsEngine.logarithmicRegression(xs, ys)
                            }
                            regErr = null
                        } catch (e: Exception) {
                            regErr = e.message ?: "Invalid (x, y) data"
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Fit Model") }
                    regErr?.let { Text(it, color = cs.error) }
                }

                regResult?.let { reg ->
                    ResultBox("${reg.type} Fit (R² = ${String.format(Locale.US, "%.6f", reg.r2)})", reg.equation, accent = cs.primary)
                    // Scatter + Trendline Chart
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                    ) {
                        val ptColor = cs.secondary
                        val lineColor = cs.primary
                        Canvas(Modifier.fillMaxSize().padding(18.dp)) {
                            val xs = regPoints.map { it.first }
                            val ys = regPoints.map { it.second }
                            val minX = xs.min(); val maxX = xs.max()
                            val minY = ys.min(); val maxY = ys.max()
                            val rx = (maxX - minX).coerceAtLeast(1e-6)
                            val ry = (maxY - minY).coerceAtLeast(1e-6)
                            val padX = rx * 0.1; val padY = ry * 0.15
                            fun toX(x: Double) = ((x - (minX - padX)) / (rx + 2 * padX) * size.width).toFloat()
                            fun toY(y: Double) = (size.height - (y - (minY - padY)) / (ry + 2 * padY) * size.height).toFloat()

                            val path = Path()
                            for (i in 0..80) {
                                val x = minX + rx * i / 80.0
                                val y = reg.predict(x)
                                if (y.isFinite()) {
                                    if (i == 0) path.moveTo(toX(x), toY(y)) else path.lineTo(toX(x), toY(y))
                                }
                            }
                            drawPath(path, lineColor, style = Stroke(width = 4f))
                            regPoints.forEach { (x, y) ->
                                drawCircle(ptColor, radius = 7f, center = Offset(toX(x), toY(y)))
                            }
                        }
                    }
                }
            }

            2 -> {
                SectionCard(title = "Probability Distributions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Normal", "Binomial", "Poisson").forEachIndexed { idx, lbl ->
                            FilterChip(selected = distType == idx, onClick = {
                                distType = idx
                                when (idx) {
                                    0 -> { p1 = "1.96"; p2 = "0"; p3 = "1" }
                                    1 -> { p1 = "5"; p2 = "10"; p3 = "0.5" }
                                    else -> { p1 = "4"; p2 = "3.5" }
                                }
                            }, label = { Text(lbl) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = p1, onValueChange = { p1 = it },
                        label = { Text(if (distType == 0) "x (or z-score)" else "k (successes/events)") },
                        keyboardOptions = KeyboardOptions(keyboardType = if (distType == 0) KeyboardType.Decimal else KeyboardType.Number),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = p2, onValueChange = { p2 = it },
                        label = { Text(when (distType) { 0 -> "Mean μ"; 1 -> "Trials n"; else -> "Rate λ" }) },
                        keyboardOptions = KeyboardOptions(keyboardType = if (distType == 1) KeyboardType.Number else KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    if (distType != 2) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = p3, onValueChange = { p3 = it },
                            label = { Text(if (distType == 0) "Std Dev σ" else "Probability p") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        distOut = try {
                            when (distType) {
                                0 -> {
                                    val x = p1.toDouble(); val m = p2.toDouble(); val s = p3.toDouble()
                                    "PDF f(x) = ${fmt(StatsEngine.normalPdf(x, m, s))}\n" +
                                        "CDF P(X ≤ x) = ${fmt(StatsEngine.normalCdf(x, m, s))}\n" +
                                        "Upper Tail P(X > x) = ${fmt(1.0 - StatsEngine.normalCdf(x, m, s))}"
                                }
                                1 -> {
                                    val k = p1.toInt(); val n = p2.toInt(); val pr = p3.toDouble()
                                    val pmf = StatsEngine.binomialPmf(k, n, pr)
                                    val cdf = (0..k).sumOf { StatsEngine.binomialPmf(it, n, pr) }
                                    "PMF P(X = $k) = ${fmt(pmf)}\nCDF P(X ≤ $k) = ${fmt(cdf)}"
                                }
                                else -> {
                                    val k = p1.toInt(); val lam = p2.toDouble()
                                    val pmf = StatsEngine.poissonPmf(k, lam)
                                    val cdf = (0..k).sumOf { StatsEngine.poissonPmf(it, lam) }
                                    "PMF P(X = $k) = ${fmt(pmf)}\nCDF P(X ≤ $k) = ${fmt(cdf)}"
                                }
                            }
                        } catch (e: Exception) {
                            "Error: ${e.message}"
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Calculate Probability") }
                }
                if (distOut.isNotEmpty()) ResultBox("Distribution Result", distOut, accent = cs.tertiary)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
