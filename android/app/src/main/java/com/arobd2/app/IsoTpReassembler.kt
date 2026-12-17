package com.arobd2.app

import java.util.Locale

/**
 * IsoTpReassembler.kt - v3.3.0 "Professional Core"
 *
 * ISO 15765-2 (ISO-TP) coklu cerceve yanitlarini birlestirir:
 *   Single frame : 0x0N + N bayt
 *   First frame  : 1x xx + toplam uzunluk (12 bit)
 *   Consecutive  : 2x + 1..7 bayt (sira numarasi dogrulanir)
 *   Flow control : 3x (yanitta beklenmez, atlanir)
 *
 * Farkli modul header'lari icin AT SH + AT CRA birlikte kullanilir; filtre
 * desteklemeyen klonlarda AT CRA sessizce yok sayilir, veri kaybi olmaz.
 */
object IsoTpReassembler {

    data class Reassembly(val payload: List<Int>, val frames: Int, val valid: Boolean, val error: String)

    private fun tokenize(line: String): List<Int> {
        val out = mutableListOf<Int>()
        line.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { piece ->
            val t = piece.trim()
            if (t.length == 8 && t.startsWith("18DA", true)) {
                t.toIntOrNull(16)?.let { out.add(it) } // 29-bit CAN ID tek token
                return@forEach
            }
            if (t.length >= 5 && t.substring(0, 3).toIntOrNull(16) in 0x700..0x7FF) {
                out.add(t.substring(0, 3).toInt(16))
                var i = 3
                while (i + 1 < t.length) { out.add(t.substring(i, i + 2).toInt(16)); i += 2 }
                return@forEach
            }
            if (t.length % 2 == 0 && t.all { it.isDigit() || it.uppercaseChar() in 'A'..'F' }) {
                var i = 0
                while (i < t.length) { out.add(t.substring(i, i + 2).toInt(16)); i += 2 }
            }
        }
        return out
    }

    /**
     * ELM327 ham cikti satirlarindan (header'li/headersiz) ISO-TP verisini ayiklar.
     * Birden fazla ECU yaniti varsa ilk tamamlanan cerceve dizisi dondurulur.
     */
    fun reassemble(raw: String): Reassembly {
        val lines = raw.replace(">", "").split(Regex("[\\r\\n]+")).filter { it.isNotBlank() }
        var payload = mutableListOf<Int>()
        var expected = -1
        var nextSeq = 1
        var frames = 0
        var error = ""
        for (line in lines) {
            var toks = tokenize(line)
            if (toks.isEmpty()) continue
            if (toks[0] in 0x700..0x7FF || toks[0] in 0x18DA0000..0x18DAFFFF) toks = toks.drop(1)
            if (toks.isEmpty()) continue
            val pci = toks[0]
            when {
                (pci and 0xF0) == 0x00 -> { // single frame
                    val n = pci and 0x0F
                    if (n <= toks.size - 1) return Reassembly(toks.drop(1).take(n), 1, true, "")
                }
                (pci and 0xF0) == 0x10 -> { // first frame
                    if (toks.size < 3) continue
                    expected = ((pci and 0x0F) shl 8) or toks[1]
                    payload = toks.drop(2).toMutableList()
                    nextSeq = 1
                    frames = 1
                }
                (pci and 0xF0) == 0x20 -> { // consecutive frame
                    if (expected < 0) continue
                    val seq = pci and 0x0F
                    if (seq != nextSeq) {
                        error = "ISO-TP sira hatasi: beklenen $nextSeq, gelen $seq"
                        break
                    }
                    payload.addAll(toks.drop(1))
                    nextSeq = (nextSeq + 1) and 0x0F
                    frames++
                }
                (pci and 0xF0) == 0x30 -> continue // flow control
                else -> continue
            }
            if (expected > 0 && payload.size >= expected) {
                return Reassembly(payload.take(expected), frames, true, "")
            }
        }
        if (expected > 0 && payload.isNotEmpty()) {
            return Reassembly(payload.take(expected), frames, payload.size >= expected,
                if (payload.size < expected) "Eksik cerceve: ${payload.size}/$expected" else "")
        }
        return Reassembly(emptyList(), frames, false, error.ifBlank { "ISO-TP cerceve yok" })
    }

    /** Test/cihaz yanitinda coklu cerceve var mi? (hizli kontrol) */
    fun hasMultiFrame(raw: String): Boolean =
        raw.replace(">", "").split(Regex("[\\r\\n]+")).any { line ->
            tokenize(line).let { t ->
                val b = if (t.isNotEmpty() && (t[0] in 0x700..0x7FF || t[0] in 0x18DA0000..0x18DAFFFF))
                    t.drop(1) else t
                b.isNotEmpty() && (b[0] and 0xF0) in listOf(0x10, 0x20)
            }
        }

    /**
     * AT CRA yaniti klon adaptorde '?' donerse filtre kapatilir; bu durumda
     * veri yine gelir (filtresiz), yalnizca gurultu artar.
     */
    fun craSupported(raw: String): Boolean {
        val up = raw.uppercase(Locale.ROOT)
        return !up.contains("ERROR") && up.trim() != "?" && !up.contains("?\r")
    }
}
