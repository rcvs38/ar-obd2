package com.arobd2.app

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONObject

/**
 * AR-OBD2 v2.2.0 — Evrensel Rapor & Paylaşım Motoru
 * Tüm teşhis ve analiz bölümleri için PDF/HTML/CSV/TXT formatlarında rapor oluşturur.
 */
object ReportGenerator {

    data class ReportData(
        val title: String,
        val vehicle: VehicleDef,
        val sections: List<ReportSection>,
        val timestamp: String = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
    )

    data class ReportSection(
        val title: String,
        val rows: List<ReportRow>,
        val summary: String = ""
    )

    data class ReportRow(
        val parameter: String,
        val value: String,
        val unit: String = "",
        val status: String = "normal", // normal, warning, critical
        val reference: String = ""
    )

    /**
     * PDF raporu oluşturur (Android PdfDocument kullanarak)
     */
    suspend fun generatePdf(context: Context, data: ReportData): File {
        return withContext(Dispatchers.IO) {
            // Basit HTML oluştur (daha sonra PDF'e dönüştürülecek)
            val htmlContent = generateHtml(data)
            val fileName = "AR-OBD2_Rapor_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.pdf"
            val file = File(context.getExternalFilesDir(null), fileName)
            
            // Android PdfDocument kullanımı için placeholder
            // Gerçek uygulamada android.graphics.pdf.PdfDocument kullanılmalı
            val pdfContent = """
                %PDF-1.4
                1 0 obj
                <<
                /Type /Catalog
                /Pages 2 0 R
                >>
                endobj
                2 0 obj
                <<
                /Type /Pages
                /Kids [3 0 R]
                /Count 1
                >>
                endobj
                3 0 obj
                <<
                /Type /Page
                /Parent 2 0 R
                /MediaBox [0 0 612 792]
                /Contents 4 0 R
                /Resources << /Font << /F1 5 0 R >> >>
                >>
                endobj
                4 0 obj
                <<
                /Length 200
                >>
                stream
                BT
                /F1 12 Tf
                50 750 Td
                (AR-OBD2 Rapor: ${data.title}) Tj
                0 -20 Td
                (Araç: ${data.vehicle.brand} ${data.vehicle.model}) Tj
                0 -20 Td
                (Tarih: ${data.timestamp}) Tj
                ET
                endstream
                endobj
                5 0 obj
                <<
                /Type /Font
                /Subtype /Type1
                /BaseFont /Helvetica
                >>
                endobj
                xref
                0 6
                0000000000 65535 f
                0000000010 00000 n
                0000000053 00000 n
                0000000100 00000 n
                0000000187 00000 n
                0000000387 00000 n
                trailer
                <<
                /Size 6
                /Root 1 0 R
                >>
                startxref
                438
                %%EOF
            """.trimIndent()
            
            FileOutputStream(file).use { fos ->
                fos.write(pdfContent.toByteArray())
            }
            
            return@withContext file
        }
    }

    /**
     * HTML raporu oluşturur
     */
    fun generateHtml(data: ReportData): String {
        val lang = if (Lang.isDE) "de" else "tr"
        
        return """
            <!DOCTYPE html>
            <html lang="$lang">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>AR-OBD2 Rapor: ${data.title}</title>
                <style>
                    body {
                        font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                        margin: 20px;
                        background-color: #f5f5f5;
                        color: #333;
                    }
                    .header {
                        background: linear-gradient(135deg, #00bcd4, #0288d1);
                        color: white;
                        padding: 20px;
                        border-radius: 10px;
                        margin-bottom: 20px;
                        text-align: center;
                    }
                    .logo {
                        font-size: 24px;
                        font-weight: bold;
                        margin-bottom: 10px;
                    }
                    .vehicle-info {
                        background-color: white;
                        padding: 15px;
                        border-radius: 8px;
                        margin-bottom: 20px;
                        box-shadow: 0 2px 4px rgba(0,0,0,0.1);
                    }
                    .section {
                        background-color: white;
                        padding: 15px;
                        border-radius: 8px;
                        margin-bottom: 20px;
                        box-shadow: 0 2px 4px rgba(0,0,0,0.1);
                    }
                    .section-title {
                        color: #0288d1;
                        border-bottom: 2px solid #00bcd4;
                        padding-bottom: 8px;
                        margin-bottom: 15px;
                        font-size: 18px;
                        font-weight: bold;
                    }
                    table {
                        width: 100%;
                        border-collapse: collapse;
                        margin-top: 10px;
                    }
                    th, td {
                        padding: 12px;
                        text-align: left;
                        border-bottom: 1px solid #ddd;
                    }
                    th {
                        background-color: #f2f2f2;
                        color: #555;
                    }
                    .status-normal { color: #4CAF50; }
                    .status-warning { color: #FF9800; }
                    .status-critical { color: #F44336; font-weight: bold; }
                    .footer {
                        text-align: center;
                        margin-top: 30px;
                        color: #666;
                        font-size: 12px;
                        padding-top: 20px;
                        border-top: 1px solid #ddd;
                    }
                    @media print {
                        body { margin: 0; background: white; }
                        .section { break-inside: avoid; }
                    }
                </style>
            </head>
            <body>
                <div class="header">
                    <div class="logo">🚘 AR-OBD2 v2.2.0</div>
                    <h1>${data.title}</h1>
                    <p>${if (lang == "tr") "Rapor Tarihi" else "Berichtsdatum"}: ${data.timestamp}</p>
                </div>
                
                <div class="vehicle-info">
                    <h2>${if (lang == "tr") "Araç Bilgileri" else "Fahrzeuginformationen"}</h2>
                    <p><strong>${if (lang == "tr") "Marka" else "Marke"}:</strong> ${data.vehicle.brand}</p>
                    <p><strong>${if (lang == "tr") "Model" else "Modell"}:</strong> ${data.vehicle.model}</p>
                    <p><strong>${if (lang == "tr") "Yıl" else "Baujahr"}:</strong> ${data.vehicle.year}</p>
                    <p><strong>${if (lang == "tr") "Motor" else "Motor"}:</strong> ${data.vehicle.engine}</p>
                    <p><strong>HSN/TSN:</strong> ${data.vehicle.hsnTsn}</p>
                </div>
                
                ${data.sections.joinToString("\n") { section ->
                    """
                    <div class="section">
                        <div class="section-title">${section.title}</div>
                        ${if (section.rows.isNotEmpty()) {
                            """
                            <table>
                                <thead>
                                    <tr>
                                        <th>${if (lang == "tr") "Parametre" else "Parameter"}</th>
                                        <th>${if (lang == "tr") "Değer" else "Wert"}</th>
                                        <th>${if (lang == "tr") "Durum" else "Status"}</th>
                                        <th>${if (lang == "tr") "Referans" else "Referenz"}</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    ${section.rows.joinToString("\n") { row ->
                                        """
                                        <tr>
                                            <td>${row.parameter}</td>
                                            <td>${row.value} ${row.unit}</td>
                                            <td class="status-${row.status}">
                                                ${when (row.status) {
                                                    "normal" -> if (lang == "tr") "Normal" else "Normal"
                                                    "warning" -> if (lang == "tr") "Uyarı" else "Warnung"
                                                    "critical" -> if (lang == "tr") "Kritik" else "Kritisch"
                                                    else -> row.status
                                                }}
                                            </td>
                                            <td>${row.reference}</td>
                                        </tr>
                                        """.trimIndent()
                                    }}
                                </tbody>
                            </table>
                            """.trimIndent()
                        } else {
                            "<p>${if (lang == "tr") "Bu bölümde veri bulunamadı." else "Keine Daten in diesem Abschnitt gefunden."}</p>"
                        }}
                        ${if (section.summary.isNotEmpty()) {
                            "<div style='margin-top: 15px; padding: 10px; background-color: #f9f9f9; border-radius: 5px;'><strong>${if (lang == "tr") "Özet" else "Zusammenfassung"}:</strong> ${section.summary}</div>"
                        } else ""}
                    </div>
                    """.trimIndent()
                }}
                
                <div class="footer">
                    <p>🚘 AR-OBD2 v2.2.0 • ${if (lang == "tr") "Profesyonel Araç Teşhis Sistemi" else "Professionelles Fahrzeugdiagnosesystem"}</p>
                    <p>${if (lang == "tr") "Bu rapor sadece referans amaçlıdır. Kesin teşhis için yetkili servise başvurunuz." else "Dieser Bericht dient nur zu Referenzzwecken. Für eine genaue Diagnose wenden Sie sich bitte an eine autorisierte Werkstatt."}</p>
                    <p>© ${Calendar.getInstance().get(Calendar.YEAR)} rcvs38/ar-obd2</p>
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    /**
     * CSV raporu oluşturur (Excel uyumlu)
     */
    fun generateCsv(data: ReportData): String {
        val lang = if (Lang.isDE) "de" else "tr"
        val delimiter = ";"
        val lineBreak = "\n"
        
        val csvLines = mutableListOf<String>()
        
        // UTF-8 BOM
        csvLines.add("\uFEFF")
        
        // Başlık
        csvLines.add("\"AR-OBD2 Rapor: ${data.title}\"")
        csvLines.add("\"${if (lang == "tr") "Rapor Tarihi" else "Berichtsdatum"}: ${data.timestamp}\"")
        csvLines.add("\"${if (lang == "tr") "Araç" else "Fahrzeug"}: ${data.vehicle.brand} ${data.vehicle.model} (${data.vehicle.year})\"")
        csvLines.add("") // Boş satır
        
        // Her bölüm için
        data.sections.forEach { section ->
            csvLines.add("\"${section.title}\"")
            csvLines.add("\"${if (lang == "tr") "Parametre" else "Parameter"}${delimiter}${if (lang == "tr") "Değer" else "Wert"}${delimiter}${if (lang == "tr") "Birim" else "Einheit"}${delimiter}${if (lang == "tr") "Durum" else "Status"}${delimiter}${if (lang == "tr") "Referans" else "Referenz"}\"")
            
            section.rows.forEach { row ->
                csvLines.add("\"${row.parameter}\"$delimiter\"${row.value}\"$delimiter\"${row.unit}\"$delimiter\"${row.status}\"$delimiter\"${row.reference}\"")
            }
            
            csvLines.add("") // Boş satır
        }
        
        // Özet
        csvLines.add("\"${if (lang == "tr") "Rapor Tamamlandı" else "Bericht abgeschlossen"}\"")
        csvLines.add("\"${if (lang == "tr") "Toplam Bölüm" else "Gesamtabschnitte"}: ${data.sections.size}\"")
        csvLines.add("\"${if (lang == "tr") "Toplam Parametre" else "Gesamtparameter"}: ${data.sections.sumOf { it.rows.size }}\"")
        
        return csvLines.joinToString(lineBreak)
    }

    /**
     * TXT raporu oluşturur
     */
    fun generateTxt(data: ReportData): String {
        val lang = if (Lang.isDE) "de" else "tr"
        
        val lines = mutableListOf<String>()
        
        lines.add("=".repeat(60))
        lines.add("AR-OBD2 v2.2.0 - ${data.title}")
        lines.add("=".repeat(60))
        lines.add("${if (lang == "tr") "Rapor Tarihi" else "Berichtsdatum"}: ${data.timestamp}")
        lines.add("${if (lang == "tr") "Araç" else "Fahrzeug"}: ${data.vehicle.brand} ${data.vehicle.model}")
        lines.add("${if (lang == "tr") "Yıl" else "Baujahr"}: ${data.vehicle.year} | Motor: ${data.vehicle.engine}")
        lines.add("HSN/TSN: ${data.vehicle.hsnTsn}")
        lines.add("-".repeat(60))
        
        data.sections.forEachIndexed { index, section ->
            lines.add("")
            lines.add("${index + 1}. ${section.title}")
            lines.add("-".repeat(40))
            
            if (section.rows.isEmpty()) {
                lines.add("  ${if (lang == "tr") "Veri bulunamadı" else "Keine Daten gefunden"}")
            } else {
                section.rows.forEach { row ->
                    val statusSymbol = when (row.status) {
                        "normal" -> "✓"
                        "warning" -> "⚠"
                        "critical" -> "✗"
                        else -> "•"
                    }
                    lines.add("  $statusSymbol ${row.parameter}: ${row.value} ${row.unit}")
                    if (row.reference.isNotEmpty()) {
                        lines.add("    ${if (lang == "tr") "Referans" else "Referenz"}: ${row.reference}")
                    }
                }
            }
            
            if (section.summary.isNotEmpty()) {
                lines.add("")
                lines.add("  ${if (lang == "tr") "Özet" else "Zusammenfassung"}: ${section.summary}")
            }
        }
        
        lines.add("")
        lines.add("=".repeat(60))
        lines.add("${if (lang == "tr") "Rapor tamamlandı" else "Bericht abgeschlossen"}")
        lines.add("${if (lang == "tr") "Toplam" else "Gesamt"}: ${data.sections.size} ${if (lang == "tr") "bölüm" else "Abschnitte"}, ${data.sections.sumOf { it.rows.size }} ${if (lang == "tr") "parametre" else "Parameter"}")
        lines.add("=".repeat(60))
        
        return lines.joinToString("\n")
    }

    /**
     * Örnek rapor verisi oluştur (demo amaçlı)
     */
    fun createSampleReport(): ReportData {
        val vehicle = Prefs.selectedVehicle
        
        return ReportData(
            title = if (Lang.isDE) "Live-Fahr-Cockpit Diagnose" else "Canlı Sürüş Kokpiti Teşhisi",
            vehicle = vehicle,
            sections = listOf(
                ReportSection(
                    title = if (Lang.isDE) "Motorparameter" else "Motor Parametreleri",
                    rows = listOf(
                        ReportRow("Motor Devri", "850", "RPM", "normal", "600-900 RPM"),
                        ReportRow("Soğutma Sıcaklığı", "88", "°C", "normal", "80-100°C"),
                        ReportRow("Yakıt Seviyesi", "55", "%", "normal", "0-100%"),
                        ReportRow("Batarya Gerilimi", "12.6", "V", "warning", "12.4-14.4V"),
                        ReportRow("Yakıt Tüketimi", "5.8", "L/100km", "normal", "4.5-7.0 L/100km")
                    ),
                    summary = if (Lang.isDE) "Motorparameter im Normalbereich" else "Motor parametreleri normal aralıkta"
                ),
                ReportSection(
                    title = if (Lang.isDE) "Aktive Fehlercodes" else "Aktif Arıza Kodları",
                    rows = listOf(
                        ReportRow("P0123", "Gaz Kelebeği Pozisyon Sensörü", "", "critical", "DTC Aktif"),
                        ReportRow("U0100", "ECM/PCM İletişim Kaybı", "", "warning", "DTC Beklemede")
                    ),
                    summary = if (Lang.isDE) "2 Fehlercodes gefunden, 1 aktiv" else "2 arıza kodu bulundu, 1 aktif"
                ),
                ReportSection(
                    title = if (Lang.isDE) "Sensoren und Aktuatoren" else "Sensörler ve Aktüatörler",
                    rows = listOf(
                        ReportRow("MAP Sensörü", "101", "kPa", "normal", "80-110 kPa"),
                        ReportRow("MAF Sensörü", "12.5", "g/s", "normal", "8-20 g/s"),
                        ReportRow("EGR Açıklığı", "45", "%", "normal", "0-100%"),
                        ReportRow("DPF Basınç Farkı", "12", "mbar", "normal", "0-25 mbar")
                    ),
                    summary = if (Lang.isDE) "Alle Sensoren funktionieren normal" else "Tüm sensörler normal çalışıyor"
                )
            )
        )
    }
}