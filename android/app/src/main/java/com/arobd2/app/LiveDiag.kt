package com.arobd2.app

import android.content.Context
import com.arobd2.app.data.obdb.ObdbCommand
import com.arobd2.app.data.obdb.ObdbRepository
import com.arobd2.app.data.obdb.ObdbSensorItem
import com.arobd2.app.data.obdb.ObdbSignalParser
import com.arobd2.app.data.obdb.ObdbSource
import kotlinx.coroutines.delay

/**
 * Canlı ECU/OBD okuma yardımcıları (v3.3.1).
 * Simülasyon yok: veri yoksa null/N/A döner.
 */
object LiveDiag {

    data class VoltageSample(val min: Double, val max: Double, val start: Double, val end: Double, val samples: List<Double>) {
        val delta: Double get() = if (samples.isEmpty()) Double.NaN else kotlin.math.abs(start - min)
    }

    suspend fun readMode01Bytes(pidHex: String, header: String = "7E0"): List<Int>? {
        if (!ObdRuntime.isConnected) return null
        val cmd = ObdbCommand(hdr = header, cmd = mapOf("01" to pidHex), signals = emptyList())
        val res = ObdRuntime.runObdbCommands(listOf(cmd))
        val raw = res.firstOrNull()?.raw ?: return null
        val bytes = ObdbSignalParser.decodePayload(raw, "01", pidHex)
        return bytes.takeIf { it.isNotEmpty() }
    }

    suspend fun readMode01(pidHex: String, header: String = "7E0", formula: (List<Int>) -> Double?): Double? {
        val b = readMode01Bytes(pidHex, header) ?: return null
        return try { formula(b) } catch (_: Exception) { null }
    }

    suspend fun readPidById(id: String, header: String = ""): Double? {
        if (!ObdRuntime.isConnected) return null
        val r = ObdRuntime.readPidNow(id, header)
        return r.value.takeIf { it.isFinite() }
    }

    suspend fun readVoltageNow(): Double? {
        if (!ObdRuntime.isConnected) return null
        val v = ObdRuntime.readVoltageNow()
        return v.takeIf { it.isFinite() }
    }

    suspend fun sampleVoltage(durationMs: Long = 5000L, intervalMs: Long = 250L): VoltageSample {
        val samples = mutableListOf<Double>()
        val endAt = System.currentTimeMillis() + durationMs
        while (System.currentTimeMillis() < endAt) {
            val v = readVoltageNow()
            if (v != null) samples.add(v)
            delay(intervalMs)
        }
        readVoltageNow()?.let { if (samples.isEmpty() || it != samples.last()) samples.add(it) }
        if (samples.isEmpty()) return VoltageSample(Double.NaN, Double.NaN, Double.NaN, Double.NaN, emptyList())
        return VoltageSample(samples.minOrNull() ?: Double.NaN, samples.maxOrNull() ?: Double.NaN, samples.first(), samples.last(), samples)
    }

    suspend fun ensureObdb(context: Context): Boolean = ObdbRepository.ensureIndex(context)

    /** Seçili araç + SAEJ1979 setlerinde anahtar kelime/id ile sinyal ara. */
    suspend fun findSignal(context: Context, vehicleName: String, vararg keywords: String): ObdbSensorItem? {
        ensureObdb(context)
        val std = ObdbRepository.standardSet(context)
        val veh = if (vehicleName.isNotBlank()) ObdbRepository.vehicleSet(context, vehicleName) else null
        val vehItems = ObdbRepository.sensorsOf(veh, ObdbSource.VEHICLE, "veh:$vehicleName")
        val stdItems = ObdbRepository.sensorsOf(std, ObdbSource.STANDARD, "std:SAEJ1979")
        fun match(items: List<ObdbSensorItem>): ObdbSensorItem? {
            val kws = keywords.map { it.lowercase() }
            return items.firstOrNull { item ->
                val hay = (item.id + " " + item.name + " " + item.command.parameter + " " + item.category).lowercase()
                kws.all { k -> hay.contains(k) }
            } ?: items.firstOrNull { item ->
                val hay = (item.id + " " + item.name + " " + item.command.parameter).lowercase()
                kws.any { k -> hay.contains(k) }
            }
        }
        return match(vehItems) ?: match(stdItems)
    }

    /** Belirli bir OBDb sinyalini canlı oku. */
    suspend fun readSignal(context: Context, item: ObdbSensorItem): Double? {
        if (!ObdRuntime.isConnected) return null
        val results = ObdRuntime.runObdbCommands(listOf(item.command))
        val raw = results.firstOrNull()?.raw ?: return null
        val parsed = ObdbSignalParser.parse(raw, item.command, item.fmt)
        return parsed.value
    }

    /** Anahtar kelimelerle OBDb sinyali bulup oku. */
    suspend fun readSignalByKeywords(context: Context, vehicleName: String, vararg keywords: String): Pair<Double?, ObdbSensorItem?> {
        val item = findSignal(context, vehicleName, *keywords) ?: return null to null
        val v = readSignal(context, item)
        return v to item
    }

    /** Belirli header'dan DTC oku (Mode 03). C0xxx ABS kodları için. */
    suspend fun readDtcsForHeader(header: String): List<String> {
        if (!ObdRuntime.isConnected) return emptyList()
        val cmd = ObdbCommand(hdr = header, cmd = mapOf("03" to ""), signals = emptyList())
        val res = ObdRuntime.runObdbCommands(listOf(cmd))
        val raw = res.firstOrNull()?.raw ?: return emptyList()
        val bytes = ObdbSignalParser.decodePayload(raw, "03", "")
        return parseDtcBytes(bytes)
    }

    fun parseDtcBytes(bytes: List<Int>): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        while (i + 1 < bytes.size) {
            val a = bytes[i]; val b = bytes[i + 1]
            i += 2
            if (a == 0 && b == 0) continue
            val type = when ((a shr 6) and 0x3) { 0 -> 'P'; 1 -> 'C'; 2 -> 'B'; else -> 'U' }
            val d1 = (a shr 4) and 0x3
            val d2 = a and 0xF
            val d3 = (b shr 4) and 0xF
            val d4 = b and 0xF
            out.add("%c%d%X%X%X".format(type, d1, d2, d3, d4))
        }
        return out.distinct()
    }

    fun fmt(v: Double?, digits: Int = 1, suffix: String = ""): String {
        if (v == null || !v.isFinite()) return "N/A"
        val s = "%.${digits}f".format(v)
        return if (suffix.isBlank()) s else "$s $suffix"
    }

    fun statusFrom(v: Double?, warnAbove: Double? = null, critAbove: Double? = null, warnBelow: Double? = null, critBelow: Double? = null, warnAbsAbove: Double? = null, critAbsAbove: Double? = null): DiagnosticStatus {
        if (v == null || !v.isFinite()) return DiagnosticStatus.UNKNOWN
        val av = kotlin.math.abs(v)
        if (critAbsAbove != null && av >= critAbsAbove) return DiagnosticStatus.CRITICAL
        if (critAbove != null && v >= critAbove) return DiagnosticStatus.CRITICAL
        if (critBelow != null && v <= critBelow) return DiagnosticStatus.CRITICAL
        if (warnAbsAbove != null && av >= warnAbsAbove) return DiagnosticStatus.WARNING
        if (warnAbove != null && v >= warnAbove) return DiagnosticStatus.WARNING
        if (warnBelow != null && v <= warnBelow) return DiagnosticStatus.WARNING
        return DiagnosticStatus.HEALTHY
    }

    fun notConnectedCheck(id: String, tr: String, de: String, cat: String, pids: List<String> = emptyList()): DiagnosticCheck =
        DiagnosticCheck(id, tr, de, cat, DiagnosticStatus.UNKNOWN, "N/A",
            "ECU Bağlı Değil. Canlı veri için OBD bağlantısı kurun.",
            "ECU nicht verbunden. Für Live-Daten OBD-Verbindung herstellen.",
            pids, "", "", "Önce Bağlantı Merkezi'nden bağlanın.", "Zuerst im Verbindungszentrum verbinden.")

    fun naCheck(id: String, tr: String, de: String, cat: String, value: String = "N/A", pids: List<String> = emptyList(), reasonTr: String = "Bu araçta desteklenmiyor veya ECU yanıt vermedi (N/A).", reasonDe: String = "Bei diesem Fahrzeug nicht unterstützt oder keine ECU-Antwort (N/A)."): DiagnosticCheck =
        DiagnosticCheck(id, tr, de, cat, DiagnosticStatus.UNKNOWN, value,
            reasonTr, reasonDe, pids, "", "", "Desteklenmiyorsa normaldir.", "Wenn nicht unterstützt, ist das normal.")
}
