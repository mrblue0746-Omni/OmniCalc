package com.omnicalc.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.omnicalc.app.engine.*
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.PillBadge
import com.omnicalc.app.ui.components.ResultBox
import com.omnicalc.app.ui.components.SectionCard
import java.math.BigDecimal

@Composable
fun MatrixScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val settings by vm.settings.collectAsState()
    var tab by remember { mutableStateOf(0) } // 0 = Matrix, 1 = Vector

    var matARows by remember { mutableStateOf(3) }
    var matACols by remember { mutableStateOf(3) }
    var matAText by remember { mutableStateOf("2, 1, -1\n-3, -1, 2\n-2, 1, 2") }
    var matBText by remember { mutableStateOf("8\n-11\n-3") }
    var matResult by remember { mutableStateOf("Tap an operation above") }
    var matError by remember { mutableStateOf<String?>(null) }

    var vecAText by remember { mutableStateOf("3, -1, 4") }
    var vecBText by remember { mutableStateOf("2, 5, -2") }
    var vecResult by remember { mutableStateOf("") }
    var lastScalarToCalc by remember { mutableStateOf<String?>(null) }

    fun parseMat(text: String): Matrix {
        val rows = text.trim().lines().filter { it.isNotBlank() }.map { line ->
            line.split(Regex("[,\\s]+")).filter { it.isNotBlank() }.map {
                runCatching { BigDecimal(it) }.getOrElse { throw CalculationException("Invalid number '$it'") }
            }
        }
        if (rows.isEmpty()) throw CalculationException("Matrix is empty")
        val cols = rows[0].size
        if (rows.any { it.size != cols }) throw CalculationException("All rows must have the same column count")
        return rows
    }

    fun parseVec(text: String): List<BigDecimal> =
        text.split(Regex("[,\\s]+")).filter { it.isNotBlank() }.map {
            runCatching { BigDecimal(it) }.getOrElse { throw CalculationException("Invalid vector component '$it'") }
        }

    fun runMatOp(label: String, block: (Matrix, Matrix?) -> String) {
        try {
            val a = parseMat(matAText)
            val b = runCatching { parseMat(matBText) }.getOrNull()
            matError = null
            matResult = "$label:\n${block(a, b)}"
        } catch (e: Exception) {
            matError = e.message ?: "Matrix error"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(selected = tab == 0, onClick = { tab = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                Text("Arbitrary Matrices")
            }
            SegmentedButton(selected = tab == 1, onClick = { tab = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                Text("Vectors (2D–ND)")
            }
        }

        if (tab == 0) {
            SectionCard(title = "Matrix A (any M×N)") {
                Text(
                    "Enter rows on new lines, values separated by spaces or commas. No 3×3 limit!",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = matAText,
                    onValueChange = { matAText = it },
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    PillBadge("2×2 Demo") { matAText = "4, 7\n2, 6"; matBText = "1, 0\n0, 1" }
                    PillBadge("3×3 System") { matAText = "2, 1, -1\n-3, -1, 2\n-2, 1, 2"; matBText = "8\n-11\n-3" }
                    PillBadge("4×4 Identity") {
                        matAText = MatrixEngine.formatMatrix(MatrixEngine.identity(4)).replace("[", "").replace("]", "")
                    }
                    PillBadge("Expand +1×1") {
                        runCatching {
                            val a = parseMat(matAText)
                            val expanded = a.map { it + BigDecimal.ZERO } + listOf(List(a[0].size + 1) { BigDecimal.ZERO })
                            matAText = expanded.joinToString("\n") { row -> row.joinToString(", ") { it.stripTrailingZeros().toPlainString() } }
                            matARows = expanded.size
                            matACols = expanded[0].size
                        }
                    }
                }
            }

            SectionCard(title = "Matrix B / RHS Vector b") {
                OutlinedTextField(
                    value = matBText,
                    onValueChange = { matBText = it },
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    minLines = 2,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionCard(title = "Operations") {
                val ops = listOf(
                    "det(A)" to {
                        runMatOp("det(A)") { a, _ ->
                            val det = MatrixEngine.determinant(a)
                            lastScalarToCalc = det.stripTrailingZeros().toPlainString()
                            NumberFormatter.formatDecimal(det, NumberFormatMode.AUTO, 14, 4, settings.groupingStyle)
                        }
                    },
                    "A⁻¹" to { lastScalarToCalc = null; runMatOp("A⁻¹") { a, _ -> MatrixEngine.formatMatrix(MatrixEngine.inverse(a), 8) } },
                    "RREF(A)" to { lastScalarToCalc = null; runMatOp("RREF(A)") { a, _ -> MatrixEngine.formatMatrix(MatrixEngine.rref(a), 8) } },
                    "Rank(A)" to {
                        runMatOp("Rank(A)") { a, _ ->
                            val rk = MatrixEngine.rank(a).toString()
                            lastScalarToCalc = rk
                            rk
                        }
                    },
                    "Aᵀ" to { lastScalarToCalc = null; runMatOp("Transpose Aᵀ") { a, _ -> MatrixEngine.formatMatrix(MatrixEngine.transpose(a), 8) } },
                    "Trace" to {
                        runMatOp("Trace(A)") { a, _ ->
                            val tr = MatrixEngine.trace(a)
                            lastScalarToCalc = tr.stripTrailingZeros().toPlainString()
                            NumberFormatter.formatDecimal(tr, NumberFormatMode.AUTO, 14, 4, settings.groupingStyle)
                        }
                    },
                    "A²" to { lastScalarToCalc = null; runMatOp("A²") { a, _ -> MatrixEngine.formatMatrix(MatrixEngine.power(a, 2), 8) } },
                    "A³" to { lastScalarToCalc = null; runMatOp("A³") { a, _ -> MatrixEngine.formatMatrix(MatrixEngine.power(a, 3), 8) } },
                    "Solve Ax=b" to {
                        lastScalarToCalc = null
                        runMatOp("Solution x (Ax = b)") { a, b ->
                            val bm = b ?: throw CalculationException("Provide vector b in Matrix B")
                            val rhs = bm.flatten()
                            val sol = MatrixEngine.solveLinearSystem(a, rhs)
                            sol.mapIndexed { idx, v -> "x${idx + 1} = ${NumberFormatter.formatDecimal(v, NumberFormatMode.AUTO, 12, 4, settings.groupingStyle)}" }
                                .joinToString("\n")
                        }
                    },
                    "Eigen (2×2)" to {
                        lastScalarToCalc = null
                        runMatOp("Eigenvalues λ") { a, _ ->
                            val (l1, l2) = MatrixEngine.eigenvalues2x2(a)
                            val opts = settings.toFormatOptions()
                            "λ₁ = ${CalcValue.Complex(l1).format(opts)}\nλ₂ = ${CalcValue.Complex(l2).format(opts)}"
                        }
                    },
                    "A + B" to { lastScalarToCalc = null; runMatOp("A + B") { a, b -> MatrixEngine.formatMatrix(MatrixEngine.add(a, b ?: throw CalculationException("Provide Matrix B"))) } },
                    "A − B" to { lastScalarToCalc = null; runMatOp("A − B") { a, b -> MatrixEngine.formatMatrix(MatrixEngine.sub(a, b ?: throw CalculationException("Provide Matrix B"))) } },
                    "A × B" to { lastScalarToCalc = null; runMatOp("A × B") { a, b -> MatrixEngine.formatMatrix(MatrixEngine.multiply(a, b ?: throw CalculationException("Provide Matrix B"))) } }
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ops.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { (lbl, act) ->
                                FilledTonalButton(
                                    onClick = act,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)
                                ) { Text(lbl, maxLines = 1) }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            if (matError != null) {
                Text(matError!!, color = cs.error, modifier = Modifier.padding(horizontal = 4.dp))
            }
            ResultBox(
                label = "Output",
                value = matResult,
                accent = cs.primary,
                onSendToCalc = lastScalarToCalc?.let { scalar -> { vm.sendToCalculator(scalar) } }
            )
        } else {
            SectionCard(title = "Vector Lab") {
                OutlinedTextField(
                    value = vecAText, onValueChange = { vecAText = it },
                    label = { Text("Vector A (comma/space separated)") },
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = vecBText, onValueChange = { vecBText = it },
                    label = { Text("Vector B") },
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = {
                    vecResult = try {
                        val a = parseVec(vecAText)
                        val b = parseVec(vecBText)
                        val dot = MatrixEngine.dot(a, b)
                        val magA = MatrixEngine.magnitude(a)
                        val magB = MatrixEngine.magnitude(b)
                        val ang = MatrixEngine.angleBetween(a, b, settings.angleUnit)
                        lastScalarToCalc = dot.stripTrailingZeros().toPlainString()
                        val cross = if (a.size == 3 && b.size == 3) {
                            "\nA × B = [${MatrixEngine.cross3(a, b).joinToString(", ") { it.stripTrailingZeros().toPlainString() }}]"
                        } else ""
                        "A · B = ${NumberFormatter.formatDecimal(dot, NumberFormatMode.AUTO, 12, 4, settings.groupingStyle)}\n" +
                            "|A| = ${NumberFormatter.formatDecimal(magA, NumberFormatMode.AUTO, 12, 4, settings.groupingStyle)}\n" +
                            "|B| = ${NumberFormatter.formatDecimal(magB, NumberFormatMode.AUTO, 12, 4, settings.groupingStyle)}\n" +
                            "Angle = ${BigMath.roundTo(ang, 10).toPlainString()} ${settings.angleUnit.label}" + cross
                    } catch (e: Exception) {
                        lastScalarToCalc = null
                        "Error: ${e.message}"
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Compute All Vector Properties")
                }
            }
            if (vecResult.isNotEmpty()) {
                ResultBox(
                    label = "Vector Result",
                    value = vecResult,
                    accent = cs.secondary,
                    onSendToCalc = lastScalarToCalc?.let { scalar -> { vm.sendToCalculator(scalar) } }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
