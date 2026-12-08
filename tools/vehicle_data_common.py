# -*- coding: utf-8 -*-
"""Ortak yardımcılar ve motor paketleri (AR-OBD2 araç kataloğu)."""

from __future__ import annotations


def E(name: str, fuel: str, hp: int, tank: float = 55.0) -> dict:
    return {"name": name, "fuel": fuel, "hp": hp, "tank": tank}


def M(name: str, chassis: str, y0: int, y1: int, engines: list,
      body: str = "", hsn: str = "") -> dict:
    return {"name": name, "chassis": chassis, "y0": y0, "y1": y1,
            "engines": engines, "body": body, "hsn": hsn}


# --- Benzinli / dizel / hibrit / elektrik paketleri -------------------------
B_SMALL = [E("1.0 MPI", "Benzin", 75, 40), E("1.2", "Benzin", 90, 45),
           E("1.4", "Benzin", 100, 45), E("1.6", "Benzin", 115, 50)]
B_COMP = [E("1.2 TSI", "Benzin", 110, 50), E("1.4 TSI", "Benzin", 150, 50),
          E("1.5 TSI", "Benzin", 150, 50), E("1.8 TSI", "Benzin", 180, 55)]
B_MID = [E("1.5 TSI", "Benzin", 150, 60), E("1.8 TSI", "Benzin", 180, 60),
         E("2.0 TSI", "Benzin", 220, 60), E("2.0 TFSI", "Benzin", 252, 60)]
B_LUX = [E("2.0 TFSI", "Benzin", 265, 75), E("3.0 V6 TFSI", "Benzin", 340, 80),
         E("4.0 V8 TFSI", "Benzin", 450, 90)]
D_SMALL = [E("1.5 dCi", "Dizel", 95, 45), E("1.6 TDI", "Dizel", 105, 50),
           E("1.6 HDi", "Dizel", 92, 50), E("1.6 CDTI", "Dizel", 110, 50)]
D_COMP = [E("1.6 TDI", "Dizel", 115, 55), E("2.0 TDI", "Dizel", 150, 55),
          E("2.0 TDCi", "Dizel", 150, 55), E("2.0 dCi", "Dizel", 150, 55)]
D_MID = [E("2.0 TDI", "Dizel", 150, 65), E("2.0 TDI", "Dizel", 190, 65),
         E("2.0 TDCi", "Dizel", 180, 65), E("2.0 dCi", "Dizel", 175, 65)]
D_LUX = [E("3.0 V6 TDI", "Dizel", 286, 80), E("3.0 d", "Dizel", 300, 80),
         E("4.0 V8 TDI", "Dizel", 420, 90)]
HYB = [E("1.4 Hybrid", "Hibrit", 122, 45), E("1.8 Hybrid", "Hibrit", 140, 50),
       E("2.0 Hybrid", "Hibrit", 190, 55), E("2.5 Hybrid", "Hibrit", 218, 60)]
PHEV = [E("1.4 PHEV", "Hibrit", 218, 45), E("2.0 PHEV", "Hibrit", 252, 55)]
EV = [E("EV 150 kW", "Elektrik", 204, 0), E("EV 170 kW", "Elektrik", 231, 0),
      E("EV 210 kW", "Elektrik", 286, 0)]
LPG = [E("1.4 LPG", "LPG", 120, 45), E("1.6 LPG", "LPG", 132, 50)]
