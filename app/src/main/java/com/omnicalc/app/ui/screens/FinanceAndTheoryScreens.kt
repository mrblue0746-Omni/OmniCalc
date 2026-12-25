package com.omnicalc.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.omnicalc.app.engine.*
import com.omnicalc.app.ui.MainViewModel
import com.omnicalc.app.ui.components.PillBadge
import com.omnicalc.app.ui.components.ResultBox
import com.omnicalc.app.ui.components.SectionCard
import com.omnicalc.app.ui.theme.LocalOmniColors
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
    var loanMonths by remember { mutableStateOf("360") }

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
                        OutlinedTextField(principal, { principal = it }, label = { Text("Initial Principal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(monthlyContrib, { monthlyContrib = it }, label = { Text("Monthly Contribution") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(rate, { rate = it }, label = { Text("Annual Rate %") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(years, { years = it }, label = { Text("Years") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                }
                val calc = runCatching {
                    FinanceEngine.compoundInterest(principal.toDouble(), rate.toDouble(), years.toDouble(), 12, monthlyContrib.toDouble())
                }.getOrNull()
                if (calc != null) {
                    val (fv, interest) = calc
                    val invested = fv - interest
                    ResultBox("Future Value", money(fv), accent = omni.accentEmerald) { vm.sendToCalculator(fv.toString()) }
                    ResultBox("Total Contributed", money(invested), accent = cs.secondary)
                    ResultBox("Compound Interest Earned", money(interest), accent = omni.accentCyan)
                    // Visual proportion bar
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
                        OutlinedTextField(principal, { principal = it }, label = { Text("Loan Principal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(rate, { rate = it }, label = { Text("APR %") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(loanMonths, { loanMonths = it }, label = { Text("Term (months)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                }
                val loan = runCatching {
                    FinanceEngine.loanAmortization(principal.toDouble(), rate.toDouble(), loanMonths.toInt())
                }.getOrNull()
                if (loan != null) {
                    ResultBox("Monthly Payment", money(loan.monthlyPayment), accent = cs.primary) { vm.sendToCalculator(loan.monthlyPayment.toString()) }
                    ResultBox("Total Interest", money(loan.totalInterest), accent = cs.error)
                    ResultBox("Total Repaid", money(loan.totalPayment), accent = cs.secondary)
                    SectionCard(title = "Amortization Preview (First 12 Months)") {
                        loan.schedule.take(12).forEach { r ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("M${r.period}", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.width(38.dp))
                                Text("P: ${money(r.principal)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = omni.accentEmerald)
                                Text("I: ${money(r.interest)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = cs.error)
                                Text("Bal: ${money(r.balance)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = cs.onSurface)
                            }
                        }
                    }
                }
            }

            2 -> {
                SectionCard(title = "Tip & Split Bill") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(tipBill, { tipBill = it }, label = { Text("Bill") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(tipPct, { tipPct = it }, label = { Text("Tip %") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(splitCount, { splitCount = it }, label = { Text("People") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    val bill = tipBill.toDoubleOrNull() ?: 0.0
                    val tip = bill * (tipPct.toDoubleOrNull() ?: 0.0) / 100.0
                    val total = bill + tip
                    val ppl = (splitCount.toIntOrNull() ?: 1).coerceAtLeast(1)
                    Spacer(Modifier.height(8.dp))
                    ResultBox("Total / Per Person", "${money(total)}   (${money(total / ppl)} each, tip ${money(tip)})", accent = cs.primary)
                }
                SectionCard(title = "CAGR & Percent Change") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(startVal, { startVal = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(endVal, { endVal = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(cagrYears, { cagrYears = it }, label = { Text("Years") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    val cagr = runCatching { FinanceEngine.cagr(startVal.toDouble(), endVal.toDouble(), cagrYears.toDouble()) }.getOrNull()
                    val pct = runCatching { FinanceEngine.percentChange(startVal.toDouble(), endVal.toDouble()) }.getOrNull()
                    Spacer(Modifier.height(8.dp))
                    if (cagr != null && pct != null) {
                        ResultBox("Growth Summary", "Total Change: ${String.format(Locale.US, "%+.2f%%", pct)}   •   CAGR: ${String.format(Locale.US, "%.3f%%", cagr)}", accent = omni.accentEmerald)
                    }
                }
            }

            3 -> {
                SectionCard(title = "Date Difference (YYYY-MM-DD)") {
                    OutlinedTextField(dateA, { dateA = it }, label = { Text("Start Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(dateB, { dateB = it }, label = { Text("End Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    val diff = runCatching { DateTimeEngine.diff(LocalDate.parse(dateA.trim()), LocalDate.parse(dateB.trim())) }.getOrNull()
                    Spacer(Modifier.height(8.dp))
                    if (diff != null) {
                        val weeksFmt = NumberFormatter.formatDecimal(
                            BigDecimal.valueOf(diff.totalWeeks), NumberFormatMode.FIXED, 30, 1, settings.groupingStyle
                        )
                        ResultBox("Calendar Span", "${diff.years}y ${diff.months}m ${diff.days}d  (${fmtInt(diff.totalDays)} days)", accent = cs.primary)
                        Spacer(Modifier.height(6.dp))
                        ResultBox("Business Days / Hours", "${fmtInt(diff.businessDays)} weekdays  •  ${fmtInt(diff.totalHours)} hours  •  $weeksFmt wks", accent = cs.secondary)
                    }
                }
                SectionCard(title = "Unix Epoch Converter") {
                    OutlinedTextField(epochIn, { epochIn = it.filter { c -> c.isDigit() || c == '-' } }, label = { Text("Epoch seconds") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    val iso = runCatching { DateTimeEngine.epochToIso(epochIn.toLong()) }.getOrNull()
                    if (iso != null) ResultBox("UTC Timestamp", iso, accent = omni.accentCyan)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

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
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            if (nBig != null && nBig.abs().toString().length <= 120) {
                val isP = remember(nBig) { NumberTheory.isPrime(nBig) }
                val factors = remember(nBig) { runCatching { NumberTheory.formatFactorization(nBig) }.getOrDefault("Too large") }
                val nextP = remember(nBig) { runCatching { NumberTheory.nextPrime(nBig).toString() }.getOrDefault("—") }
                val prevP = remember(nBig) { runCatching { NumberTheory.prevPrime(nBig)?.toString() ?: "None" }.getOrDefault("—") }
                val totient = remember(nBig) {
                    if (nBig.signum() > 0 && nBig.toString().length <= 36) runCatching { NumberTheory.totient(nBig).toString() }.getOrDefault("—")
                    else "—"
                }
                val divCount = remember(nBig) {
                    if (nBig.signum() != 0 && nBig.abs().toString().length <= 36) runCatching { NumberTheory.divisorCount(nBig).toString() }.getOrDefault("—")
                    else "—"
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    PillBadge(if (isP) "PRIME ✓" else "COMPOSITE", active = isP)
                    PillBadge("${nBig.abs().toString().length} digits")
                    PillBadge("${nBig.abs().bitLength()} bits")
                    PillBadge("Divisors: ${fmtInt(divCount)}")
                }
                Spacer(Modifier.height(8.dp))
                ResultBox("Prime Factorization", factors, accent = cs.primary) { vm.sendToCalculator(nBig.toString()) }
                Spacer(Modifier.height(6.dp))
                ResultBox("Neighbors & Totient", "Prev prime: ${fmtInt(prevP)}\nNext prime: ${fmtInt(nextP)}\nEuler φ(n): ${fmtInt(totient)}", accent = cs.secondary)
            }
        }

        SectionCard(title = "Modular Arithmetic & Extended GCD") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(aInput, { aInput = it.filter { c -> c.isDigit() || c == '-' } }, label = { Text("a") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(bInput, { bInput = it.filter { c -> c.isDigit() || c == '-' } }, label = { Text("b / exp") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(mInput, { mInput = it.filter(Char::isDigit) }, label = { Text("Modulus m") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
            OutlinedTextField(seqN, { seqN = it.filter(Char::isDigit).take(4) }, label = { Text("Index n (e.g. 100, 500)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            val nInt = seqN.toIntOrNull()?.coerceIn(0, 2000) ?: 0
            val fib = remember(nInt) { runCatching { BigMath.fibonacci(nInt).toString() }.getOrDefault("Limit exceeded") }
            val luc = remember(nInt) { runCatching { NumberTheory.lucas(nInt).toString() }.getOrDefault("Limit exceeded") }
            val cat = remember(nInt) { if (nInt <= 1000) runCatching { NumberTheory.catalan(nInt).toString() }.getOrDefault("—") else "n ≤ 1000" }
            ResultBox("Fibonacci F($nInt) (${fib.length} digits)", fmtInt(fib), accent = cs.primary)
            Spacer(Modifier.height(6.dp))
            ResultBox("Lucas L($nInt)", fmtInt(luc), accent = cs.secondary)
            Spacer(Modifier.height(6.dp))
            ResultBox("Catalan C($nInt)", fmtInt(cat), accent = omni.accentCyan)
        }

        SectionCard(title = "Universal Base-N Converter (2–62)") {
            OutlinedTextField(baseIn, { baseIn = it }, label = { Text("Number in source base") }, textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace), singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(fromBase, { fromBase = it.filter(Char::isDigit).take(2) }, label = { Text("From Base (2–62)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(toBase, { toBase = it.filter(Char::isDigit).take(2) }, label = { Text("To Base (2–62)") }, singleLine = true, modifier = Modifier.weight(1f))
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
