package com.omnicalc.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.omnicalc.app.engine.*
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.PillBadge
import com.omnicalc.app.ui.components.ResultBox
import com.omnicalc.app.ui.components.SectionCard
import com.omnicalc.app.ui.theme.LocalOmniColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.BigInteger
import java.time.LocalDate
import java.util.Locale

@Composable
fun FinanceScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val omni = LocalOmniColors.current
    val settings by vm.settings.collectAsState()
    var tab by remember { mutableStateOf(0) } // 0=Compound, 1=Loan, 2=Percent/Tip/CAGR, 3=Date/Epoch

    var principal by remember { mutableStateOf("10000") }
    var rate by remember { mutableStateOf("8.5") }
    var years by remember { mutableStateOf("10") }
    var monthlyContrib by remember { mutableStateOf("250") }
    var compoundsPerYear by remember { mutableStateOf(12) }
    var loanMonths by remember { mutableStateOf("360") }
    var showFullSchedule by remember { mutableStateOf(false) }

    var tipBill by remember { mutableStateOf("120") }
    var tipPct by remember { mutableStateOf("15") }
    var splitCount by remember { mutableStateOf("4") }
    var startVal by remember { mutableStateOf("1000") }
    var endVal by remember { mutableStateOf("2450") }
    var cagrYears by remember { mutableStateOf("5") }

    var dateA by remember { mutableStateOf(LocalDate.now().toString()) }
    var dateB by remember { mutableStateOf(LocalDate.now().plusYears(1).toString()) }
    var epochIn by remember { mutableStateOf((System.currentTimeMillis() / 1000L).toString()) }

    fun money(v: Double): String = if (!v.isFinite()) "—" else NumberFormatter.formatDecimal(
        BigDecimal.valueOf(if (v == 0.0) 0.0 else v),
        NumberFormatMode.FIXED,
        30,
        2,
        settings.groupingStyle
    )
    fun fmtInt(v: Long): String = NumberFormatter.groupSignedInt(v.toString(), settings.groupingStyle)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Compound", "Loan", "Tip/CAGR", "Dates").forEachIndexed { i, lbl ->
                SegmentedButton(selected = tab == i, onClick = { tab = i }, shape = SegmentedButtonDefaults.itemShape(i, 4)) {
                    Text(lbl, maxLines = 1)
                }
            }
        }

        when (tab) {
            0 -> {
                SectionCard(title = "Compound Interest & SIP") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            principal, { principal = it },
                            label = { Text("Initial Principal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            monthlyContrib, { monthlyContrib = it },
                            label = { Text("Monthly Contribution") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                rate, { rate = it },
                                label = { Text("Annual Rate %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                years, { years = it },
                                label = { Text("Years") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                        }
                        Text("Compounding frequency", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1 to "Annual", 4 to "Quarterly", 12 to "Monthly", 365 to "Daily").forEach { (freq, lbl) ->
                                FilterChip(
                                    selected = compoundsPerYear == freq,
                                    onClick = { compoundsPerYear = freq },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
                val calcResult = runCatching {
                    FinanceEngine.compoundInterest(
                        principal = principal.trim().toDouble(),
                        annualRatePercent = rate.trim().toDouble(),
                        years = years.trim().toDouble(),
                        compoundsPerYear = compoundsPerYear,
                        monthlyContribution = monthlyContrib.trim().toDouble()
                    )
                }
                calcResult.onFailure { err ->
                    Text(
                        text = err.message ?: "Enter valid numeric values",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.error,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                calcResult.getOrNull()?.let { (fv, interest) ->
                    val invested = fv - interest
                    ResultBox("Future Value", money(fv), accent = omni.accentEmerald) { vm.sendToCalculator(fv.toString()) }
                    ResultBox("Total Contributed", money(invested), accent = cs.secondary)
                    ResultBox("Compound Interest Earned", money(interest), accent = omni.accentCyan)
                    val ratio = (invested / fv.coerceAtLeast(1.0)).toFloat().coerceIn(0.05f, 0.95f)
                    SectionCard(title = "Breakdown") {
                        Row(Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(10.dp))) {
                            Box(Modifier.weight(ratio).fillMaxHeight().background(cs.secondary))
                            Box(Modifier.weight(1f - ratio).fillMaxHeight().background(omni.accentEmerald))
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Principal ${(ratio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                            Text("Interest ${((1f - ratio) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = omni.accentEmerald)
                        }
                    }
                }
            }

            1 -> {
                SectionCard(title = "Loan / Mortgage Amortization") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            principal, { principal = it },
                            label = { Text("Loan Principal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                rate, { rate = it },
                                label = { Text("APR %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                loanMonths, { loanMonths = it },
                                label = { Text("Term (months)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                val loanResult = runCatching {
                    FinanceEngine.loanAmortization(
                        principal = principal.trim().toDouble(),
                        annualRatePercent = rate.trim().toDouble(),
                        termMonths = loanMonths.trim().toInt()
                    )
                }
                loanResult.onFailure { err ->
                    Text(
                        text = err.message ?: "Enter valid positive principal, non-negative APR, and integer months",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.error,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                loanResult.getOrNull()?.let { loan ->
                    ResultBox("Monthly Payment", money(loan.monthlyPayment), accent = cs.primary) { vm.sendToCalculator(loan.monthlyPayment.toString()) }
                    ResultBox("Total Interest", money(loan.totalInterest), accent = cs.error)
                    ResultBox("Total Repaid", money(loan.totalPayment), accent = cs.secondary)
                    val shown = if (showFullSchedule) loan.schedule else loan.schedule.take(12)
                    val title = if (showFullSchedule) "Amortization Schedule (${loan.schedule.size} Months)" else "Amortization Preview (First ${shown.size} Months)"
                    SectionCard(title = title) {
                        shown.forEach { r ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("M${r.period}", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.width(42.dp))
                                Text("P: ${money(r.principal)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = omni.accentEmerald)
                                Text("I: ${money(r.interest)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = cs.error)
                                Text("Bal: ${money(r.balance)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = cs.onSurface)
                            }
                        }
                        if (loan.schedule.size > 12) {
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = { showFullSchedule = !showFullSchedule },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (showFullSchedule) "Show first 12 months" else "Show full schedule (${loan.schedule.size} months)")
                            }
                        }
                    }
                }
            }

            2 -> {
                SectionCard(title = "Tip & Split Bill") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            tipBill, { tipBill = it },
                            label = { Text("Bill") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            tipPct, { tipPct = it },
                            label = { Text("Tip %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            splitCount, { splitCount = it },
                            label = { Text("People") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }
                    val bill = tipBill.trim().toDoubleOrNull()
                    val pctTip = tipPct.trim().toDoubleOrNull()
                    val ppl = splitCount.trim().toIntOrNull()
                    Spacer(Modifier.height(8.dp))
                    if (bill == null || pctTip == null || ppl == null || bill < 0 || pctTip < 0 || ppl < 1) {
                        Text("Enter valid bill/tip (≥ 0) and people (≥ 1)", style = MaterialTheme.typography.bodySmall, color = cs.error)
                    } else {
                        val tip = bill * pctTip / 100.0
                        val total = bill + tip
                        ResultBox("Total / Per Person", "${money(total)}   (${money(total / ppl)} each, tip ${money(tip)})", accent = cs.primary)
                    }
                }
                SectionCard(title = "CAGR & Percent Change") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            startVal, { startVal = it },
                            label = { Text("Start") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            endVal, { endVal = it },
                            label = { Text("End") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            cagrYears, { cagrYears = it },
                            label = { Text("Years") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }
                    val cagrRes = runCatching {
                        val s = startVal.trim().toDouble()
                        val e = endVal.trim().toDouble()
                        val y = cagrYears.trim().toDouble()
                        FinanceEngine.cagr(s, e, y) to FinanceEngine.percentChange(s, e)
                    }
                    Spacer(Modifier.height(8.dp))
                    cagrRes.onSuccess { (cagr, pct) ->
                        ResultBox("Growth Summary", "Total Change: ${String.format(Locale.US, "%+.2f%%", pct)}   •   CAGR: ${String.format(Locale.US, "%.3f%%", cagr)}", accent = omni.accentEmerald)
                    }.onFailure { err ->
                        Text(err.message ?: "Enter positive start, end, and years values", style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                }
            }

            3 -> {
                SectionCard(title = "Date Difference (YYYY-MM-DD)") {
                    OutlinedTextField(
                        dateA, { dateA = it },
                        label = { Text("Start Date") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        dateB, { dateB = it },
                        label = { Text("End Date") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    val diffRes = runCatching { DateTimeEngine.diff(LocalDate.parse(dateA.trim()), LocalDate.parse(dateB.trim())) }
                    Spacer(Modifier.height(8.dp))
                    diffRes.onSuccess { diff ->
                        val weeksFmt = NumberFormatter.formatDecimal(
                            BigDecimal.valueOf(diff.totalWeeks), NumberFormatMode.FIXED, 30, 1, settings.groupingStyle
                        )
                        ResultBox("Calendar Span", "${diff.years}y ${diff.months}m ${diff.days}d  (${fmtInt(diff.totalDays)} days)", accent = cs.primary)
                        Spacer(Modifier.height(6.dp))
                        ResultBox("Business Days / Hours", "${fmtInt(diff.businessDays)} weekdays  •  ${fmtInt(diff.totalHours)} hours  •  $weeksFmt wks", accent = cs.secondary)
                    }.onFailure {
                        Text("Use valid YYYY-MM-DD dates (e.g. 2026-12-25)", style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                }
                SectionCard(title = "Unix Epoch Converter") {
                    OutlinedTextField(
                        epochIn, { epochIn = it.filter { c -> c.isDigit() || c == '-' } },
                        label = { Text("Epoch seconds") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    val isoRes = runCatching { DateTimeEngine.epochToIso(epochIn.trim().toLong()) }
                    isoRes.onSuccess { iso ->
                        ResultBox("UTC Timestamp", iso, accent = omni.accentCyan)
                    }.onFailure {
                        Text("Enter a valid Unix epoch integer in seconds", style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private data class PrimeAnalysisResult(
    val isPrime: Boolean,
    val factors: String,
    val nextPrime: String,
    val prevPrime: String,
    val totient: String,
    val divisorCount: String
)

private data class SequenceResult(
    val fib: String,
    val lucas: String,
    val catalan: String
)

@Composable
fun NumberTheoryScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val omni = LocalOmniColors.current
    val settings by vm.settings.collectAsState()
    fun fmtInt(s: String): String = NumberFormatter.groupSignedInt(s, settings.groupingStyle)

    var nInput by remember { mutableStateOf("123456789012345") }
    var aInput by remember { mutableStateOf("240") }
    var bInput by remember { mutableStateOf("46") }
    var mInput by remember { mutableStateOf("1000000007") }
    var seqN by remember { mutableStateOf("100") }
    var baseIn by remember { mutableStateOf("DEADBEEF") }
    var fromBase by remember { mutableStateOf("16") }
    var toBase by remember { mutableStateOf("36") }

    val nBig = remember(nInput) { runCatching { BigInteger(nInput.trim()) }.getOrNull() }

    val primeState by produceState<Pair<Boolean, PrimeAnalysisResult?>>(initialValue = false to null, nBig) {
        if (nBig == null || nBig.abs().toString().length > 120) {
            value = false to null
            return@produceState
        }
        value = true to value.second
        val computed = withContext(Dispatchers.Default) {
            val isP = NumberTheory.isPrime(nBig)
            val factors = runCatching { NumberTheory.formatFactorization(nBig) }.getOrDefault("Too large")
            val nextP = runCatching { NumberTheory.nextPrime(nBig).toString() }.getOrDefault("—")
            val prevP = runCatching { NumberTheory.prevPrime(nBig)?.toString() ?: "None" }.getOrDefault("—")
            val totient = if (nBig.signum() > 0 && nBig.toString().length <= 36) {
                runCatching { NumberTheory.totient(nBig).toString() }.getOrDefault("—")
            } else "—"
            val divCount = if (nBig.signum() != 0 && nBig.abs().toString().length <= 36) {
                runCatching { NumberTheory.divisorCount(nBig).toString() }.getOrDefault("—")
            } else "—"
            PrimeAnalysisResult(isP, factors, nextP, prevP, totient, divCount)
        }
        value = false to computed
    }

    val nInt = seqN.toIntOrNull()?.coerceIn(0, 2000) ?: 0
    val seqResult by produceState(initialValue = SequenceResult("—", "—", "—"), nInt) {
        value = withContext(Dispatchers.Default) {
            val fib = runCatching { BigMath.fibonacci(nInt).toString() }.getOrDefault("Limit exceeded")
            val luc = runCatching { NumberTheory.lucas(nInt).toString() }.getOrDefault("Limit exceeded")
            val cat = if (nInt <= 1000) runCatching { NumberTheory.catalan(nInt).toString() }.getOrDefault("—") else "n ≤ 1000"
            SequenceResult(fib, luc, cat)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionCard(title = "Prime & Divisor Analyzer (BigInteger)") {
            OutlinedTextField(
                value = nInput,
                onValueChange = { nInput = it.filter { c -> c.isDigit() || c == '-' } },
                label = { Text("Integer n (unlimited size)") },
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (primeState.first) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(2.dp))
            }
            Spacer(Modifier.height(8.dp))
            if (nBig != null && nBig.abs().toString().length <= 120) {
                val res = primeState.second
                if (res != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        PillBadge(if (res.isPrime) "PRIME ✓" else "COMPOSITE", active = res.isPrime)
                        PillBadge("${nBig.abs().toString().length} digits")
                        PillBadge("${nBig.abs().bitLength()} bits")
                        PillBadge("Divisors: ${fmtInt(res.divisorCount)}")
                    }
                    Spacer(Modifier.height(8.dp))
                    ResultBox("Prime Factorization", res.factors, accent = cs.primary) { vm.sendToCalculator(nBig.toString()) }
                    Spacer(Modifier.height(6.dp))
                    ResultBox("Neighbors & Totient", "Prev prime: ${fmtInt(res.prevPrime)}\nNext prime: ${fmtInt(res.nextPrime)}\nEuler φ(n): ${fmtInt(res.totient)}", accent = cs.secondary)
                }
            } else if (nInput.isNotBlank()) {
                Text("Enter an integer up to 120 digits for full analysis.", style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
        }

        SectionCard(title = "Modular Arithmetic & Extended GCD") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    aInput, { aInput = it.filter { c -> c.isDigit() || c == '-' } },
                    label = { Text("a") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    bInput, { bInput = it.filter { c -> c.isDigit() || c == '-' } },
                    label = { Text("b / exp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                mInput, { mInput = it.filter(Char::isDigit) },
                label = { Text("Modulus m") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            val out = runCatching {
                val a = BigInteger(aInput.trim())
                val b = BigInteger(bInput.trim())
                val m = BigInteger(mInput.trim())
                val eg = NumberTheory.extendedGcd(a, b)
                val lcm = BigMath.lcm(a, b)
                val mp = NumberTheory.modPow(a, b, m)
                val inv = runCatching { NumberTheory.modInverse(a, m).toString() }.getOrElse { "None (not coprime)" }
                "GCD(a,b) = ${fmtInt(eg.gcd.toString())}  |  LCM = ${fmtInt(lcm.toString())}\n" +
                    "Bézout: ${fmtInt(eg.gcd.toString())} = (${fmtInt(eg.x.toString())})·${fmtInt(a.toString())} + (${fmtInt(eg.y.toString())})·${fmtInt(b.toString())}\n" +
                    "a^b mod m = ${fmtInt(mp.toString())}\n" +
                    "a⁻¹ mod m = ${fmtInt(inv)}"
            }.getOrElse { "Enter valid integers" }
            ResultBox("Results", out, accent = omni.accentEmerald)
        }

        SectionCard(title = "Sequences (Exact BigInteger)") {
            OutlinedTextField(
                seqN, { seqN = it.filter(Char::isDigit).take(4) },
                label = { Text("Index n (e.g. 100, 500)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            ResultBox("Fibonacci F($nInt) (${seqResult.fib.length} digits)", fmtInt(seqResult.fib), accent = cs.primary)
            Spacer(Modifier.height(6.dp))
            ResultBox("Lucas L($nInt)", fmtInt(seqResult.lucas), accent = cs.secondary)
            Spacer(Modifier.height(6.dp))
            ResultBox("Catalan C($nInt)", fmtInt(seqResult.catalan), accent = omni.accentCyan)
        }

        SectionCard(title = "Universal Base-N Converter (2–62)") {
            OutlinedTextField(
                baseIn, { baseIn = it },
                label = { Text("Number in source base") },
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    fromBase, { fromBase = it.filter(Char::isDigit).take(2) },
                    label = { Text("From Base (2–62)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    toBase, { toBase = it.filter(Char::isDigit).take(2) },
                    label = { Text("To Base (2–62)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            val conv = runCatching {
                val fb = fromBase.toInt()
                val tb = toBase.toInt()
                val bi = NumberTheory.fromBase(baseIn, fb)
                "Base $tb: ${NumberTheory.toBase(bi, tb)}\nBase 10: ${fmtInt(bi.toString())}"
            }.getOrElse { it.message ?: "Invalid base/digit" }
            ResultBox("Converted", conv, accent = omni.accentAmber)
        }
        Spacer(Modifier.height(16.dp))
    }
}
