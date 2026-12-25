package com.omnicalc.app.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class CurrencyInfo(
    val code: String,
    val name: String,
    val symbol: String,
    val flag: String,
    val decimals: Int = 2,
    val popular: Boolean = false
)

enum class RateSource(val label: String) {
    LIVE("Live"),
    CACHED("Cached"),
    OFFLINE("Offline ref")
}

object CurrencyEngine {
    val offlineUpdatedUtc = "Fri, 25 Dec 2026 00:02 UTC"

    val curatedCurrencies: List<CurrencyInfo> = listOf(
        CurrencyInfo("INR", "Indian Rupee", "₹", "🇮🇳", 2, popular = true),
        CurrencyInfo("USD", "US Dollar", "$", "🇺🇸", 2, popular = true),
        CurrencyInfo("EUR", "Euro", "€", "🇪🇺", 2, popular = true),
        CurrencyInfo("GBP", "British Pound", "£", "🇬🇧", 2, popular = true),
        CurrencyInfo("AED", "UAE Dirham", "د.إ", "🇦🇪", 2, popular = true),
        CurrencyInfo("SGD", "Singapore Dollar", "S$", "🇸🇬", 2, popular = true),
        CurrencyInfo("JPY", "Japanese Yen", "¥", "🇯🇵", 0, popular = true),
        CurrencyInfo("AUD", "Australian Dollar", "A$", "🇦🇺", 2, popular = true),
        CurrencyInfo("CAD", "Canadian Dollar", "C$", "🇨🇦", 2, popular = true),
        CurrencyInfo("CHF", "Swiss Franc", "Fr", "🇨🇭", 2, popular = true),
        CurrencyInfo("CNY", "Chinese Yuan", "¥", "🇨🇳", 2, popular = true),
        CurrencyInfo("SAR", "Saudi Riyal", "﷼", "🇸🇦", 2, popular = true),
        CurrencyInfo("QAR", "Qatari Riyal", "﷼", "🇶🇦", 2),
        CurrencyInfo("KWD", "Kuwaiti Dinar", "KD", "🇰🇼", 3),
        CurrencyInfo("BHD", "Bahraini Dinar", "BD", "🇧🇭", 3),
        CurrencyInfo("OMR", "Omani Rial", "RO", "🇴🇲", 3),
        CurrencyInfo("HKD", "Hong Kong Dollar", "HK$", "🇭🇰", 2),
        CurrencyInfo("KRW", "South Korean Won", "₩", "🇰🇷", 0),
        CurrencyInfo("NZD", "New Zealand Dollar", "NZ$", "🇳🇿", 2),
        CurrencyInfo("SEK", "Swedish Krona", "kr", "🇸🇪", 2),
        CurrencyInfo("NOK", "Norwegian Krone", "kr", "🇳🇴", 2),
        CurrencyInfo("DKK", "Danish Krone", "kr", "🇩🇰", 2),
        CurrencyInfo("MXN", "Mexican Peso", "$", "🇲🇽", 2),
        CurrencyInfo("BRL", "Brazilian Real", "R$", "🇧🇷", 2),
        CurrencyInfo("ZAR", "South African Rand", "R", "🇿🇦", 2),
        CurrencyInfo("TRY", "Turkish Lira", "₺", "🇹🇷", 2),
        CurrencyInfo("THB", "Thai Baht", "฿", "🇹🇭", 2),
        CurrencyInfo("MYR", "Malaysian Ringgit", "RM", "🇲🇾", 2),
        CurrencyInfo("IDR", "Indonesian Rupiah", "Rp", "🇮🇩", 0),
        CurrencyInfo("PHP", "Philippine Peso", "₱", "🇵🇭", 2),
        CurrencyInfo("VND", "Vietnamese Dong", "₫", "🇻🇳", 0),
        CurrencyInfo("PLN", "Polish Zloty", "zł", "🇵🇱", 2),
        CurrencyInfo("TWD", "New Taiwan Dollar", "NT$", "🇹🇼", 2),
        CurrencyInfo("PKR", "Pakistani Rupee", "₨", "🇵🇰", 2),
        CurrencyInfo("BDT", "Bangladeshi Taka", "৳", "🇧🇩", 2),
        CurrencyInfo("LKR", "Sri Lankan Rupee", "₨", "🇱🇰", 2),
        CurrencyInfo("NPR", "Nepalese Rupee", "₨", "🇳🇵", 2),
        CurrencyInfo("EGP", "Egyptian Pound", "E£", "🇪🇬", 2)
    )

    private val curatedMap: Map<String, CurrencyInfo> = curatedCurrencies.associateBy { it.code }

    /**
     * Built-in USD-base offline reference snapshot (captured from open.er-api.com on 2026-12-25).
     */
    val offlineUsdRates: Map<String, BigDecimal> = mapOf(
        "USD" to BigDecimal("1"),
        "INR" to BigDecimal("92.954692"),
        "EUR" to BigDecimal("0.934272"),
        "GBP" to BigDecimal("0.782334"),
        "JPY" to BigDecimal("161.934861"),
        "AUD" to BigDecimal("1.534458"),
        "CAD" to BigDecimal("1.434995"),
        "CHF" to BigDecimal("0.863205"),
        "CNY" to BigDecimal("6.6887"),
        "SGD" to BigDecimal("1.299118"),
        "AED" to BigDecimal("3.6725"),
        "SAR" to BigDecimal("3.75"),
        "QAR" to BigDecimal("3.64"),
        "KWD" to BigDecimal("0.311477"),
        "BHD" to BigDecimal("0.376"),
        "OMR" to BigDecimal("0.384497"),
        "HKD" to BigDecimal("7.838094"),
        "KRW" to BigDecimal("1334.691173"),
        "NZD" to BigDecimal("1.854901"),
        "SEK" to BigDecimal("10.495358"),
        "NOK" to BigDecimal("9.948541"),
        "DKK" to BigDecimal("6.990418"),
        "MXN" to BigDecimal("19.881291"),
        "BRL" to BigDecimal("5.648479"),
        "ZAR" to BigDecimal("17.73559"),
        "TRY" to BigDecimal("51.615627"),
        "THB" to BigDecimal("33.898845"),
        "MYR" to BigDecimal("4.158757"),
        "IDR" to BigDecimal("18428.689482"),
        "PHP" to BigDecimal("64.113364"),
        "VND" to BigDecimal("25987.812739"),
        "PLN" to BigDecimal("4.134797"),
        "TWD" to BigDecimal("33.032038"),
        "PKR" to BigDecimal("276.536167"),
        "BDT" to BigDecimal("124.965299"),
        "LKR" to BigDecimal("333.162209"),
        "NPR" to BigDecimal("148.727287"),
        "EGP" to BigDecimal("53.884546")
    )

    val defaultWatchlist: List<String> = listOf("INR", "USD", "EUR", "GBP", "AED", "SGD", "JPY", "AUD", "CAD", "CHF")

    fun infoFor(code: String): CurrencyInfo {
        val upper = code.uppercase()
        return curatedMap[upper] ?: CurrencyInfo(
            code = upper,
            name = upper,
            symbol = upper,
            flag = "🌐",
            decimals = 2,
            popular = false
        )
    }

    fun availableCurrencies(rates: Map<String, BigDecimal>): List<CurrencyInfo> {
        val curatedAvailable = curatedCurrencies.filter { rates.containsKey(it.code) }
        val extras = rates.keys
            .filter { !curatedMap.containsKey(it) }
            .sorted()
            .map { infoFor(it) }
        return curatedAvailable + extras
    }

    /**
     * Exact BigDecimal cross-rate conversion via USD pivot.
     */
    fun convert(
        amount: BigDecimal,
        fromCode: String,
        toCode: String,
        usdRates: Map<String, BigDecimal>
    ): BigDecimal {
        val from = fromCode.uppercase()
        val to = toCode.uppercase()
        if (from == to) return amount
        val fromRate = usdRates[from] ?: throw CalculationException("Unknown currency: $from")
        val toRate = usdRates[to] ?: throw CalculationException("Unknown currency: $to")
        if (fromRate.signum() <= 0 || toRate.signum() <= 0) {
            throw CalculationException("Invalid exchange rate for $from/$to")
        }
        val mc = MathContext(30, RoundingMode.HALF_UP)
        val amountInUsd = amount.divide(fromRate, mc)
        return amountInUsd.multiply(toRate, mc)
    }

    fun unitRate(fromCode: String, toCode: String, usdRates: Map<String, BigDecimal>): BigDecimal =
        convert(BigDecimal.ONE, fromCode, toCode, usdRates)

    fun formatAmount(
        amount: BigDecimal,
        code: String,
        grouping: GroupingStyle = GroupingStyle.WESTERN,
        exactUnitRate: Boolean = false
    ): String {
        if (amount.signum() == 0) {
            val dec = infoFor(code).decimals
            return if (!exactUnitRate && dec > 0) "0." + "0".repeat(dec) else "0"
        }
        val neg = amount.signum() < 0
        val absVal = amount.abs()
        val formatted = if (exactUnitRate) {
            val scale = when {
                absVal >= BigDecimal("100") -> 2
                absVal >= BigDecimal("1") -> 4
                absVal >= BigDecimal("0.01") -> 5
                else -> 6
            }
            val rounded = absVal.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros()
            val plain = rounded.toPlainString()
            val parts = plain.split('.')
            val intPart = NumberFormatter.groupDigits(parts[0], grouping)
            if (parts.size > 1) "$intPart.${parts[1]}" else intPart
        } else {
            val dec = infoFor(code).decimals
            val rounded = if (absVal < BigDecimal("0.01") && absVal.signum() > 0) {
                absVal.round(MathContext(4, RoundingMode.HALF_UP))
            } else {
                absVal.setScale(dec, RoundingMode.HALF_UP)
            }
            val plain = rounded.toPlainString()
            val parts = plain.split('.')
            val intPart = NumberFormatter.groupDigits(parts[0], grouping)
            if (parts.size > 1) "$intPart.${parts[1]}" else intPart
        }
        return if (neg) "-$formatted" else formatted
    }
}
