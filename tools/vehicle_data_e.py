# -*- coding: utf-8 -*-
"""Hyundai, Kia, Volvo, Polestar, Tesla, BYD, MG, Chery, Togg, SsangYong."""

from vehicle_data_common import E, M, B_SMALL, B_COMP, B_MID, D_SMALL, D_COMP, D_MID, HYB, PHEV, EV

GROUPS = []

# ============================ HYUNDAI =======================================
GROUPS.append(("Hyundai", "KMH", [
    M("Atos", "MX", 2000, 2004, [E("1.0", "Benzin", 54, 35), E("1.1", "Benzin", 59, 35)], "Hatchback"),
    M("Getz", "TB", 2002, 2011, [E("1.1", "Benzin", 67, 45), E("1.3", "Benzin", 82, 45), E("1.4", "Benzin", 97, 45), E("1.5 CRDi", "Dizel", 82, 45), E("1.6", "Benzin", 106, 45)], "Hatchback"),
    M("Accent", "LC", 2001, 2012, [E("1.3", "Benzin", 86, 45), E("1.5", "Benzin", 102, 45), E("1.5 CRDi", "Dizel", 110, 45)], "Sedan"),
    M("i10 I", "PA", 2008, 2013, [E("1.0", "Benzin", 69, 35), E("1.2", "Benzin", 78, 35), E("1.1 CRDi", "Dizel", 75, 35)], "Hatchback"),
    M("i10 II", "BA", 2013, 2019, [E("1.0", "Benzin", 66, 40), E("1.2", "Benzin", 87, 40)], "Hatchback"),
    M("i10 III", "AC3", 2019, 2026, [E("1.0", "Benzin", 67, 36), E("1.2", "Benzin", 84, 36)], "Hatchback"),
    M("i20 I", "PB", 2008, 2014, [E("1.2", "Benzin", 78, 45), E("1.4", "Benzin", 100, 45), E("1.4 CRDi", "Dizel", 90, 45), E("1.6 CRDi", "Dizel", 116, 45)], "Hatchback"),
    M("i20 II", "GB", 2014, 2020, [E("1.2", "Benzin", 84, 40), E("1.4", "Benzin", 100, 40), E("1.0 T-GDI", "Benzin", 100, 40), E("1.4 CRDi", "Dizel", 90, 40), E("1.6 CRDi", "Dizel", 136, 40)], "Hatchback"),
    M("i20 III", "BC3", 2020, 2026, [E("1.0", "Benzin", 100, 37), E("1.0 T-GDI", "Benzin", 100, 37), E("1.2", "Benzin", 84, 37), E("1.6 Hybrid", "Hibrit", 100, 37)], "Hatchback"),
    M("i30 I", "FD", 2007, 2012, [E("1.4", "Benzin", 109, 53), E("1.6", "Benzin", 122, 53), E("1.6 CRDi", "Dizel", 116, 53), E("2.0 CRDi", "Dizel", 140, 53)], "Hatchback"),
    M("i30 II", "GD", 2012, 2017, [E("1.4", "Benzin", 100, 53), E("1.6", "Benzin", 120, 53), E("1.6 GDI", "Benzin", 135, 53), E("1.4 CRDi", "Dizel", 90, 53), E("1.6 CRDi", "Dizel", 136, 53)], "Hatchback"),
    M("i30 III", "PD", 2017, 2026, [E("1.0 T-GDI", "Benzin", 120, 50), E("1.4 T-GDI", "Benzin", 140, 50), E("1.5 T-GDI", "Benzin", 160, 50), E("1.6 CRDi", "Dizel", 136, 50), E("1.5 MHEV", "Hibrit", 160, 50)], "Hatchback"),
    M("ix20", "JC", 2010, 2019, [E("1.4", "Benzin", 90, 48), E("1.6", "Benzin", 125, 48), E("1.4 CRDi", "Dizel", 90, 48), E("1.6 CRDi", "Dizel", 116, 48)], "MPV"),
    M("ix35", "LM", 2010, 2015, [E("1.6", "Benzin", 135, 58), E("2.0", "Benzin", 163, 58), E("1.7 CRDi", "Dizel", 116, 58), E("2.0 CRDi", "Dizel", 136, 58), E("2.0 CRDi 184", "Dizel", 184, 58)], "SUV"),
    M("Tucson I", "JM", 2004, 2010, [E("2.0", "Benzin", 141, 58), E("2.7 V6", "Benzin", 175, 58), E("2.0 CRDi", "Dizel", 113, 58), E("2.0 CRDi 140", "Dizel", 140, 58)], "SUV"),
    M("Tucson II", "LM", 2015, 2020, [E("1.6 GDI", "Benzin", 132, 62), E("1.6 T-GDI", "Benzin", 177, 62), E("1.7 CRDi", "Dizel", 116, 62), E("2.0 CRDi", "Dizel", 136, 62), E("1.6 CRDi 48V", "Hibrit", 136, 62)], "SUV"),
    M("Tucson III", "NX4", 2020, 2026, [E("1.6 T-GDI", "Benzin", 150, 54), E("1.6 T-GDI 180", "Benzin", 180, 54), E("1.6 CRDi", "Dizel", 136, 54), E("1.6 Hybrid", "Hibrit", 230, 52), E("1.6 PHEV", "Hibrit", 265, 52)], "SUV"),
    M("Santa Fe II", "CM", 2006, 2012, [E("2.4", "Benzin", 174, 75), E("2.2 CRDi", "Dizel", 150, 75), E("2.2 CRDi 197", "Dizel", 197, 75)], "SUV"),
    M("Santa Fe III", "DM", 2012, 2018, [E("2.4 GDI", "Benzin", 185, 71), E("2.2 CRDi", "Dizel", 197, 71), E("2.2 CRDi 200", "Dizel", 200, 71)], "SUV"),
    M("Santa Fe IV", "TM", 2018, 2024, [E("2.4 GDI", "Benzin", 185, 67), E("2.2 CRDi", "Dizel", 200, 67), E("1.6 Hybrid", "Hibrit", 230, 60), E("1.6 PHEV", "Hibrit", 265, 60)], "SUV"),
    M("Santa Fe V", "MX5", 2024, 2026, [E("1.6 Hybrid", "Hibrit", 230, 60), E("1.6 PHEV", "Hibrit", 253, 60), E("2.5 GDI", "Benzin", 194, 67)], "SUV"),
    M("Kona I", "OS", 2017, 2023, [E("1.0 T-GDI", "Benzin", 120, 50), E("1.6 T-GDI", "Benzin", 177, 50), E("1.6 CRDi", "Dizel", 136, 50), E("1.6 Hybrid", "Hibrit", 141, 38), E("Kona Electric 64 kWh", "Elektrik", 204, 0)], "SUV"),
    M("Kona II", "SX2", 2023, 2026, [E("1.0 T-GDI", "Benzin", 120, 47), E("1.6 T-GDI", "Benzin", 198, 47), E("1.6 Hybrid", "Hibrit", 141, 38), E("Kona Electric", "Elektrik", 218, 0)], "SUV"),
    M("Elantra", "XD", 2000, 2006, [E("1.6", "Benzin", 107, 55), E("2.0", "Benzin", 139, 55), E("2.0 CRDi", "Dizel", 113, 55)], "Sedan"),
    M("Elantra VI", "AD", 2016, 2020, [E("1.6 MPi", "Benzin", 128, 50), E("1.6 T-GDI", "Benzin", 204, 50), E("1.6 CRDi", "Dizel", 136, 50)], "Sedan"),
    M("Sonata", "NF", 2005, 2010, [E("2.0", "Benzin", 144, 70), E("2.4", "Benzin", 162, 70), E("2.0 CRDi", "Dizel", 140, 70)], "Sedan"),
    M("Ioniq", "AE", 2016, 2022, [E("1.6 Hybrid", "Hibrit", 141, 45), E("1.6 PHEV", "Hibrit", 141, 45), E("Ioniq Electric", "Elektrik", 136, 0)], "Hatchback"),
    M("Ioniq 5", "NE", 2021, 2026, [E("Ioniq 5 58 kWh", "Elektrik", 170, 0), E("Ioniq 5 77 kWh", "Elektrik", 229, 0), E("Ioniq 5 N", "Elektrik", 650, 0)], "SUV"),
    M("Ioniq 6", "CE", 2022, 2026, [E("Ioniq 6 RWD", "Elektrik", 229, 0), E("Ioniq 6 AWD", "Elektrik", 325, 0)], "Sedan"),
    M("Bayon", "BC3", 2021, 2026, [E("1.0 T-GDI", "Benzin", 100, 40), E("1.2 MPi", "Benzin", 84, 40), E("1.0 T-GDI MHEV", "Hibrit", 120, 40)], "SUV"),
]))

# ============================ KIA ===========================================
GROUPS.append(("Kia", "KNA", [
    M("Picanto I", "SA", 2004, 2011, [E("1.0", "Benzin", 61, 35), E("1.1", "Benzin", 65, 35), E("1.1 CRDi", "Dizel", 75, 35)], "Hatchback"),
    M("Picanto II", "TA", 2011, 2017, [E("1.0", "Benzin", 69, 35), E("1.2", "Benzin", 85, 35)], "Hatchback"),
    M("Picanto III", "JA", 2017, 2026, [E("1.0", "Benzin", 67, 35), E("1.2", "Benzin", 84, 35), E("1.0 T-GDI", "Benzin", 100, 35)], "Hatchback"),
    M("Rio II", "JB", 2005, 2011, [E("1.4", "Benzin", 97, 45), E("1.6", "Benzin", 112, 45), E("1.5 CRDi", "Dizel", 110, 45)], "Hatchback"),
    M("Rio III", "UB", 2011, 2017, [E("1.2", "Benzin", 85, 43), E("1.4", "Benzin", 109, 43), E("1.1 CRDi", "Dizel", 75, 43), E("1.4 CRDi", "Dizel", 90, 43)], "Hatchback"),
    M("Rio IV", "YB", 2017, 2023, [E("1.0 T-GDI", "Benzin", 100, 45), E("1.2", "Benzin", 84, 45), E("1.4", "Benzin", 100, 45), E("1.0 T-GDI MHEV", "Hibrit", 120, 45)], "Hatchback"),
    M("Ceed I", "ED", 2006, 2012, [E("1.4", "Benzin", 109, 53), E("1.6", "Benzin", 122, 53), E("1.6 CRDi", "Dizel", 115, 53), E("2.0 CRDi", "Dizel", 140, 53)], "Hatchback"),
    M("Ceed II", "JD", 2012, 2018, [E("1.4", "Benzin", 100, 53), E("1.6 GDI", "Benzin", 135, 53), E("1.4 CRDi", "Dizel", 90, 53), E("1.6 CRDi", "Dizel", 136, 53)], "Hatchback"),
    M("Ceed III", "CD", 2018, 2026, [E("1.0 T-GDI", "Benzin", 120, 50), E("1.4 T-GDI", "Benzin", 140, 50), E("1.5 T-GDI", "Benzin", 160, 50), E("1.6 CRDi", "Dizel", 136, 50), E("1.5 T-GDI MHEV", "Hibrit", 160, 50)], "Hatchback"),
    M("Stonic", "YB", 2017, 2026, [E("1.0 T-GDI", "Benzin", 100, 45), E("1.2", "Benzin", 84, 45), E("1.4", "Benzin", 100, 45), E("1.0 T-GDI MHEV", "Hibrit", 120, 45)], "SUV"),
    M("Sportage II", "JE", 2004, 2010, [E("2.0", "Benzin", 141, 58), E("2.7 V6", "Benzin", 175, 58), E("2.0 CRDi", "Dizel", 113, 58), E("2.0 CRDi 140", "Dizel", 140, 58)], "SUV"),
    M("Sportage III", "SL", 2010, 2015, [E("1.6 GDI", "Benzin", 135, 58), E("2.0", "Benzin", 163, 58), E("1.7 CRDi", "Dizel", 116, 58), E("2.0 CRDi", "Dizel", 136, 58), E("2.0 CRDi 184", "Dizel", 184, 58)], "SUV"),
    M("Sportage IV", "QL", 2015, 2021, [E("1.6 GDI", "Benzin", 132, 62), E("1.6 T-GDI", "Benzin", 177, 62), E("1.7 CRDi", "Dizel", 115, 62), E("2.0 CRDi", "Dizel", 136, 62), E("2.0 CRDi 185", "Dizel", 185, 62)], "SUV"),
    M("Sportage V", "NQ5", 2021, 2026, [E("1.6 T-GDI", "Benzin", 150, 54), E("1.6 T-GDI 180", "Benzin", 180, 54), E("1.6 CRDi", "Dizel", 136, 54), E("1.6 Hybrid", "Hibrit", 230, 52), E("1.6 PHEV", "Hibrit", 265, 52)], "SUV"),
    M("Sorento II", "XM", 2009, 2014, [E("2.4", "Benzin", 174, 70), E("2.2 CRDi", "Dizel", 197, 70)], "SUV"),
    M("Sorento III", "UM", 2014, 2020, [E("2.4 GDI", "Benzin", 188, 71), E("2.2 CRDi", "Dizel", 200, 71)], "SUV"),
    M("Sorento IV", "MQ4", 2020, 2026, [E("1.6 Hybrid", "Hibrit", 230, 67), E("1.6 PHEV", "Hibrit", 265, 67), E("2.2 CRDi", "Dizel", 202, 67), E("2.5 T-GDI", "Benzin", 281, 67)], "SUV"),
    M("Carens", "FC", 2002, 2006, [E("1.6", "Benzin", 105, 55), E("1.8", "Benzin", 126, 55), E("2.0 CRDi", "Dizel", 112, 55)], "MPV"),
    M("Carens III", "RP", 2013, 2018, [E("1.6 GDI", "Benzin", 135, 58), E("1.7 CRDi", "Dizel", 115, 58), E("2.0 CRDi", "Dizel", 136, 58)], "MPV"),
    M("Carnival", "VQ", 2006, 2014, [E("2.7 V6", "Benzin", 189, 80), E("2.9 CRDi", "Dizel", 185, 80), E("2.2 CRDi", "Dizel", 197, 80)], "MPV"),
    M("Carnival IV", "KA4", 2020, 2026, [E("3.5 V6", "Benzin", 290, 72), E("2.2 CRDi", "Dizel", 202, 72), E("1.6 Hybrid", "Hibrit", 230, 72)], "MPV"),
    M("Soul I", "AM", 2008, 2013, [E("1.6", "Benzin", 124, 48), E("1.6 CRDi", "Dizel", 115, 48), E("1.6 GDI", "Benzin", 140, 48)], "Hatchback"),
    M("Soul II", "PS", 2013, 2019, [E("1.6 GDI", "Benzin", 132, 54), E("1.6 CRDi", "Dizel", 136, 54), E("Soul EV", "Elektrik", 111, 0)], "Hatchback"),
    M("Soul III", "SK3", 2019, 2026, [E("1.6 T-GDI", "Benzin", 200, 50), E("1.6 CRDi", "Dizel", 136, 50), E("1.6 GDI", "Benzin", 123, 50), E("Soul EV 64 kWh", "Elektrik", 204, 0)], "Hatchback"),
    M("Niro", "DE", 2016, 2022, [E("1.6 Hybrid", "Hibrit", 141, 42), E("1.6 PHEV", "Hibrit", 141, 42), E("e-Niro 64 kWh", "Elektrik", 204, 0)], "SUV"),
    M("Niro II", "SG2", 2022, 2026, [E("1.6 Hybrid", "Hibrit", 141, 42), E("1.6 PHEV", "Hibrit", 183, 42), E("e-Niro", "Elektrik", 204, 0)], "SUV"),
    M("EV6", "CV", 2021, 2026, [E("EV6 RWD 77 kWh", "Elektrik", 229, 0), E("EV6 AWD", "Elektrik", 325, 0), E("EV6 GT", "Elektrik", 585, 0)], "SUV"),
    M("EV9", "MV", 2023, 2026, [E("EV9 RWD", "Elektrik", 218, 0), E("EV9 AWD", "Elektrik", 384, 0), E("EV9 GT", "Elektrik", 501, 0)], "SUV"),
    M("XCeed", "CD", 2019, 2026, [E("1.0 T-GDI", "Benzin", 120, 50), E("1.4 T-GDI", "Benzin", 140, 50), E("1.5 T-GDI", "Benzin", 160, 50), E("1.6 CRDi", "Dizel", 136, 50)], "SUV"),
    M("ProCeed", "CD", 2018, 2026, [E("1.0 T-GDI", "Benzin", 120, 50), E("1.4 T-GDI", "Benzin", 140, 50), E("1.5 T-GDI", "Benzin", 160, 50), E("1.6 CRDi", "Dizel", 136, 50)], "Estate"),
    M("Optima", "TF", 2010, 2015, [E("2.0", "Benzin", 165, 70), E("1.7 CRDi", "Dizel", 136, 70), E("2.0 CRDi", "Dizel", 184, 70)], "Sedan"),
    M("Optima IV", "JF", 2015, 2020, [E("2.0", "Benzin", 163, 70), E("1.6 T-GDI", "Benzin", 180, 70), E("1.7 CRDi", "Dizel", 141, 70), E("2.0 PHEV", "Hibrit", 205, 55)], "Sedan"),
]))

# ============================ VOLVO =========================================
GROUPS.append(("Volvo", "YV1", [
    M("S40 I", "V", 2000, 2004, [E("1.6", "Benzin", 109, 60), E("1.8", "Benzin", 122, 60), E("2.0 T", "Benzin", 165, 60), E("1.9 D", "Dizel", 102, 60)], "Sedan"),
    M("S40 II", "P1", 2004, 2012, [E("1.6", "Benzin", 100, 55), E("1.8", "Benzin", 125, 55), E("2.0", "Benzin", 145, 55), E("1.6 D", "Dizel", 110, 55), E("2.0 D", "Dizel", 136, 55), E("2.4 D5", "Dizel", 180, 55)], "Sedan"),
    M("V40", "P1", 2012, 2019, [E("T2 1.6", "Benzin", 120, 52), E("T3 1.6", "Benzin", 150, 52), E("T4 1.6", "Benzin", 180, 52), E("D2 1.6", "Dizel", 115, 52), E("D3 2.0", "Dizel", 150, 52), E("D4 2.0", "Dizel", 190, 52)], "Hatchback"),
    M("S60 I", "P2", 2000, 2009, [E("2.0 T", "Benzin", 180, 70), E("2.4", "Benzin", 140, 70), E("2.4 D5", "Dizel", 163, 70), E("2.4 D", "Dizel", 130, 70)], "Sedan"),
    M("S60 II", "Y20", 2010, 2018, [E("T3 1.6", "Benzin", 150, 68), E("T4 1.6", "Benzin", 180, 68), E("T5 2.0", "Benzin", 245, 68), E("D2 1.6", "Dizel", 115, 68), E("D3 2.0", "Dizel", 136, 68), E("D5 2.4", "Dizel", 215, 68)], "Sedan"),
    M("S60 III", "SPA", 2018, 2026, [E("T4 2.0", "Benzin", 190, 60), E("T5 2.0", "Benzin", 250, 60), E("B4 MHEV", "Hibrit", 197, 60), E("T8 PHEV", "Hibrit", 390, 60), E("D4 2.0", "Dizel", 190, 60)], "Sedan"),
    M("V60", "Y20", 2010, 2018, [E("T3 1.6", "Benzin", 150, 67), E("T4 1.6", "Benzin", 180, 67), E("D2 1.6", "Dizel", 115, 67), E("D3 2.0", "Dizel", 136, 67), E("D4 2.0", "Dizel", 181, 67)], "Estate"),
    M("V60 II", "SPA", 2018, 2026, [E("T4 2.0", "Benzin", 190, 60), E("T5 2.0", "Benzin", 250, 60), E("B4 MHEV", "Hibrit", 197, 60), E("T8 PHEV", "Hibrit", 390, 60)], "Estate"),
    M("S80", "P2", 2000, 2006, [E("2.0 T", "Benzin", 180, 80), E("2.4", "Benzin", 140, 80), E("2.9 V6", "Benzin", 200, 80), E("2.4 D5", "Dizel", 163, 80)], "Sedan"),
    M("S80 II", "Y20", 2006, 2016, [E("2.0", "Benzin", 145, 70), E("2.5 T", "Benzin", 231, 70), E("3.2 V6", "Benzin", 238, 70), E("2.0 D", "Dizel", 136, 70), E("2.4 D5", "Dizel", 185, 70)], "Sedan"),
    M("V70 II", "P2", 2000, 2007, [E("2.0 T", "Benzin", 180, 70), E("2.4", "Benzin", 140, 70), E("2.4 D5", "Dizel", 163, 70)], "Estate"),
    M("V70 III", "Y20", 2007, 2016, [E("2.0", "Benzin", 145, 70), E("2.5 T", "Benzin", 231, 70), E("2.0 D", "Dizel", 136, 70), E("2.4 D5", "Dizel", 205, 70)], "Estate"),
    M("V90", "SPA", 2016, 2026, [E("T4 2.0", "Benzin", 190, 60), E("T5 2.0", "Benzin", 250, 60), E("B4 MHEV", "Hibrit", 197, 60), E("T8 PHEV", "Hibrit", 390, 60), E("D4 2.0", "Dizel", 190, 60)], "Estate"),
    M("XC40", "CMA", 2017, 2026, [E("T2 1.5", "Benzin", 129, 54), E("T3 1.5", "Benzin", 163, 54), E("T4 2.0", "Benzin", 190, 54), E("D3 2.0", "Dizel", 150, 54), E("Recharge PHEV", "Hibrit", 262, 48), E("XC40 Recharge EV", "Elektrik", 408, 0)], "SUV"),
    M("XC60 I", "Y20", 2008, 2017, [E("T3 2.0", "Benzin", 150, 70), E("T5 2.0", "Benzin", 245, 70), E("T6 3.0", "Benzin", 304, 70), E("D3 2.0", "Dizel", 136, 70), E("D5 2.4", "Dizel", 215, 70)], "SUV"),
    M("XC60 II", "SPA", 2017, 2026, [E("T4 2.0", "Benzin", 190, 71), E("T5 2.0", "Benzin", 250, 71), E("B4 MHEV", "Hibrit", 197, 71), E("T8 PHEV", "Hibrit", 390, 71), E("D4 2.0", "Dizel", 190, 71)], "SUV"),
    M("XC70", "P2", 2000, 2007, [E("2.4", "Benzin", 140, 70), E("2.5 T", "Benzin", 210, 70), E("2.4 D5", "Dizel", 163, 70)], "Estate"),
    M("XC90 I", "P2", 2002, 2014, [E("2.5 T", "Benzin", 210, 80), E("3.2 V6", "Benzin", 238, 80), E("4.4 V8", "Benzin", 315, 80), E("2.4 D5", "Dizel", 185, 80), E("3.2 D5", "Dizel", 163, 80)], "SUV"),
    M("XC90 II", "SPA", 2014, 2026, [E("T5 2.0", "Benzin", 250, 71), E("T6 2.0", "Benzin", 310, 71), E("B5 MHEV", "Hibrit", 250, 71), E("T8 PHEV", "Hibrit", 455, 71), E("D5 2.0", "Dizel", 235, 71)], "SUV"),
    M("C30", "P1", 2006, 2013, [E("1.6", "Benzin", 100, 55), E("1.8", "Benzin", 125, 55), E("2.0", "Benzin", 145, 55), E("2.0 D", "Dizel", 136, 55)], "Hatchback"),
    M("C70 II", "P1", 2006, 2013, [E("2.0 D", "Dizel", 136, 60), E("2.4 D5", "Dizel", 180, 60), E("2.5 T5", "Benzin", 230, 60)], "Roadster"),
    M("EX30", "EX30", 2023, 2026, [E("EX30 Single Motor", "Elektrik", 272, 0), E("EX30 Twin Motor", "Elektrik", 428, 0)], "SUV"),
    M("EX90", "EX90", 2024, 2026, [E("EX90 Twin Motor", "Elektrik", 517, 0)], "SUV"),
]))

# ============================ POLESTAR ======================================
GROUPS.append(("Polestar", "YSM", [
    M("Polestar 1", "P1", 2019, 2021, [E("2.0 PHEV", "Hibrit", 609, 60)], "Coupe"),
    M("Polestar 2", "P2", 2019, 2026, [E("Single Motor", "Elektrik", 231, 0), E("Dual Motor", "Elektrik", 408, 0), E("Long Range", "Elektrik", 299, 0)], "Hatchback"),
    M("Polestar 3", "P3", 2023, 2026, [E("Long Range Dual Motor", "Elektrik", 489, 0), E("Performance Pack", "Elektrik", 517, 0)], "SUV"),
    M("Polestar 4", "P4", 2024, 2026, [E("Long Range Single Motor", "Elektrik", 272, 0), E("Long Range Dual Motor", "Elektrik", 544, 0)], "SUV"),
]))

# ============================ TESLA =========================================
GROUPS.append(("Tesla", "5YJ", [
    M("Model S", "S", 2012, 2026, [E("Model S 75D", "Elektrik", 333, 0), E("Model S 100D", "Elektrik", 423, 0), E("Model S Plaid", "Elektrik", 1020, 0)], "Sedan"),
    M("Model 3", "3", 2017, 2026, [E("Model 3 RWD", "Elektrik", 283, 0), E("Model 3 Long Range", "Elektrik", 498, 0), E("Model 3 Performance", "Elektrik", 510, 0)], "Sedan"),
    M("Model X", "X", 2015, 2026, [E("Model X 75D", "Elektrik", 333, 0), E("Model X 100D", "Elektrik", 423, 0), E("Model X Plaid", "Elektrik", 1020, 0)], "SUV"),
    M("Model Y", "Y", 2020, 2026, [E("Model Y RWD", "Elektrik", 299, 0), E("Model Y Long Range", "Elektrik", 498, 0), E("Model Y Performance", "Elektrik", 534, 0)], "SUV"),
]))

# ============================ BYD ===========================================
GROUPS.append(("BYD", "LC0", [
    M("Atto 3", "Atto3", 2022, 2026, [E("Atto 3 60 kWh", "Elektrik", 204, 0)], "SUV"),
    M("Dolphin", "Dolphin", 2021, 2026, [E("Dolphin 45 kWh", "Elektrik", 95, 0), E("Dolphin 60 kWh", "Elektrik", 204, 0)], "Hatchback"),
    M("Seal", "Seal", 2022, 2026, [E("Seal RWD", "Elektrik", 313, 0), E("Seal AWD", "Elektrik", 530, 0)], "Sedan"),
    M("Han", "Han", 2020, 2026, [E("Han EV", "Elektrik", 517, 0), E("Han DM-i", "Hibrit", 252, 50)], "Sedan"),
    M("Tang", "Tang", 2018, 2026, [E("Tang EV", "Elektrik", 517, 0), E("Tang DM-i", "Hibrit", 305, 60)], "SUV"),
    M("Seagull", "Seagull", 2023, 2026, [E("Seagull 30 kWh", "Elektrik", 75, 0), E("Seagull 38 kWh", "Elektrik", 102, 0)], "Hatchback"),
]))

# ============================ MG ============================================
GROUPS.append(("MG", "LSJ", [
    M("MG ZS", "ZS", 2017, 2026, [E("1.0 T-GDI", "Benzin", 111, 45), E("1.5 VTi", "Benzin", 106, 45), E("ZS EV", "Elektrik", 177, 0)], "SUV"),
    M("MG HS", "HS", 2018, 2026, [E("1.5 T-GDI", "Benzin", 162, 55), E("2.0 T-GDI", "Benzin", 231, 55), E("1.5 PHEV", "Hibrit", 258, 45)], "SUV"),
    M("MG EHS", "EHS", 2020, 2026, [E("1.5 PHEV", "Hibrit", 258, 45)], "SUV"),
    M("MG4", "MULAN", 2022, 2026, [E("MG4 51 kWh", "Elektrik", 170, 0), E("MG4 64 kWh", "Elektrik", 204, 0), E("MG4 XPower", "Elektrik", 435, 0)], "Hatchback"),
    M("MG5", "MG5", 2020, 2026, [E("MG5 EV", "Elektrik", 156, 0)], "Estate"),
    M("Marvel R", "MarvelR", 2021, 2026, [E("Marvel R", "Elektrik", 288, 0)], "SUV"),
]))

# ============================ CHERY =========================================
GROUPS.append(("Chery", "LVV", [
    M("Tiggo 3", "Tiggo3", 2014, 2026, [E("1.5", "Benzin", 106, 50), E("1.6", "Benzin", 126, 50)], "SUV"),
    M("Tiggo 4", "Tiggo4", 2018, 2026, [E("1.5 T", "Benzin", 147, 50), E("1.5 T-GDI", "Benzin", 156, 50)], "SUV"),
    M("Tiggo 5", "Tiggo5", 2014, 2026, [E("1.5 T", "Benzin", 147, 55), E("2.0", "Benzin", 139, 55)], "SUV"),
    M("Tiggo 7", "Tiggo7", 2016, 2026, [E("1.5 T", "Benzin", 147, 57), E("1.6 T-GDI", "Benzin", 197, 57), E("1.5 PHEV", "Hibrit", 240, 45)], "SUV"),
    M("Tiggo 8", "Tiggo8", 2018, 2026, [E("1.6 T-GDI", "Benzin", 197, 60), E("2.0 T-GDI", "Benzin", 254, 60), E("1.5 PHEV", "Hibrit", 240, 45)], "SUV"),
    M("Arrizo 5", "Arrizo5", 2016, 2026, [E("1.5", "Benzin", 116, 48), E("1.5 T", "Benzin", 147, 48)], "Sedan"),
    M("Arrizo 8", "Arrizo8", 2022, 2026, [E("1.6 T-GDI", "Benzin", 197, 55), E("2.0 T-GDI", "Benzin", 254, 55)], "Sedan"),
]))

# ============================ TOGG ==========================================
GROUPS.append(("Togg", "TR", [
    M("T10X", "T10X", 2022, 2026, [E("T10X RWD 52 kWh", "Elektrik", 218, 0), E("T10X AWD 88 kWh", "Elektrik", 435, 0)], "SUV"),
    M("T10F", "T10F", 2024, 2026, [E("T10F RWD", "Elektrik", 218, 0), E("T10F AWD", "Elektrik", 435, 0)], "Sedan"),
]))

# ============================ SSANGYONG / KGM ===============================
GROUPS.append(("SsangYong", "KPT", [
    M("Tivoli", "X100", 2015, 2026, [E("1.6", "Benzin", 128, 50), E("1.6 T-GDI", "Benzin", 163, 50), E("1.6 D", "Dizel", 115, 50)], "SUV"),
    M("XLV", "X100", 2016, 2019, [E("1.6", "Benzin", 128, 50), E("1.6 D", "Dizel", 115, 50)], "SUV"),
    M("Korando", "C200", 2010, 2019, [E("2.0", "Benzin", 149, 57), E("2.0 D", "Dizel", 175, 57)], "SUV"),
    M("Korando IV", "C300", 2019, 2026, [E("1.5 T-GDI", "Benzin", 163, 50), E("1.6 D", "Dizel", 136, 50), E("1.5 T-GDI AWD", "Benzin", 163, 50)], "SUV"),
    M("Rexton", "Y400", 2001, 2017, [E("2.7 XDi", "Dizel", 165, 78), E("2.0 D", "Dizel", 155, 78)], "SUV"),
    M("Rexton II", "Y450", 2017, 2026, [E("2.2 D", "Dizel", 181, 70), E("2.0 T-GDI", "Benzin", 224, 70)], "SUV"),
    M("Rodius", "A100", 2004, 2019, [E("2.7 XDi", "Dizel", 165, 80), E("2.0 D", "Dizel", 155, 80)], "MPV"),
    M("Actyon", "C100", 2005, 2012, [E("2.0 D", "Dizel", 141, 60), E("2.3", "Benzin", 150, 60)], "SUV"),
    M("Musso", "Q100", 2018, 2026, [E("2.2 D", "Dizel", 181, 75), E("2.0 T-GDI", "Benzin", 224, 75)], "Pickup"),
]))
