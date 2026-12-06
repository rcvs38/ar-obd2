"""
cx5_raw_hex_analyzer.py
AR-OBD2 — Mazda CX-5 2.2D (SH-VPTS) ham hex / OBD2 yanıt çözümleyici kütüphanesi.
ELM327 satırlarını, 22 2B01 gibi UDS yanıtlarını ve 7F 22 31 gibi hata yanıtlarını
ayrıştırır. Windows (PySide6) ve Android'de aynı formüllerle kullanılır.
"""

from __future__ import annotations

import math
import re

# --------------------------------------------------------------------------
# Ham ELM yanıtından veri baytlarını çıkarır
# --------------------------------------------------------------------------
def strip_elm_artifacts(raw: str) -> list[str]:
    """
    'SEARCHING...', 'ATZ', 'OK', '>' gibi ELM yanıtı gürültüsünü temizler.
    Örnek: '7E8 04 41 0C 1F 40'  ->  ['7E8','04','41','0C','1F','40']
    """
    raw = raw.replace(r"\r", " ").replace("\r", " ").replace("\n", " ")
    tokens = re.findall(r"[0-9A-Fa-f]{2}", raw)
    return tokens


def is_negative_response(tokens: list[str]) -> bool:
    """UDS negatif yanıt: ilk bayt 7F ise."""
    return len(tokens) >= 2 and tokens[0].upper() == "7F"


def neg_response_sid(tokens: list[str]) -> str:
    """Negatif yanıtın hangi SID'e (22/31/10...) karşılık geldiğini döndürür."""
    return tokens[1].upper() if len(tokens) > 1 else "??"


def is_supported_pid(tokens: list[str]) -> bool:
    """'7F 22 31 12' gibi PID desteklenmiyor yanıtını yakalar."""
    if not is_negative_response(tokens):
        return True
    # 7F <SID> 12 => service not supported, 31 => requestOutOfRange
    return neg_response_sid(tokens) not in ("22", "31")


# --------------------------------------------------------------------------
# FORMÜL MOTORU — veritabanındaki 'formula' alanını A,B,C,D üzerinden hesaplar
# --------------------------------------------------------------------------
def evaluate_formula(formula: str, a: int, b: int = 0, c: int = 0, d: int = 0) -> float:
    """
    Güvenli matematiksel değerlendirici. Sadece A,B,C,D ve aritmetik işleçlere izin verir.
    formül örnekleri:
      (A*100)/255            (ENGINE_LOAD)
      ((A*256)+B)/4          (RPM)
      ((((A*256)+B)-32768)/100  (BATT_CURR)
    """
    f = formula.strip()
    ns = {"A": float(a), "B": float(b), "C": float(c), "D": float(d),
          "math": math, "sqrt": math.sqrt, "abs": abs}
    # Sadece güvenli karakterlerin olduğunu doğrula
    if not re.fullmatch(r"[0-9A-D+\-*/%.() ]+", f.upper()):
        raise ValueError(f"Güvenli olmayan formül: {formula}")
    # "A256" gibi çarpım işareti eksik kısaltmaları A*256'ya çevir (yalnız A-D harfleri)
    f_norm = re.sub(r"([A-D])(\d{2,3})\b", r"\1*\2", f.upper())
    f_norm = f_norm.replace("*256*", "*256*")  # dokunulmaz
    return float(eval(f_norm, {"__builtins__": {}}, ns))  # noqa: S307


# --------------------------------------------------------------------------
# 22 / 2B gibi UDS yanıtlarından veri baytlarını topla
# --------------------------------------------------------------------------
def extract_data_bytes(tokens: list[str]) -> list[int]:
    """
    '7E8 06 62 03 80 01 0A' benzeri yanıttan PID veri baytlarını çıkarır.
    UDS service 62 (ReadDataByIdentifier) yanıtında: token[3..] data'dır.
    Mode 01, service 41 yanıtlarında da aynı mantık geçerlidir.
    """
    # tokens: [header, len, service, pidHi, pidLo, data...]
    if len(tokens) < 4:
        return []
    # service 62 = 0x62 pozitif UDS veri yanıtı; 41/42 = OBD pozitif
    svc = tokens[2].upper()
    if svc == "62":
        # UDS ReadDataByIdentifier: [7E8, len, 62, pidHi, pidLo, data...]
        return [int(t, 16) for t in tokens[5:]]
    if svc in ("41", "42", "43", "47"):
        # OBD: [7E8, len, 41, pid, data...]
        return [int(t, 16) for t in tokens[4:]]
    return [int(t, 16) for t in tokens[3:]]


def hex_frame_for(mode: str, pid: str, header: str = "7E0") -> tuple[str, int]:
    """PID için gönderilecek ELM komutunu ve beklenen hata yanıtı türünü üretir."""
    if mode == "01":
        return f"010{pid}" if len(pid) == 1 else f"01 {pid}", 4
    if mode == "22":
        return f"22 {pid[:2]} {pid[2:]}", 4
    if mode == "03":
        return "03", 1
    if mode == "07":
        return "07", 1
    return f"{mode} {pid}", 4


def gear_to_label(raw: int) -> str:
    """GEAR_POS ham değerini P/R/N/D1..D6 etiketine çevirir."""
    mapping = {
        0: "P", 1: "P", 2: "R", 3: "N", 4: "D1", 5: "D2",
        6: "D3", 7: "D4", 8: "D5", 9: "D6", 10: "D",
    }
    return mapping.get(raw, f"G{raw}")


def batt_soh_percent(batt_days: float) -> float:
    """EFB akü kalan sağlığı: 1825 gün (5 yıl) baz alınır."""
    efb_life = 1825.0
    soh = max(0.0, min(100.0, 100.0 - (batt_days / efb_life) * 100.0))
    return round(soh, 1)


def batt_remaining_months(soh_percent: float) -> float:
    """SOH'e göre kalan tahmini ay."""
    return round((soh_percent / 100.0) * (1825.0 / 30.0), 1)


def range_km(fuel_liters_left: float, l_per_100: float) -> float:
    """Kalan yakıtla menzil. Tüketim 0 ise 0 döner."""
    if l_per_100 <= 0.05:
        return 0.0
    return round((fuel_liters_left / l_per_100) * 100.0, 0)


def instant_l_per_100(maf_g_s: float, speed_kmh: float,
                      afr_diesel: float, diesel_density_g_l: float = 835.0,
                      engine_load: float = 0.45) -> float:
    """
    Dizel anlık yakıt:
      L/h  = (MAF * 3600) / (AFR_dizel * 835)
      L/100km = (L/h / hız) * 100   (hız > 0 iken)
    MAF yoksa motor yükü + hacim üzerinden kaba tahmin yapılır.
    """
    maf = max(maf_g_s, 0.0)
    if maf < 1e-6:
        maf = 2.5 + engine_load * 28.0  # yaklaşık MAF tahmini
    lph = (maf * 3600.0) / (afr_diesel * diesel_density_g_l)
    if speed_kmh > 2.0:
        return round((lph / speed_kmh) * 100.0, 2)
    return 0.0  # rölanti: L/saat olarak gösterilir


def l_per_hour(maf_g_s: float, afr_diesel: float, diesel_density_g_l: float = 835.0) -> float:
    maf = max(maf_g_s, 0.0)
    return round((maf * 3600.0) / (afr_diesel * diesel_density_g_l), 3)


def batt_power_watt(volt: float, amp: float) -> float:
    """P = V * A : + şarj (yeşil), - deşarj (kırmızı)."""
    return round(volt * amp, 1)


class HexAnalyzer:
    """Tek seferde bir PID yanıt setini çözer ve değer + birim döndürür."""

    def __init__(self, formula: str, unit: str, alt_formula: str | None = None):
        self.formula = formula
        self.unit = unit
        self.alt_formula = alt_formula

    def solve(self, raw: str, fallback_ok: bool = True) -> dict:
        tokens = strip_elm_artifacts(raw)
        if not tokens:
            return {"ok": False, "value": None, "unit": self.unit, "neg": False}

        if is_negative_response(tokens):
            # 7F 22 31 => PID desteklenmiyor; alt formül varsa çağıran taraf tekrar dener
            if self.alt_formula and fallback_ok:
                return {"ok": False, "neg": True, "sid": neg_response_sid(tokens),
                        "value": None, "unit": self.unit, "use_alt": True}
            return {"ok": False, "neg": True, "sid": neg_response_sid(tokens),
                    "value": None, "unit": self.unit}

        data = extract_data_bytes(tokens)
        if len(data) < 1:
            return {"ok": False, "value": None, "unit": self.unit, "neg": False}

        a = data[0] if len(data) > 0 else 0
        b = data[1] if len(data) > 1 else 0
        c = data[2] if len(data) > 2 else 0
        d = data[3] if len(data) > 3 else 0

        try:
            value = evaluate_formula(self.formula, a, b, c, d)
            return {"ok": True, "value": round(value, 4), "unit": self.unit,
                    "bytes": data, "neg": False}
        except Exception:
            return {"ok": False, "value": None, "unit": self.unit, "neg": False}


# --------------------------------------------------------------------------
# Hızlı test
# --------------------------------------------------------------------------
if __name__ == "__main__":
    # RPM testi: 010C yanıtı 7E8 04 41 0C 1F 40  -> ((31*256)+64)/4 = 2000 rpm
    rpm = HexAnalyzer("((A*256)+B)/4", "rpm")
    r = rpm.solve("7E8 04 41 0C 1F 40")
    print("RPM:", r)  # beklenen: 2000 rpm
