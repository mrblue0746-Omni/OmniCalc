package com.omnicalc.app.engine

import java.math.BigDecimal

data class PhysicalConstant(
    val symbol: String,
    val name: String,
    val value: String,
    val unit: String,
    val category: String,
    val exprToken: String
)

object PhysicalConstants {
    val all = listOf(
        PhysicalConstant("π", "Pi", "3.14159265358979323846", "", "Mathematical", "pi"),
        PhysicalConstant("e", "Euler's Number", "2.71828182845904523536", "", "Mathematical", "e"),
        PhysicalConstant("φ", "Golden Ratio", "1.61803398874989484820", "", "Mathematical", "phi"),
        PhysicalConstant("τ", "Tau (2π)", "6.28318530717958647692", "", "Mathematical", "tau"),
        PhysicalConstant("γ", "Euler–Mascheroni", "0.57721566490153286061", "", "Mathematical", "0.57721566490153286061"),
        PhysicalConstant("c", "Speed of Light", "299792458", "m/s", "Universal", "c_light"),
        PhysicalConstant("h", "Planck Constant", "6.62607015E-34", "J·s", "Universal", "h_planck"),
        PhysicalConstant("ħ", "Reduced Planck", "1.054571817E-34", "J·s", "Universal", "hbar"),
        PhysicalConstant("G", "Gravitational Const", "6.67430E-11", "m³/(kg·s²)", "Universal", "G_grav"),
        PhysicalConstant("g₀", "Standard Gravity", "9.80665", "m/s²", "Universal", "g0"),
        PhysicalConstant("ε₀", "Vacuum Permittivity", "8.8541878128E-12", "F/m", "Electromagnetic", "eps0"),
        PhysicalConstant("μ₀", "Vacuum Permeability", "1.25663706212E-6", "N/A²", "Electromagnetic", "mu0"),
        PhysicalConstant("kₑ", "Coulomb Constant", "8.9875517923E9", "N·m²/C²", "Electromagnetic", "8.9875517923e9"),
        PhysicalConstant("qₑ", "Elementary Charge", "1.602176634E-19", "C", "Electromagnetic", "qe"),
        PhysicalConstant("k_B", "Boltzmann Constant", "1.380649E-23", "J/K", "Thermodynamic", "kB"),
        PhysicalConstant("N_A", "Avogadro Constant", "6.02214076E23", "mol⁻¹", "Thermodynamic", "NA"),
        PhysicalConstant("R", "Molar Gas Constant", "8.314462618", "J/(mol·K)", "Thermodynamic", "R_gas"),
        PhysicalConstant("σ", "Stefan–Boltzmann", "5.670374419E-8", "W/(m²·K⁴)", "Thermodynamic", "sigma_sb"),
        PhysicalConstant("atm", "Standard Atmosphere", "101325", "Pa", "Thermodynamic", "101325"),
        PhysicalConstant("mₑ", "Electron Mass", "9.1093837015E-31", "kg", "Atomic", "me"),
        PhysicalConstant("mₚ", "Proton Mass", "1.67262192369E-27", "kg", "Atomic", "mp"),
        PhysicalConstant("mₙ", "Neutron Mass", "1.67492749804E-27", "kg", "Atomic", "mn"),
        PhysicalConstant("u", "Atomic Mass Unit", "1.66053906660E-27", "kg", "Atomic", "1.66053906660e-27"),
        PhysicalConstant("a₀", "Bohr Radius", "5.29177210903E-11", "m", "Atomic", "5.29177210903e-11"),
        PhysicalConstant("α", "Fine-Structure Const", "7.2973525693E-3", "", "Atomic", "7.2973525693e-3"),
        PhysicalConstant("au", "Astronomical Unit", "1.495978707E11", "m", "Astronomy", "1.495978707e11"),
        PhysicalConstant("ly", "Light-Year", "9.4607304725808E15", "m", "Astronomy", "9.4607304725808e15"),
        PhysicalConstant("pc", "Parsec", "3.085677581491367E16", "m", "Astronomy", "3.085677581491367e16")
    )
}

data class UnitDef(
    val code: String,
    val name: String,
    val toBase: BigDecimal,
    val isTemperature: Boolean = false
)

data class UnitCategory(
    val name: String,
    val units: List<UnitDef>
)

object UnitConverter {
    val categories = listOf(
        UnitCategory("Length", listOf(
            UnitDef("m", "Meter", BigDecimal("1")),
            UnitDef("km", "Kilometer", BigDecimal("1000")),
            UnitDef("cm", "Centimeter", BigDecimal("0.01")),
            UnitDef("mm", "Millimeter", BigDecimal("0.001")),
            UnitDef("µm", "Micrometer", BigDecimal("1e-6")),
            UnitDef("nm", "Nanometer", BigDecimal("1e-9")),
            UnitDef("pm", "Picometer", BigDecimal("1e-12")),
            UnitDef("mi", "Mile", BigDecimal("1609.344")),
            UnitDef("yd", "Yard", BigDecimal("0.9144")),
            UnitDef("ft", "Foot", BigDecimal("0.3048")),
            UnitDef("in", "Inch", BigDecimal("0.0254")),
            UnitDef("nmi", "Nautical Mile", BigDecimal("1852")),
            UnitDef("au", "Astronomical Unit", BigDecimal("149597870700")),
            UnitDef("ly", "Light-Year", BigDecimal("9460730472580800")),
            UnitDef("pc", "Parsec", BigDecimal("3.085677581491367e16"))
        )),
        UnitCategory("Mass", listOf(
            UnitDef("kg", "Kilogram", BigDecimal("1")),
            UnitDef("g", "Gram", BigDecimal("0.001")),
            UnitDef("mg", "Milligram", BigDecimal("1e-6")),
            UnitDef("µg", "Microgram", BigDecimal("1e-9")),
            UnitDef("t", "Metric Tonne", BigDecimal("1000")),
            UnitDef("lb", "Pound", BigDecimal("0.45359237")),
            UnitDef("oz", "Ounce", BigDecimal("0.028349523125")),
            UnitDef("st", "Stone", BigDecimal("6.35029318")),
            UnitDef("ct", "Carat", BigDecimal("0.0002")),
            UnitDef("u", "Atomic Mass Unit", BigDecimal("1.66053906660e-27"))
        )),
        UnitCategory("Temperature", listOf(
            UnitDef("°C", "Celsius", BigDecimal.ONE, true),
            UnitDef("°F", "Fahrenheit", BigDecimal.ONE, true),
            UnitDef("K", "Kelvin", BigDecimal.ONE, true),
            UnitDef("°R", "Rankine", BigDecimal.ONE, true)
        )),
        UnitCategory("Area", listOf(
            UnitDef("m²", "Square Meter", BigDecimal("1")),
            UnitDef("km²", "Square Kilometer", BigDecimal("1e6")),
            UnitDef("cm²", "Square Centimeter", BigDecimal("1e-4")),
            UnitDef("mm²", "Square Millimeter", BigDecimal("1e-6")),
            UnitDef("ha", "Hectare", BigDecimal("10000")),
            UnitDef("ac", "Acre", BigDecimal("4046.8564224")),
            UnitDef("mi²", "Square Mile", BigDecimal("2589988.110336")),
            UnitDef("yd²", "Square Yard", BigDecimal("0.83612736")),
            UnitDef("ft²", "Square Foot", BigDecimal("0.09290304")),
            UnitDef("in²", "Square Inch", BigDecimal("0.00064516"))
        )),
        UnitCategory("Volume", listOf(
            UnitDef("L", "Liter", BigDecimal("1")),
            UnitDef("mL", "Milliliter", BigDecimal("0.001")),
            UnitDef("m³", "Cubic Meter", BigDecimal("1000")),
            UnitDef("cm³", "Cubic Centimeter", BigDecimal("0.001")),
            UnitDef("gal", "US Gallon", BigDecimal("3.785411784")),
            UnitDef("imp gal", "UK Gallon", BigDecimal("4.54609")),
            UnitDef("qt", "US Quart", BigDecimal("0.946352946")),
            UnitDef("pt", "US Pint", BigDecimal("0.473176473")),
            UnitDef("cup", "US Cup", BigDecimal("0.2365882365")),
            UnitDef("fl oz", "US Fluid Ounce", BigDecimal("0.0295735295625")),
            UnitDef("tbsp", "Tablespoon", BigDecimal("0.01478676478125")),
            UnitDef("tsp", "Teaspoon", BigDecimal("0.00492892159375")),
            UnitDef("ft³", "Cubic Foot", BigDecimal("28.316846592"))
        )),
        UnitCategory("Time", listOf(
            UnitDef("s", "Second", BigDecimal("1")),
            UnitDef("ms", "Millisecond", BigDecimal("0.001")),
            UnitDef("µs", "Microsecond", BigDecimal("1e-6")),
            UnitDef("ns", "Nanosecond", BigDecimal("1e-9")),
            UnitDef("min", "Minute", BigDecimal("60")),
            UnitDef("h", "Hour", BigDecimal("3600")),
            UnitDef("d", "Day", BigDecimal("86400")),
            UnitDef("wk", "Week", BigDecimal("604800")),
            UnitDef("mo", "Avg Month (30.4375d)", BigDecimal("2629800")),
            UnitDef("yr", "Julian Year (365.25d)", BigDecimal("31557600")),
            UnitDef("dec", "Decade", BigDecimal("315576000")),
            UnitDef("cen", "Century", BigDecimal("3155760000"))
        )),
        UnitCategory("Speed", listOf(
            UnitDef("m/s", "Meters/sec", BigDecimal("1")),
            UnitDef("km/h", "Kilometers/hour", BigDecimal("0.2777777777777778")),
            UnitDef("mph", "Miles/hour", BigDecimal("0.44704")),
            UnitDef("kn", "Knot", BigDecimal("0.5144444444444445")),
            UnitDef("ft/s", "Feet/sec", BigDecimal("0.3048")),
            UnitDef("Mach", "Mach (sea level)", BigDecimal("340.29")),
            UnitDef("c", "Speed of Light", BigDecimal("299792458"))
        )),
        UnitCategory("Data Storage", listOf(
            UnitDef("B", "Byte", BigDecimal("1")),
            UnitDef("bit", "Bit", BigDecimal("0.125")),
            UnitDef("KB", "Kilobyte (10³)", BigDecimal("1000")),
            UnitDef("MB", "Megabyte (10⁶)", BigDecimal("1e6")),
            UnitDef("GB", "Gigabyte (10⁹)", BigDecimal("1e9")),
            UnitDef("TB", "Terabyte (10¹²)", BigDecimal("1e12")),
            UnitDef("PB", "Petabyte (10¹⁵)", BigDecimal("1e15")),
            UnitDef("KiB", "Kibibyte (2¹⁰)", BigDecimal("1024")),
            UnitDef("MiB", "Mebibyte (2²⁰)", BigDecimal("1048576")),
            UnitDef("GiB", "Gibibyte (2³⁰)", BigDecimal("1073741824")),
            UnitDef("TiB", "Tebibyte (2⁴⁰)", BigDecimal("1099511627776")),
            UnitDef("PiB", "Pebibyte (2⁵⁰)", BigDecimal("1125899906842624"))
        )),
        UnitCategory("Energy", listOf(
            UnitDef("J", "Joule", BigDecimal("1")),
            UnitDef("kJ", "Kilojoule", BigDecimal("1000")),
            UnitDef("MJ", "Megajoule", BigDecimal("1e6")),
            UnitDef("cal", "Calorie (th)", BigDecimal("4.184")),
            UnitDef("kcal", "Kilocalorie (Food)", BigDecimal("4184")),
            UnitDef("Wh", "Watt-hour", BigDecimal("3600")),
            UnitDef("kWh", "Kilowatt-hour", BigDecimal("3600000")),
            UnitDef("eV", "Electronvolt", BigDecimal("1.602176634e-19")),
            UnitDef("BTU", "BTU (IT)", BigDecimal("1055.05585262")),
            UnitDef("ft·lb", "Foot-pound", BigDecimal("1.3558179483314"))
        )),
        UnitCategory("Power", listOf(
            UnitDef("W", "Watt", BigDecimal("1")),
            UnitDef("kW", "Kilowatt", BigDecimal("1000")),
            UnitDef("MW", "Megawatt", BigDecimal("1e6")),
            UnitDef("GW", "Gigawatt", BigDecimal("1e9")),
            UnitDef("hp", "Horsepower (mech)", BigDecimal("745.6998715822702")),
            UnitDef("PS", "Metric Horsepower", BigDecimal("735.49875")),
            UnitDef("BTU/h", "BTU per hour", BigDecimal("0.2930710701722222"))
        )),
        UnitCategory("Pressure", listOf(
            UnitDef("Pa", "Pascal", BigDecimal("1")),
            UnitDef("kPa", "Kilopascal", BigDecimal("1000")),
            UnitDef("MPa", "Megapascal", BigDecimal("1e6")),
            UnitDef("bar", "Bar", BigDecimal("100000")),
            UnitDef("atm", "Atmosphere", BigDecimal("101325")),
            UnitDef("psi", "PSI", BigDecimal("6894.757293168361")),
            UnitDef("mmHg", "mmHg / Torr", BigDecimal("133.322387415"))
        )),
        UnitCategory("Angle", listOf(
            UnitDef("°", "Degree", BigDecimal("1")),
            UnitDef("rad", "Radian", BigDecimal("57.2957795130823208768")),
            UnitDef("grad", "Gradian", BigDecimal("0.9")),
            UnitDef("turn", "Full Turn", BigDecimal("360")),
            UnitDef("'", "Arcminute", BigDecimal("0.0166666666666666667")),
            UnitDef("\"", "Arcsecond", BigDecimal("0.0002777777777777778"))
        )),
        UnitCategory("Force", listOf(
            UnitDef("N", "Newton", BigDecimal("1")),
            UnitDef("kN", "Kilonewton", BigDecimal("1000")),
            UnitDef("dyn", "Dyne", BigDecimal("1e-5")),
            UnitDef("lbf", "Pound-force", BigDecimal("4.4482216152605")),
            UnitDef("kgf", "Kilogram-force", BigDecimal("9.80665"))
        )),
        UnitCategory("Frequency", listOf(
            UnitDef("Hz", "Hertz", BigDecimal("1")),
            UnitDef("kHz", "Kilohertz", BigDecimal("1000")),
            UnitDef("MHz", "Megahertz", BigDecimal("1e6")),
            UnitDef("GHz", "Gigahertz", BigDecimal("1e9")),
            UnitDef("THz", "Terahertz", BigDecimal("1e12")),
            UnitDef("RPM", "Rev / minute", BigDecimal("0.016666666666666667"))
        ))
    )

    fun convert(value: BigDecimal, from: UnitDef, to: UnitDef, precision: Int = 30): BigDecimal {
        if (from.code == to.code) return value
        val ctx = BigMath.mc(precision + 10)
        if (from.isTemperature && to.isTemperature) {
            val kelvin = when (from.code) {
                "K" -> value
                "°C" -> value.add(BigDecimal("273.15"), ctx)
                "°F" -> value.add(BigDecimal("459.67"), ctx).multiply(BigDecimal("5"), ctx).divide(BigDecimal("9"), ctx)
                "°R" -> value.multiply(BigDecimal("5"), ctx).divide(BigDecimal("9"), ctx)
                else -> value
            }
            return when (to.code) {
                "K" -> kelvin
                "°C" -> kelvin.subtract(BigDecimal("273.15"), ctx)
                "°F" -> kelvin.multiply(BigDecimal("9"), ctx).divide(BigDecimal("5"), ctx).subtract(BigDecimal("459.67"), ctx)
                "°R" -> kelvin.multiply(BigDecimal("9"), ctx).divide(BigDecimal("5"), ctx)
                else -> kelvin
            }.round(BigMath.mc(precision))
        }
        return value.multiply(from.toBase, ctx).divide(to.toBase, ctx).round(BigMath.mc(precision))
    }
}
