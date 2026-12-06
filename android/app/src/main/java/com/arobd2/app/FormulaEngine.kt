package com.arobd2.app

/**
 * FormulaEngine.kt — Veritabanındaki "formula" alanını A,B,C,D üzerinden hesap eder.
 * Örn: ((A*256)+B)/4 (RPM), ((A*256)+B)/1000 (Volt), ((A*256)+B*0.1 (Yağ Basıncı).
 */
object FormulaEngine {

    /** Güvenli değerlendirici: yalnızca A,B,C,D ve aritmetik işleçlere izin verir. */
    fun evaluate(formula: String, a: Int, b: Int = 0, c: Int = 0, d: Int = 0): Double {
        val f = formula.trim()
            .replace(")", ")")
            // "(A256)" benzeri kısaltmaları "(A*256)"'ya çevir
            .replace(Regex("([ABCD])(\\d+)"), "$1*$2")
        var expr = f
            .replace("A", a.toString())
            .replace("B", b.toString())
            .replace("C", c.toString())
            .replace("D", d.toString())
        // Sadece güvenli karakterler
        if (!expr.matches(Regex("^[0-9.\\s+\\-*/()%,.eE]+$"))) {
            return Double.NaN
        }
        expr = expr.replace("%", "/100")
        return try {
            evalSimple(expr)
        } catch (e: Exception) {
            Double.NaN
        }
    }

    private fun evalSimple(expr: String): Double {
        // Toplama/çıkarma seviyesi
        val trimmed = expr.replace(" ", "")
        if (trimmed.isEmpty()) return 0.0
        return ExprParser(trimmed).parseSum()
    }

    /** Küçük özyinelemeli ayrıştırıcı (yöntemler birbirine öne başvurabilir). */
    private class ExprParser(private val s: String) {
        private var idx = 0

        private fun peek(): Char = if (idx < s.length) s[idx] else '\u0000'
        private fun next(): Char = s[idx++]

        private fun parseNumber(): Double {
            val sb = StringBuilder()
            if (peek() == '-') { sb.append(next()) }
            while (idx < s.length && (s[idx].isDigit() || s[idx] == '.')) sb.append(s[idx++])
            return sb.toString().toDoubleOrNull() ?: 0.0
        }

        fun parseTerm(): Double {
            if (peek() == '(') {
                next()
                val v = parseSum()
                if (peek() == ')') next()
                return v
            }
            return parseNumber()
        }

        fun parseProduct(): Double {
            var v = parseTerm()
            while (idx < s.length && (peek() == '*' || peek() == '/')) {
                val op = next()
                val r = parseTerm()
                v = if (op == '*') v * r else if (r != 0.0) v / r else Double.NaN
            }
            return v
        }

        fun parseSum(): Double {
            var v = parseProduct()
            while (idx < s.length && (peek() == '+' || peek() == '-')) {
                val op = next()
                val r = parseProduct()
                v = if (op == '+') v + r else v - r
            }
            return v
        }
    }

    // ---- Formül / hesaplama sabitleri (ARAMA KARTI) ----
    const val DIESEL_DENSITY_G_L = 835.0
    const val AFR_DIESEL = 17.5 // dinamik AFR hedefi
    const val TANK_LITERS = 58.0
    const val EFB_LIFETIME_DAYS = 1825.0
    const val ISTOP_SOC_MIN = 75.0

    fun instantLPerHour(mafGS: Double): Double {
        val maf = if (mafGS <= 0) 2.5 else mafGS
        return (maf * 3600.0) / (AFR_DIESEL * DIESEL_DENSITY_G_L)
    }

    fun lPer100Km(lPerHour: Double, speedKmh: Double): Double =
        if (speedKmh > 2.0) (lPerHour / speedKmh) * 100.0 else 0.0

    fun rangeKm(fuelLiters: Double, l100: Double): Double =
        if (l100 > 0.05) (fuelLiters / l100) * 100.0 else 0.0

    fun batterySoh(battDays: Double): Double =
        (100.0 - (battDays / EFB_LIFETIME_DAYS) * 100.0).coerceIn(0.0, 100.0)

    fun batteryRemainingMonths(soh: Double): Double =
        (soh / 100.0) * (EFB_LIFETIME_DAYS / 30.0)

    fun batteryPowerWatt(volt: Double, amp: Double): Double = volt * amp

    fun gearLabel(raw: Int): String = when (raw) {
        0, 1 -> "P"
        2 -> "R"
        3 -> "N"
        else -> if (raw <= 9) "D${raw - 3}" else "D"
    }
}
