"""
AR-OBD2 Windows — Evrensel Rapor & Paylaşım Motoru
PDF, HTML, CSV ve TXT formatlarında raporlar oluşturur.
"""

import json
import csv
import os
import sys
from datetime import datetime
from pathlib import Path
from dataclasses import dataclass, field
from typing import List, Dict, Any, Optional
import webbrowser
import subprocess

# PDF oluşturmak için reportlab (opsiyonel)
try:
    from reportlab.lib import colors
    from reportlab.lib.pagesizes import A4, letter
    from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
    from reportlab.lib.units import mm, inch
    from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, Image
    from reportlab.pdfgen import canvas
    HAS_REPORTLAB = True
except ImportError:
    HAS_REPORTLAB = False
    print("⚠️ ReportLab yüklü değil. PDF raporları oluşturulamayacak.")
    print("   Yüklemek için: pip install reportlab")


@dataclass
class ReportRow:
    parameter: str
    value: str
    unit: str = ""
    status: str = "normal"  # normal, warning, critical
    reference: str = ""

@dataclass
class ReportSection:
    title: str
    rows: List[ReportRow]
    summary: str = ""

@dataclass
class ReportData:
    title: str
    vehicle: Dict[str, Any]
    sections: List[ReportSection]
    timestamp: str = datetime.now().strftime("%d.%m.%Y %H:%M")


class ReportGenerator:
    """AR-OBD2 Windows rapor oluşturucu"""
    
    def __init__(self, lang="tr"):
        self.lang = lang
        self.styles = getSampleStyleSheet() if HAS_REPORTLAB else None
        
    def generate_pdf(self, data: ReportData, output_path: str) -> bool:
        """PDF raporu oluşturur"""
        if not HAS_REPORTLAB:
            print("❌ ReportLab gerekli. PDF oluşturulamıyor.")
            return False
            
        try:
            doc = SimpleDocTemplate(
                output_path,
                pagesize=A4,
                rightMargin=20*mm,
                leftMargin=20*mm,
                topMargin=20*mm,
                bottomMargin=20*mm
            )
            
            story = []
            
            # Başlık
            title_style = ParagraphStyle(
                'CustomTitle',
                parent=self.styles['Heading1'],
                fontSize=18,
                spaceAfter=6,
                textColor=colors.HexColor('#0288d1'),
                alignment=1  # center
            )
            story.append(Paragraph(f"🚘 AR-OBD2 v2.2.0", title_style))
            story.append(Paragraph(f"{data.title}", title_style))
            story.append(Spacer(1, 12))
            
            # Tarih ve araç bilgisi
            story.append(Paragraph(f"<b>{self._tr('Rapor Tarihi', 'Berichtsdatum')}:</b> {data.timestamp}", self.styles["Normal"]))
            story.append(Paragraph(f"<b>{self._tr('Araç', 'Fahrzeug')}:</b> {data.vehicle.get('brand', '')} {data.vehicle.get('model', '')}", self.styles["Normal"]))
            story.append(Paragraph(f"<b>{self._tr('Yıl', 'Baujahr')}:</b> {data.vehicle.get('year', '')} | <b>{self._tr('Motor', 'Motor')}:</b> {data.vehicle.get('engine', '')}", self.styles["Normal"]))
            story.append(Spacer(1, 20))
            
            # Her bölüm
            for section in data.sections:
                # Bölüm başlığı
                section_style = ParagraphStyle(
                    'SectionTitle',
                    parent=self.styles['Heading2'],
                    fontSize=14,
                    spaceAfter=8,
                    textColor=colors.HexColor('#00bcd4'),
                    underline=True
                )
                story.append(Paragraph(section.title, section_style))
                
                # Tablo oluştur
                if section.rows:
                    table_data = []
                    # Başlık satırı
                    table_data.append([
                        self._tr("Parametre", "Parameter"),
                        self._tr("Değer", "Wert"),
                        self._tr("Birim", "Einheit"),
                        self._tr("Durum", "Status"),
                        self._tr("Referans", "Referenz")
                    ])
                    
                    # Veri satırları
                    for row in section.rows:
                        status_text = {
                            "normal": self._tr("Normal", "Normal"),
                            "warning": self._tr("Uyarı", "Warnung"),
                            "critical": self._tr("Kritik", "Kritisch")
                        }.get(row.status, row.status)
                        
                        table_data.append([
                            row.parameter,
                            row.value,
                            row.unit,
                            status_text,
                            row.reference
                        ])
                    
                    # Tablo stili
                    table = Table(table_data, colWidths=[80*mm, 30*mm, 20*mm, 30*mm, 50*mm])
                    table.setStyle(TableStyle([
                        ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#f2f2f2')),
                        ('TEXTCOLOR', (0, 0), (-1, 0), colors.HexColor('#555555')),
                        ('ALIGN', (0, 0), (-1, -1), 'LEFT'),
                        ('FONTNAME', (0, 0), (-1, 0), 'Helvetica-Bold'),
                        ('FONTSIZE', (0, 0), (-1, 0), 10),
                        ('BOTTOMPADDING', (0, 0), (-1, 0), 12),
                        ('BACKGROUND', (0, 1), (-1, -1), colors.white),
                        ('GRID', (0, 0), (-1, -1), 0.5, colors.grey),
                        ('FONTSIZE', (0, 1), (-1, -1), 9),
                        ('TOPPADDING', (0, 1), (-1, -1), 4),
                        ('BOTTOMPADDING', (0, 1), (-1, -1), 4),
                    ]))
                    
                    story.append(table)
                    story.append(Spacer(1, 10))
                
                # Özet
                if section.summary:
                    story.append(Paragraph(f"<b>{self._tr('Özet', 'Zusammenfassung')}:</b> {section.summary}", self.styles["Normal"]))
                    story.append(Spacer(1, 15))
            
            # Alt bilgi
            story.append(Spacer(1, 20))
            story.append(Paragraph(f"🚘 AR-OBD2 v2.2.0 • {self._tr('Profesyonel Araç Teşhis Sistemi', 'Professionelles Fahrzeugdiagnosesystem')}", self.styles["Normal"]))
            story.append(Paragraph(self._tr("Bu rapor sadece referans amaçlıdır. Kesin teşhis için yetkili servise başvurunuz.", 
                                          "Dieser Bericht dient nur zu Referenzzwecken. Für eine genaue Diagnose wenden Sie sich bitte an eine autorisierte Werkstatt."), 
                                self.styles["Normal"]))
            story.append(Paragraph(f"© {datetime.now().year} rcvs38/ar-obd2", self.styles["Normal"]))
            
            # PDF oluştur
            doc.build(story)
            print(f"✅ PDF raporu oluşturuldu: {output_path}")
            return True
            
        except Exception as e:
            print(f"❌ PDF oluşturma hatası: {e}")
            return False
    
    def generate_html(self, data: ReportData, output_path: str) -> bool:
        """HTML raporu oluşturur"""
        try:
            html_content = self._create_html_content(data)
            
            with open(output_path, 'w', encoding='utf-8') as f:
                f.write(html_content)
            
            print(f"✅ HTML raporu oluşturuldu: {output_path}")
            return True
            
        except Exception as e:
            print(f"❌ HTML oluşturma hatası: {e}")
            return False
    
    def generate_csv(self, data: ReportData, output_path: str) -> bool:
        """CSV raporu oluşturur (Excel uyumlu)"""
        try:
            with open(output_path, 'w', newline='', encoding='utf-8-sig') as f:
                writer = csv.writer(f, delimiter=';', quoting=csv.QUOTE_ALL)
                
                # Başlık
                writer.writerow([f"AR-OBD2 Rapor: {data.title}"])
                writer.writerow([f"{self._tr('Rapor Tarihi', 'Berichtsdatum')}: {data.timestamp}"])
                writer.writerow([f"{self._tr('Araç', 'Fahrzeug')}: {data.vehicle.get('brand', '')} {data.vehicle.get('model', '')} ({data.vehicle.get('year', '')})"])
                writer.writerow([])
                
                # Her bölüm
                for section in data.sections:
                    writer.writerow([section.title])
                    writer.writerow([
                        self._tr("Parametre", "Parameter"),
                        self._tr("Değer", "Wert"),
                        self._tr("Birim", "Einheit"),
                        self._tr("Durum", "Status"),
                        self._tr("Referans", "Referenz")
                    ])
                    
                    for row in section.rows:
                        writer.writerow([row.parameter, row.value, row.unit, row.status, row.reference])
                    
                    writer.writerow([])
                
                # Özet
                writer.writerow([self._tr("Rapor Tamamlandı", "Bericht abgeschlossen")])
                writer.writerow([f"{self._tr('Toplam Bölüm', 'Gesamtabschnitte')}: {len(data.sections)}"])
                writer.writerow([f"{self._tr('Toplam Parametre', 'Gesamtparameter')}: {sum(len(s.rows) for s in data.sections)}"])
            
            print(f"✅ CSV raporu oluşturuldu: {output_path}")
            return True
            
        except Exception as e:
            print(f"❌ CSV oluşturma hatası: {e}")
            return False
    
    def generate_txt(self, data: ReportData, output_path: str) -> bool:
        """TXT raporu oluşturur"""
        try:
            lines = []
            lines.append("=" * 60)
            lines.append(f"AR-OBD2 v2.2.0 - {data.title}")
            lines.append("=" * 60)
            lines.append(f"{self._tr('Rapor Tarihi', 'Berichtsdatum')}: {data.timestamp}")
            lines.append(f"{self._tr('Araç', 'Fahrzeug')}: {data.vehicle.get('brand', '')} {data.vehicle.get('model', '')}")
            lines.append(f"{self._tr('Yıl', 'Baujahr')}: {data.vehicle.get('year', '')} | {self._tr('Motor', 'Motor')}: {data.vehicle.get('engine', '')}")
            lines.append("-" * 60)
            
            for i, section in enumerate(data.sections):
                lines.append("")
                lines.append(f"{i+1}. {section.title}")
                lines.append("-" * 40)
                
                if not section.rows:
                    lines.append(f"  {self._tr('Veri bulunamadı', 'Keine Daten gefunden')}")
                else:
                    for row in section.rows:
                        status_symbol = {
                            "normal": "✓",
                            "warning": "⚠",
                            "critical": "✗"
                        }.get(row.status, "•")
                        lines.append(f"  {status_symbol} {row.parameter}: {row.value} {row.unit}")
                        if row.reference:
                            lines.append(f"    {self._tr('Referans', 'Referenz')}: {row.reference}")
                
                if section.summary:
                    lines.append("")
                    lines.append(f"  {self._tr('Özet', 'Zusammenfassung')}: {section.summary}")
            
            lines.append("")
            lines.append("=" * 60)
            lines.append(self._tr("Rapor tamamlandı", "Bericht abgeschlossen"))
            lines.append(f"{self._tr('Toplam', 'Gesamt')}: {len(data.sections)} {self._tr('bölüm', 'Abschnitte')}, {sum(len(s.rows) for s in data.sections)} {self._tr('parametre', 'Parameter')}")
            lines.append("=" * 60)
            
            with open(output_path, 'w', encoding='utf-8') as f:
                f.write("\n".join(lines))
            
            print(f"✅ TXT raporu oluşturuldu: {output_path}")
            return True
            
        except Exception as e:
            print(f"❌ TXT oluşturma hatası: {e}")
            return False
    
    def open_file(self, file_path: str):
        """Oluşturulan dosyayı aç"""
        if sys.platform == "win32":
            os.startfile(file_path)
        else:
            webbrowser.open(f"file://{file_path}")
    
    def _create_html_content(self, data: ReportData) -> str:
        """HTML içeriği oluştur"""
        return f"""
        <!DOCTYPE html>
        <html lang="{self.lang}">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>AR-OBD2 Rapor: {data.title}</title>
            <style>
                body {{
                    font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                    margin: 20px;
                    background-color: #f5f5f5;
                    color: #333;
                }}
                .header {{
                    background: linear-gradient(135deg, #00bcd4, #0288d1);
                    color: white;
                    padding: 20px;
                    border-radius: 10px;
                    margin-bottom: 20px;
                    text-align: center;
                }}
                .logo {{
                    font-size: 24px;
                    font-weight: bold;
                    margin-bottom: 10px;
                }}
                .vehicle-info {{
                    background-color: white;
                    padding: 15px;
                    border-radius: 8px;
                    margin-bottom: 20px;
                    box-shadow: 0 2px 4px rgba(0,0,0,0.1);
                }}
                .section {{
                    background-color: white;
                    padding: 15px;
                    border-radius: 8px;
                    margin-bottom: 20px;
                    box-shadow: 0 2px 4px rgba(0,0,0,0.1);
                }}
                .section-title {{
                    color: #0288d1;
                    border-bottom: 2px solid #00bcd4;
                    padding-bottom: 8px;
                    margin-bottom: 15px;
                    font-size: 18px;
                    font-weight: bold;
                }}
                table {{
                    width: 100%;
                    border-collapse: collapse;
                    margin-top: 10px;
                }}
                th, td {{
                    padding: 12px;
                    text-align: left;
                    border-bottom: 1px solid #ddd;
                }}
                th {{
                    background-color: #f2f2f2;
                    color: #555;
                }}
                .status-normal {{ color: #4CAF50; }}
                .status-warning {{ color: #FF9800; }}
                .status-critical {{ color: #F44336; font-weight: bold; }}
                .footer {{
                    text-align: center;
                    margin-top: 30px;
                    color: #666;
                    font-size: 12px;
                    padding-top: 20px;
                    border-top: 1px solid #ddd;
                }}
                @media print {{
                    body {{ margin: 0; background: white; }}
                    .section {{ break-inside: avoid; }}
                }}
            </style>
        </head>
        <body>
            <div class="header">
                <div class="logo">🚘 AR-OBD2 v2.2.0</div>
                <h1>{data.title}</h1>
                <p>{self._tr('Rapor Tarihi', 'Berichtsdatum')}: {data.timestamp}</p>
            </div>
            
            <div class="vehicle-info">
                <h2>{self._tr('Araç Bilgileri', 'Fahrzeuginformationen')}</h2>
                <p><strong>{self._tr('Marka', 'Marke')}:</strong> {data.vehicle.get('brand', '')}</p>
                <p><strong>{self._tr('Model', 'Modell')}:</strong> {data.vehicle.get('model', '')}</p>
                <p><strong>{self._tr('Yıl', 'Baujahr')}:</strong> {data.vehicle.get('year', '')}</p>
                <p><strong>{self._tr('Motor', 'Motor')}:</strong> {data.vehicle.get('engine', '')}</p>
            </div>
            
            {"".join(self._create_section_html(section) for section in data.sections)}
            
            <div class="footer">
                <p>🚘 AR-OBD2 v2.2.0 • {self._tr('Profesyonel Araç Teşhis Sistemi', 'Professionelles Fahrzeugdiagnosesystem')}</p>
                <p>{self._tr('Bu rapor sadece referans amaçlıdır. Kesin teşhis için yetkili servise başvurunuz.', 
                           'Dieser Bericht dient nur zu Referenzzwecken. Für eine genaue Diagnose wenden Sie sich bitte an eine autorisierte Werkstatt.')}</p>
                <p>© {datetime.now().year} rcvs38/ar-obd2</p>
            </div>
        </body>
        </html>
        """
    
    def _create_section_html(self, section: ReportSection) -> str:
        """Bölüm HTML'i oluştur"""
        if not section.rows:
            return f"""
            <div class="section">
                <div class="section-title">{section.title}</div>
                <p>{self._tr('Veri bulunamadı.', 'Keine Daten gefunden.')}</p>
            </div>
            """
        
        rows_html = "\n".join(
            f"""
            <tr>
                <td>{row.parameter}</td>
                <td>{row.value} {row.unit}</td>
                <td class="status-{row.status}">
                    {{
                        "normal": self._tr("Normal", "Normal"),
                        "warning": self._tr("Uyarı", "Warnung"),
                        "critical": self._tr("Kritik", "Kritisch")
                    }}.get(row.status, row.status)
                </td>
                <td>{row.reference}</td>
            </tr>
            """ for row in section.rows
        )
        
        summary_html = f"<div style='margin-top: 15px; padding: 10px; background-color: #f9f9f9; border-radius: 5px;'><strong>{self._tr('Özet', 'Zusammenfassung')}:</strong> {section.summary}</div>" if section.summary else ""
        
        return f"""
        <div class="section">
            <div class="section-title">{section.title}</div>
            <table>
                <thead>
                    <tr>
                        <th>{self._tr('Parametre', 'Parameter')}</th>
                        <th>{self._tr('Değer', 'Wert')}</th>
                        <th>{self._tr('Durum', 'Status')}</th>
                        <th>{self._tr('Referans', 'Referenz')}</th>
                    </tr>
                </thead>
                <tbody>
                    {rows_html}
                </tbody>
            </table>
            {summary_html}
        </div>
        """
    
    def _tr(self, tr_text: str, de_text: str) -> str:
        """Çeviri metni döndür"""
        return tr_text if self.lang == "tr" else de_text


# Örnek kullanım
if __name__ == "__main__":
    # Örnek veri
    vehicle_data = {
        "brand": "Mazda",
        "model": "CX-5 (KE Facelift)",
        "year": "11.2015",
        "engine": "2.2 SKYACTIV-D 175 AWD (SH-VPTS)",
        "hsn_tsn": "7118/AFE"
    }
    
    report_data = ReportData(
        title="Canlı Sürüş Kokpiti Teşhisi",
        vehicle=vehicle_data,
        sections=[
            ReportSection(
                title="Motor Parametreleri",
                rows=[
                    ReportRow("Motor Devri", "850", "RPM", "normal", "600-900 RPM"),
                    ReportRow("Soğutma Sıcaklığı", "88", "°C", "normal", "80-100°C"),
                    ReportRow("Batarya Gerilimi", "12.6", "V", "warning", "12.4-14.4V"),
                ],
                summary="Motor parametreleri normal aralıkta"
            ),
            ReportSection(
                title="Aktif Arıza Kodları",
                rows=[
                    ReportRow("P0123", "Gaz Kelebeği Pozisyon Sensörü", "", "critical", "DTC Aktif"),
                ],
                summary="1 aktif arıza kodu bulundu"
            )
        ]
    )
    
    # Rapor oluşturucu
    generator = ReportGenerator(lang="tr")
    
    # PDF oluştur (reportlab yüklüyse)
    if HAS_REPORTLAB:
        generator.generate_pdf(report_data, "test_report.pdf")
    
    # HTML oluştur
    generator.generate_html(report_data, "test_report.html")
    
    # CSV oluştur
    generator.generate_csv(report_data, "test_report.csv")
    
    # TXT oluştur
    generator.generate_txt(report_data, "test_report.txt")
    
    print("🎉 Örnek raporlar oluşturuldu!")