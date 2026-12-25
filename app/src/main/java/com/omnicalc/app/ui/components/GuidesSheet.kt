package com.omnicalc.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnicalc.app.data.AppMode
import com.omnicalc.app.ui.theme.LocalOmniColors
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import com.omnicalc.app.ui.theme.OmniIcons

private data class GuideItem(val label: String, val detail: String)

private data class ScreenGuide(
    val id: String,
    val chipLabel: String,
    val mode: AppMode?,
    val title: String,
    val summary: String,
    val controls: List<GuideItem>,
    val howTo: List<String>,
    val examples: List<String> = emptyList(),
    val notes: List<String> = emptyList()
)

private val omniCalcGuides: List<ScreenGuide> = listOf(
    ScreenGuide(
        id = "overview",
        chipLabel = "Basics",
        mode = null,
        title = "Basics, Settings & Global Controls",
        summary = "Shared navigation, history, memory, formatting, and limits that apply across OmniCalc.",
        controls = listOf(
            GuideItem("Menu (≡) & top pill strip", "Open the full mode drawer or tap any pill along the top bar to switch between all 10 modes."),
            GuideItem("History icon", "View recent calculations, pin favorites, tap to reuse the expression or result, or delete entries."),
            GuideItem("Memory icon (badge)", "Stores named slots (M1, M2, …). Badge shows how many slots are saved."),
            GuideItem("Settings (sliders icon)", "Choose theme (Obsidian, AMOLED, Indigo, Dynamic, Light), working precision (10–5,000 digits), display digits, format mode, digit grouping, angle unit, haptics, auto-close parens, fraction preference, and Currency cache clear."),
            GuideItem("Guides (?)", "Opens this guide directly to whichever screen you are currently viewing."),
            GuideItem("Digit grouping", "Indian (12,34,567) is the default. Changing it in Settings updates Calculator, Currency, Units, Programmer DEC, Finance, Number Theory, Stats, Matrix/Vector scalars, Graph ticks (1,000 to <1e9), polar(), and REPL Console.")
        ),
        howTo = listOf(
            "Everything runs offline on your device except the optional Currency live-rate refresh (open.er-api.com).",
            "History, memory, and settings persist automatically between sessions in local private storage.",
            "Tap Copy icons anywhere to copy values; snackbar confirmations appear at the bottom."
        ),
        notes = listOf(
            "INTENTIONALLY UNGROUPED: HEX/OCT/BIN digits, matrix/vector grid entries, prime factorizations, editable input fields, and raw values sent between screens.",
            "Safety limits prevent Android out-of-memory crashes: 5,000-digit working precision, 50,000-digit powers, 20,000!, 35,000!!, and Fibonacci/Lucas up to ±100,000."
        )
    ),
    ScreenGuide(
        id = "calc",
        chipLabel = "Calc",
        mode = AppMode.CALCULATOR,
        title = "Scientific Calculator",
        summary = "Default arbitrary-precision expression calculator with live preview, exact fractions, complex numbers, and memory.",
        controls = listOf(
            GuideItem("Status pills (DEG/RAD/GRAD, 50d, FRAC/AUTO)", "Cycle angle units, jump to Precision in Settings, or toggle exact fraction preference."),
            GuideItem("Undo / Redo & Copy", "Step backward/forward through edits or copy the latest result to clipboard."),
            GuideItem("Previous calculation line", "Tap the faded line above the input box to reload that expression for editing."),
            GuideItem("Framed input box & live preview", "Always visible with a blinking cursor. Results update live as you type before pressing =."),
            GuideItem("= frac & Inspect Xd pills", "Toggle fractional display when an exact fraction exists, or open the Full Result Inspector (digit count, trailing zeros, primality check for integers up to 2,000 digits)."),
            GuideItem("Memory strip (MC, MR, M+, M−, MS)", "Clear all memory, recall into the expression, add/subtract current value, or store a new slot."),
            GuideItem("Expandable Scientific Drawer", "Tap the chevron to show/hide extra keys. Use 2nd for inverse/alt functions (asin, eˣ, 10ˣ, 2ˣ, ∛, x³, nPr, Γ, τ, φ) and hyp for sinh/cosh/tanh (combine with 2nd for asinh/acosh/atanh)."),
            GuideItem("AC & Backspace (⌫)", "AC clears the expression. ⌫ deletes one character or an entire function token like sin(.")
        ),
        howTo = listOf(
            "Type expressions naturally — implicit multiplication like 3(4+5) and (2)(3) works automatically.",
            "Percentages work inline (e.g. 100 + 15% = 115, 200 * 15% = 30), while 10 % 3 computes modulo (remainder 1).",
            "Press = to commit the answer to History and chain the next operation directly onto it."
        ),
        examples = listOf(
            "1/3 + 1/6",
            "sqrt(-16)",
            "e^(i*pi) + 1",
            "500!",
            "nCr(52, 5)"
        )
    ),
    ScreenGuide(
        id = "graph",
        chipLabel = "Graph",
        mode = AppMode.GRAPH,
        title = "Graphing Calculator",
        summary = "Interactive multi-curve plotter for y = f(x), x = f(y), Polar, and Parametric equations with live sliders.",
        controls = listOf(
            GuideItem("Canvas gestures (Pan/Zoom vs Trace ON)", "In Pan/Zoom mode, drag to move and pinch to zoom. Toggle Trace ON and drag across the graph to slide crosshairs and inspect exact coordinates. Tap Reset to re-center."),
            GuideItem("Root & intercept dots", "Curves automatically highlight x-intercepts for y = f(x) and y-intercepts for x = f(y)."),
            GuideItem("Quick Presets row", "One-tap templates: Wave, Cubic, Side Parabola (x = f(y)), Rose Polar, Spiral, and Bell Curve."),
            GuideItem("Color dot & Close (×) on equations", "Tap the colored circle to hide or show a curve without deleting it. Tap × to remove it."),
            GuideItem("Add Equation buttons (2×2 grid)", "+ y=f(x) plots vertical height from x. + x=f(y) plots horizontal position from y (e.g. sin(y) draws a vertical wave). + Polar plots r = f(θ) using t or theta. + Param plots pairs (x(t), y(t))."),
            GuideItem("Live Parameter Sliders", "Reference parameter names (a, b, or custom names like h, k, m) inside any equation — e.g. a*cos(b*x). Drag sliders to animate curves live."),
            GuideItem("Delete (×) & Reset on sliders", "Tap × next to any slider to remove it, or tap Reset to restore the default a and b sliders.")
        ),
        howTo = listOf(
            "Remember: sin(y) must go in an x = f(y) row (not y = f(x)) to draw a vertical wave.",
            "To shift a wave horizontally or vertically, add sliders named h and k and write sin(x - h) + k.",
            "A hint appears beneath any slider that isn't currently used in a visible equation (or is only inside a hidden equation)."
        ),
        examples = listOf(
            "a*cos(b*x)",
            "0.2*y^2 - 2",
            "3*cos(5*t)",
            "sin(x - h) + k"
        ),
        notes = listOf(
            "Reserved names cannot be used as sliders: x, y, t, theta, pi, tau, e, phi, i, ans — x, y, and t are coordinate sweep variables, and the others are constants."
        )
    ),
    ScreenGuide(
        id = "prog",
        chipLabel = "Prog",
        mode = AppMode.PROGRAMMER,
        title = "Programmer Calculator",
        summary = "Pinned multi-base integer workbench supporting fixed bit widths or unlimited precision plus an interactive Bit Grid.",
        controls = listOf(
            GuideItem("SIGNED / UNSIGNED pill", "Switch between two's-complement signed interpretation and unsigned values."),
            GuideItem("Bit width pills (BYTE → ∞)", "Clamp values to 8, 16, 32, 64, 128, 256 bits, or unlimited (∞) BigInteger precision."),
            GuideItem("HEX / DEC / OCT / BIN rows", "Tap any row to select it as the active input base (keys outside that base dim automatically). DEC obeys your Digit grouping setting."),
            GuideItem("Dedicated Copy icon per row", "Copies the raw value for that base — spaces and grouping commas are stripped automatically."),
            GuideItem("Analytics badges", "Live POP (set bits), CLZ (leading zeros), CTZ (trailing zeros), and BITS (minimum bit length)."),
            GuideItem("Keypad | Bit Grid switch", "Use Keypad for hex/arithmetic and bitwise ops (AND, OR, XOR, NAND, NOR, <<, >>, NOT, ROL, ROR, BSWAP), or switch to Bit Grid to tap individual bits to flip 0/1.")
        ),
        howTo = listOf(
            "Tap the base row you want to enter (e.g. HEX), type using the keypad directly below the pinned readout, and watch all four bases update live.",
            "Switch to Bit Grid to toggle specific flag bits in 4-bit nibbles without doing manual binary math."
        ),
        examples = listOf(
            "CAFEBABE (HEX)",
            "FF XOR 0F",
            "1 << 16"
        )
    ),
    ScreenGuide(
        id = "matrix",
        chipLabel = "Matrix",
        mode = AppMode.MATRIX,
        title = "Matrix & Vector Lab",
        summary = "Arbitrary M×N matrix algebra, linear system solver, 2×2 eigenvalues, and N-dimensional vector operations.",
        controls = listOf(
            GuideItem("Arbitrary Matrices | Vectors tab", "Switch between matrix calculations and the Vector Lab."),
            GuideItem("Matrix A & Matrix B / RHS b", "Type one row per line; separate values with spaces or commas. No 3×3 size cap."),
            GuideItem("Quick demo pills", "Load a 2×2 Demo, 3×3 System, 4×4 Identity, or tap Expand +1×1 to grow Matrix A."),
            GuideItem("Operations grid", "Tap any operation above the Output box: det(A), A⁻¹, RREF(A), Rank(A), Aᵀ, Trace, A², A³, Solve Ax=b, Eigen (2×2), A + B, A − B, A × B."),
            GuideItem("Vector Lab", "Enter Vector A and B to compute dot product (A · B), magnitudes (|A|, |B|), angle in your current angle unit, and 3D cross product (A × B for 3-element vectors).")
        ),
        howTo = listOf(
            "To solve Ax = b: enter square matrix A in the top box, column vector b in Matrix B (one entry per line), then tap Solve Ax=b.",
            "Scalar results (det, Trace, Ax=b solution, A · B, |A|, |B|) follow your Digit grouping setting; matrix grids and [x, y, z] stay ungrouped for clarity."
        ),
        examples = listOf(
            "A: 2, 1, -1 / -3, -1, 2 / -2, 1, 2",
            "b: 8 / -11 / -3"
        )
    ),
    ScreenGuide(
        id = "stats",
        chipLabel = "Stats",
        mode = AppMode.STATS,
        title = "Statistics & Distributions",
        summary = "Descriptive statistics, curve fitting with scatter plots, and probability distributions.",
        controls = listOf(
            GuideItem("Describe tab", "Paste unlimited numbers separated by commas, spaces, or newlines and tap Analyze Dataset for mean, median, mode, sum, sample/pop std dev & variance, min/max, range, Q1/Q3/IQR, geo/harmonic mean, skewness, and excess kurtosis."),
            GuideItem("Regression tab", "Enter one x, y pair per line, choose Linear, Quad, Exp, or Log, and tap Fit Model to see the equation, R², and live scatter + trendline chart."),
            GuideItem("Distributions tab", "Choose Normal (x, μ, σ), Binomial (k, n, p), or Poisson (k, λ) and tap Calculate Probability for PDF/PMF, CDF, and upper tail.")
        ),
        howTo = listOf(
            "Datasets in Describe and Regression can be pasted straight from spreadsheets or notes.",
            "Values between 1e-4 and 1e12 automatically follow your Digit grouping preference."
        ),
        examples = listOf(
            "12, 15, 18, 22, 22, 25, 29, 31, 35, 42",
            "Normal: x=1.96, μ=0, σ=1 (CDF ≈ 0.975)"
        )
    ),
    ScreenGuide(
        id = "units",
        chipLabel = "Units",
        mode = AppMode.CONVERTER,
        title = "Unit Converter & Constants",
        summary = "Simultaneous high-precision conversion across 14 unit categories plus 28 searchable physical constants.",
        controls = listOf(
            GuideItem("Units (14) | Constants (28)", "Switch between live unit conversions and the scientific constants reference."),
            GuideItem("Category & source unit chips", "Scroll horizontally to pick Length, Mass, Temperature, Area, Volume, Time, Speed, Data Storage, Energy, Power, Pressure, Angle, Force, or Frequency, then choose the input unit."),
            GuideItem("All Conversions list", "Every target unit updates instantly in one list using exact ratios (and affine °C/°F/K formulas). Tap any row to copy."),
            GuideItem("Constants search", "Filter by name or symbol (e.g. Planck, speed, electron) and tap any constant to send it to the Calculator.")
        ),
        howTo = listOf(
            "Type once and compare every related unit simultaneously without picking a 'To' dropdown.",
            "All converted numbers follow your selected Digit grouping style."
        )
    ),
    ScreenGuide(
        id = "currency",
        chipLabel = "Currency",
        mode = AppMode.CURRENCY,
        title = "Currency Converter",
        summary = "Live and offline BigDecimal FX conversion for 160+ currencies with zero API keys, ads, or trackers.",
        controls = listOf(
            GuideItem("Source status & Refresh button", "Shows Live, Cached, or Offline ref rates. Tap Refresh to fetch the latest free open.er-api.com feed."),
            GuideItem("From / To currency cards", "Defaults to USD → INR. Tap either currency selector to open the searchable 160+ currency picker (38 curated with flags, symbols, and proper decimals: 0 for JPY/KRW, 2 for INR/USD, 3 for KWD/BHD/OMR)."),
            GuideItem("Center Swap button", "Animated button that flips From and To currencies."),
            GuideItem("Keypad toggle & quick chips", "Toggle an embedded numeric pad for fast entry, or tap quick amount chips (adapts 1L in Indian grouping vs 100K in Western)."),
            GuideItem("Compare watchlist", "View your entered amount converted across popular currencies at once; tap any row to inspect or copy.")
        ),
        howTo = listOf(
            "Works immediately offline using the built-in Dec 25, 2026 reference snapshot and local JSON cache.",
            "Clear cached rates anytime under Settings → Currency Rates → Clear Cache."
        )
    ),
    ScreenGuide(
        id = "finance",
        chipLabel = "Finance",
        mode = AppMode.FINANCE,
        title = "Finance & Date Tools",
        summary = "Compound interest/SIP, loan amortization, tip splitting, CAGR, date spans, and Unix epoch conversion.",
        controls = listOf(
            GuideItem("Compound tab", "Enter initial principal, monthly contribution, annual rate %, and years to see Future Value, Total Contributed, Interest Earned, and a visual Principal vs Interest bar."),
            GuideItem("Loan tab", "Compute monthly payment, total interest, total repaid, and the first 12 months of principal/interest/balance amortization."),
            GuideItem("Tip/CAGR tab", "Split bills with tip % and people count, or compute Total Change % and Compound Annual Growth Rate."),
            GuideItem("Dates tab", "Enter YYYY-MM-DD dates for exact years/months/days, total days, weekdays, hours, and weeks; convert Unix epoch seconds to UTC ISO timestamp.")
        ),
        howTo = listOf(
            "Tap result boxes with the calculator shortcut icon (like Future Value or Monthly Payment) to send the exact value straight to Scientific Calculator.",
            "All money figures and day/weekday/hour/week counts obey your Digit grouping style."
        )
    ),
    ScreenGuide(
        id = "theory",
        chipLabel = "Theory",
        mode = AppMode.NUMBER_THEORY,
        title = "Number Theory Lab",
        summary = "Unlimited-size BigInteger primality, factorization, modular arithmetic, sequences, and base 2–62 conversion.",
        controls = listOf(
            GuideItem("Prime & Divisor Analyzer", "Enter any integer (up to 120 digits for full analysis) to see PRIME/COMPOSITE badge, digit & bit counts, divisor count, factorization, previous/next prime, and Euler φ(n)."),
            GuideItem("Modular Arithmetic & Extended GCD", "Compute GCD, LCM, Bézout coefficients, a^b mod m, and modular inverse a⁻¹ mod m."),
            GuideItem("Sequences", "Exact BigInteger Fibonacci F(n), Lucas L(n), and Catalan C(n) (with ungrouped digit length in the title)."),
            GuideItem("Universal Base-N Converter (2–62)", "Convert huge integers between any two bases from 2 up to 62.")
        ),
        howTo = listOf(
            "Tap the Prime Factorization ResultBox to send the raw integer straight to Scientific Calculator.",
            "Factorization strings (e.g. 2^3 × 3^2 × 5) stay ungrouped for readability while integer readouts follow your Digit grouping setting."
        ),
        examples = listOf(
            "n = 1000000007 (prime)",
            "Base 16 → 36: DEADBEEF"
        )
    ),
    ScreenGuide(
        id = "console",
        chipLabel = "Console",
        mode = AppMode.CONSOLE,
        title = "REPL Console & CAS",
        summary = "Notebook-style expression evaluator supporting symbolic differentiation, numeric calculus, solvers, and custom functions.",
        controls = listOf(
            GuideItem("Quick command chips", "Tap any chip above the notebook (500!, sderiv, integrate, solve, polyroots, f(x)=…, factor, sum, e^(i*pi)+1, tobase) to load it into the input bar."),
            GuideItem("Notebook entries", "Tap a past input line (> …) to reload it for editing, or tap Copy on any entry."),
            GuideItem("Inspect Full pill", "Appears automatically when an output exceeds 260 characters so you can view huge exact numbers cleanly."),
            GuideItem("Clear button", "Clears the console notebook view (saved History remains intact).")
        ),
        howTo = listOf(
            "Define reusable variables or functions inline, then call them on later lines (e.g. f(x) = x^2 + 3*x + 1, then f(5)).",
            "Press Send on the keyboard or the arrow button to evaluate."
        ),
        examples = listOf(
            "sderiv(x^4 + sin(x)*cos(x), x)",
            "integrate(x^2, x, 0, 3)",
            "solve(x^3 - 6*x^2 + 11*x - 6, 0.5, 1.5)",
            "polyroots(1, 0, 1)",
            "factor(2^64 - 1)",
            "sum(1/k^2, k, 1, 100)"
        ),
        notes = listOf(
            "Symbolic CAS covers differentiation and algebraic simplification (general symbolic integration is not included; use integrate() for numeric definite integrals)."
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidesSheet(
    initialMode: AppMode,
    onTryExample: ((AppMode, String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val omni = LocalOmniColors.current
    val clipboard = LocalClipboardManager.current
    val notify = LocalNotifier.current

    val initialId = remember(initialMode) {
        omniCalcGuides.firstOrNull { it.mode == initialMode }?.id ?: "overview"
    }
    var selectedId by remember(initialId) { mutableStateOf(initialId) }
    val activeGuide = remember(selectedId) { omniCalcGuides.first { it.id == selectedId } }
    val chipScroll = rememberScrollState()
    val bodyScroll = rememberScrollState()

    LaunchedEffect(selectedId) {
        bodyScroll.scrollTo(0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text("Guides", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "What every button does and how to use each screen",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(chipScroll),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                omniCalcGuides.forEach { g ->
                    FilterChip(
                        selected = g.id == selectedId,
                        onClick = { selectedId = g.id },
                        label = { Text(g.chipLabel, maxLines = 1) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(bodyScroll),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.primaryContainer.copy(alpha = 0.32f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(activeGuide.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text(activeGuide.summary, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    }
                }

                SectionCard(title = "What's What") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeGuide.controls.forEachIndexed { idx, item ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.label, style = MaterialTheme.typography.labelLarge, color = cs.primary, fontWeight = FontWeight.SemiBold)
                                Text(item.detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            }
                            if (idx != activeGuide.controls.lastIndex) {
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                SectionCard(title = "How to Use") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeGuide.howTo.forEachIndexed { idx, step ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "${idx + 1}.",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = cs.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(step, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            }
                        }
                    }
                }

                if (activeGuide.examples.isNotEmpty()) {
                    val canTry = onTryExample != null && activeGuide.mode in setOf(AppMode.CALCULATOR, AppMode.GRAPH, AppMode.CONSOLE)
                    SectionCard(title = if (canTry) "Examples (try or copy)" else "Examples (tap copy)") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeGuide.examples.forEach { ex ->
                                var copied by remember(ex) { mutableStateOf(false) }
                                LaunchedEffect(copied) {
                                    if (copied) {
                                        delay(1200)
                                        copied = false
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = cs.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, cs.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            ex,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            color = omni.accentCyan,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (canTry && activeGuide.mode != null) {
                                            TextButton(
                                                onClick = { onTryExample?.invoke(activeGuide.mode, ex) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text("Try", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(ex))
                                                copied = true
                                                notify("Copied example")
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                if (copied) Icons.Rounded.Check else OmniIcons.ContentCopy,
                                                contentDescription = "Copy example",
                                                tint = if (copied) omni.accentEmerald else cs.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeGuide.notes.isNotEmpty()) {
                    SectionCard(title = "Good to Know") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeGuide.notes.forEach { note ->
                                Text("• $note", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}
