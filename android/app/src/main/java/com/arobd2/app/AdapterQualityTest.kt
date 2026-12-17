package com.arobd2.app

import java.util.Locale

/**
 * AdapterQualityTest.kt - v3.3.0 "Professional Core"
 *
 * ATI ve dusuk seviye AT komutlariyla adaptorun gercek chip kalitesini olcer.
 * Orijinal/iyi ELM327 genelde ATI ile "ELM327 v1.5"/"v2.2" doner ve gelismis
 * komutlari destekler. Klon v2.1'ler ATL0/ATS0/ATCRA gibi komutlarda '?'/ERROR
 * verir ve komut basina gecikme (latency) belirgin sekilde artar.
 */
object AdapterQualityTest {

    enum class Verdict { ORIGINAL, GOOD, CLONE_WARNING, UNKNOWN }

    data class Step(val cmd: String, val answer: String, val latencyMs: Long, val ok: Boolean)
    data class Report(
        val verdict: Verdict,
        val titleTr: String,
        val titleDe: String,
        val detailTr: String,
        val detailDe: String,
        val identity: String,
        val avgLatencyMs: Long,
        val steps: List<Step>,
    ) {
        val title: String get() = if (Lang.isDE) titleDe else titleTr
        val detail: String get() = if (Lang.isDE) detailDe else detailTr
    }

    private val PROBE_COMMANDS = listOf("ATI", "ATE0", "ATH1", "ATL0", "ATS1", "ATDP")

    fun analyze(identity: String, steps: List<Step>, pingOk: Boolean): Report {
        val id = identity.trim().uppercase(Locale.ROOT)
        val failures = steps.count { !it.ok }
        val avg = if (steps.isNotEmpty()) steps.map { it.latencyMs }.average().toLong() else -1
        val isV21Clone = id.contains("V2.1") || id.contains("2.1")
        val isModernOriginal = listOf("V1.5", "V2.2", "V3.0").any { id.contains(it) } &&
            !id.contains("CLONE")
        val unsupportedAdvanced = steps.any { (it.cmd == "ATL0" || it.cmd == "ATS1") && !it.ok }

        val verdict = when {
            isV21Clone || (failures >= 2 && avg > 120) -> Verdict.CLONE_WARNING
            isModernOriginal && failures == 0 && avg in 0..90 && pingOk -> Verdict.ORIGINAL
            failures <= 1 && avg in 0..140 && pingOk -> Verdict.GOOD
            identity.isBlank() -> Verdict.UNKNOWN
            else -> Verdict.CLONE_WARNING
        }
        val (titleTr, titleDe) = when (verdict) {
            Verdict.ORIGINAL -> "Orijinal / Yuksek Kalite ELM327" to "Original / Hochwertiger ELM327"
            Verdict.GOOD -> "Iyi Calisan Adaptor" to "Gut funktionierender Adapter"
            Verdict.CLONE_WARNING -> "KLON v2.1 UYARISI" to "KLON v2.1 WARNUNG"
            Verdict.UNKNOWN -> "Adaptor Tespit Edilemedi" to "Adapter nicht erkannt"
        }
        val detailTr = buildString {
            append("Kimlik: ${identity.ifBlank { "N/A" }}")
            append(" | Ort. gecikme: ${if (avg >= 0) "$avg ms" else "N/A"}")
            append(" | Basarisiz AT: $failures/${steps.size}")
            append(" | ECU 0100: ${if (pingOk) "yanit var" else "yanit yok"}")
            if (verdict == Verdict.CLONE_WARNING)
                append(". Klon v2.1 komutlari gecikmeli/eksik destekler; PID taramasi ve hizli mod otomatik uyarlanir.")
            if (unsupportedAdvanced)
                append(". ATL0/ATS1 desteklenmiyor: ELM hizli modu devre disi birakildi.")
        }
        val detailDe = buildString {
            append("Identitat: ${identity.ifBlank { "N/A" }}")
            append(" | Mittlere Latenz: ${if (avg >= 0) "$avg ms" else "N/A"}")
            append(" | Fehlgeschlagene AT: $failures/${steps.size}")
            append(" | ECU 0100: ${if (pingOk) "Antwort" else "keine Antwort"}")
            if (verdict == Verdict.CLONE_WARNING)
                append(". Clone v2.1 unterstutzt Befehle verzogert/teilweise; PID-Scan und Fast-Mode passen sich automatisch an.")
            if (unsupportedAdvanced)
                append(". ATL0/ATS1 nicht unterstutzt: ELM-Schnellmodus deaktiviert.")
        }
        return Report(verdict, titleTr, titleDe, detailTr, detailDe,
            identity, avg, steps)
    }

    fun probeCommands(): List<String> = PROBE_COMMANDS
}
