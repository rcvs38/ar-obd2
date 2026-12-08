# -*- coding: utf-8 -*-
"""Renault, Dacia, PSA (Peugeot/Citroën/DS), Fiat, Alfa Romeo, Lancia."""

from vehicle_data_common import E, M, B_SMALL, B_COMP, B_MID, D_SMALL, D_COMP, D_MID, HYB, PHEV, EV

GROUPS = []

# ============================ RENAULT =======================================
GROUPS.append(("Renault", "VF1", [
    M("Clio II", "BB", 2000, 2005, [E("1.2 16V", "Benzin", 75, 50), E("1.4 16V", "Benzin", 98, 50), E("1.5 dCi", "Dizel", 65, 50), E("1.9 dTi", "Dizel", 80, 50)], "Hatchback"),
    M("Clio III", "BR", 2005, 2014, [E("1.2 16V", "Benzin", 75, 50), E("1.4 16V", "Benzin", 98, 50), E("1.6 16V", "Benzin", 112, 50), E("1.5 dCi", "Dizel", 85, 50), E("1.5 dCi 105", "Dizel", 105, 50)], "Hatchback"),
    M("Clio IV", "BH", 2012, 2019, [E("0.9 TCe", "Benzin", 90, 45), E("1.2 16V", "Benzin", 75, 45), E("1.5 dCi", "Dizel", 90, 45), E("1.5 dCi 110", "Dizel", 110, 45)], "Hatchback"),
    M("Clio V", "BJA", 2019, 2026, [E("1.0 SCe", "Benzin", 65, 42), E("1.0 TCe", "Benzin", 100, 42), E("1.5 Blue dCi", "Dizel", 115, 42), E("1.6 E-Tech", "Hibrit", 145, 42), E("Clio E-Tech EV", "Elektrik", 136, 0)], "Hatchback"),
    M("Megane I", "BA", 2000, 2003, [E("1.4 16V", "Benzin", 98, 60), E("1.6 16V", "Benzin", 110, 60), E("1.9 dTi", "Dizel", 98, 60)], "Hatchback"),
    M("Megane II", "BM", 2003, 2009, [E("1.4 16V", "Benzin", 98, 60), E("1.6 16V", "Benzin", 115, 60), E("1.5 dCi", "Dizel", 105, 60), E("1.9 dCi", "Dizel", 120, 60)], "Hatchback"),
    M("Megane III", "BZ", 2009, 2016, [E("1.2 TCe", "Benzin", 115, 60), E("1.6 16V", "Benzin", 110, 60), E("1.5 dCi", "Dizel", 110, 60), E("1.6 dCi", "Dizel", 130, 60)], "Hatchback"),
    M("Megane IV", "BF", 2016, 2023, [E("1.2 TCe", "Benzin", 130, 50), E("1.3 TCe", "Benzin", 140, 50), E("1.5 Blue dCi", "Dizel", 115, 50), E("1.6 E-Tech", "Hibrit", 160, 50), E("Megane E-Tech EV", "Elektrik", 220, 0)], "Hatchback"),
    M("Laguna II", "BG", 2001, 2007, [E("1.6 16V", "Benzin", 115, 68), E("1.8 16V", "Benzin", 120, 68), E("2.0 16V", "Benzin", 135, 68), E("1.9 dCi", "Dizel", 120, 68), E("2.2 dCi", "Dizel", 150, 68)], "Sedan"),
    M("Laguna III", "BT", 2007, 2015, [E("1.6 16V", "Benzin", 110, 66), E("2.0 16V", "Benzin", 140, 66), E("1.5 dCi", "Dizel", 110, 66), E("2.0 dCi", "Dizel", 150, 66), E("3.0 dCi V6", "Dizel", 235, 66)], "Sedan"),
    M("Scenic II", "JM", 2003, 2009, [E("1.6 16V", "Benzin", 115, 60), E("2.0 16V", "Benzin", 135, 60), E("1.5 dCi", "Dizel", 105, 60), E("1.9 dCi", "Dizel", 120, 60)], "MPV"),
    M("Scenic III", "JZ", 2009, 2016, [E("1.2 TCe", "Benzin", 115, 60), E("1.6 16V", "Benzin", 110, 60), E("1.5 dCi", "Dizel", 110, 60), E("1.6 dCi", "Dizel", 130, 60)], "MPV"),
    M("Scenic IV", "JFA", 2016, 2022, [E("1.2 TCe", "Benzin", 130, 60), E("1.3 TCe", "Benzin", 140, 60), E("1.5 Blue dCi", "Dizel", 120, 60)], "MPV"),
    M("Captur I", "J5", 2013, 2019, [E("0.9 TCe", "Benzin", 90, 45), E("1.2 TCe", "Benzin", 120, 45), E("1.5 dCi", "Dizel", 90, 45), E("1.5 dCi 110", "Dizel", 110, 45)], "SUV"),
    M("Captur II", "JB", 2019, 2026, [E("1.0 TCe", "Benzin", 100, 45), E("1.3 TCe", "Benzin", 155, 45), E("1.5 Blue dCi", "Dizel", 115, 45), E("1.6 E-Tech", "Hibrit", 160, 45)], "SUV"),
    M("Kadjar", "FE", 2015, 2022, [E("1.2 TCe", "Benzin", 130, 55), E("1.3 TCe", "Benzin", 160, 55), E("1.5 dCi", "Dizel", 110, 55), E("1.7 Blue dCi", "Dizel", 150, 55)], "SUV"),
    M("Koleos I", "HY", 2008, 2016, [E("2.0 16V", "Benzin", 140, 65), E("2.5 16V", "Benzin", 170, 65), E("2.0 dCi", "Dizel", 150, 65), E("2.0 dCi 175", "Dizel", 175, 65)], "SUV"),
    M("Koleos II", "HC", 2016, 2023, [E("1.6 TCe", "Benzin", 165, 60), E("2.0 dCi", "Dizel", 177, 60)], "SUV"),
    M("Twingo II", "CN", 2007, 2014, [E("1.2", "Benzin", 75, 40), E("1.2 TCe", "Benzin", 100, 40), E("1.5 dCi", "Dizel", 85, 40)], "Hatchback"),
    M("Twingo III", "AH", 2014, 2023, [E("1.0 SCe", "Benzin", 65, 35), E("0.9 TCe", "Benzin", 90, 35), E("Twingo Electric", "Elektrik", 82, 0)], "Hatchback"),
    M("Zoe", "BFM", 2012, 2024, [E("Zoe R90", "Elektrik", 92, 0), E("Zoe R135", "Elektrik", 136, 0), E("Zoe R110", "Elektrik", 110, 0)], "Hatchback"),
    M("Kangoo I", "KC", 2000, 2007, [E("1.2", "Benzin", 60, 50), E("1.4", "Benzin", 75, 50), E("1.5 dCi", "Dizel", 65, 50), E("1.9 dTi", "Dizel", 80, 50)], "Van"),
    M("Kangoo II", "FW", 2008, 2021, [E("1.6 16V", "Benzin", 105, 60), E("1.5 dCi", "Dizel", 90, 60), E("1.5 dCi 110", "Dizel", 110, 60), E("Kangoo Z.E.", "Elektrik", 60, 0)], "Van"),
    M("Kangoo III", "FK", 2021, 2026, [E("1.3 TCe", "Benzin", 100, 54), E("1.5 Blue dCi", "Dizel", 95, 54), E("Kangoo E-Tech", "Elektrik", 122, 0)], "Van"),
    M("Trafic II", "JL", 2001, 2014, [E("1.9 dCi", "Dizel", 100, 90), E("2.0 dCi", "Dizel", 115, 90), E("2.5 dCi", "Dizel", 150, 90)], "Van"),
    M("Trafic III", "FG", 2014, 2026, [E("1.6 dCi", "Dizel", 120, 80), E("2.0 dCi", "Dizel", 145, 80), E("2.0 dCi 170", "Dizel", 170, 80)], "Van"),
    M("Master II", "FD", 2000, 2010, [E("1.9 dCi", "Dizel", 82, 100), E("2.5 dCi", "Dizel", 120, 100), E("3.0 dCi", "Dizel", 140, 100)], "Van"),
    M("Master III", "FV", 2010, 2026, [E("2.3 dCi", "Dizel", 125, 100), E("2.3 dCi 165", "Dizel", 165, 100), E("Master E-Tech", "Elektrik", 76, 0)], "Van"),
    M("Talisman", "LP", 2015, 2022, [E("1.6 TCe", "Benzin", 150, 60), E("1.6 TCe 200", "Benzin", 200, 60), E("1.5 dCi", "Dizel", 110, 60), E("1.6 dCi 160", "Dizel", 160, 60)], "Sedan"),
    M("Espace IV", "JK", 2002, 2014, [E("2.0 16V", "Benzin", 140, 83), E("2.0 Turbo", "Benzin", 170, 83), E("2.0 dCi", "Dizel", 150, 83), E("2.2 dCi", "Dizel", 150, 83)], "MPV"),
    M("Espace V", "RFC", 2015, 2022, [E("1.6 TCe", "Benzin", 200, 60), E("2.0 dCi", "Dizel", 160, 60), E("1.6 dCi", "Dizel", 130, 60)], "MPV"),
    M("Austral", "RHN", 2022, 2026, [E("1.2 TCe", "Benzin", 130, 55), E("1.3 TCe", "Benzin", 160, 55), E("1.5 E-Tech", "Hibrit", 160, 55)], "SUV"),
]))

# ============================ DACIA =========================================
GROUPS.append(("Dacia", "UU1", [
    M("Logan I", "LS", 2004, 2012, [E("1.2 16V", "Benzin", 75, 50), E("1.4 MPI", "Benzin", 75, 50), E("1.5 dCi", "Dizel", 70, 50), E("1.6 MPI", "Benzin", 105, 50)], "Sedan"),
    M("Logan II", "L52", 2012, 2020, [E("1.0 SCe", "Benzin", 73, 50), E("1.2 16V", "Benzin", 75, 50), E("1.5 dCi", "Dizel", 90, 50)], "Sedan"),
    M("Logan III", "LJI", 2020, 2026, [E("1.0 SCe", "Benzin", 65, 50), E("1.0 TCe", "Benzin", 90, 50), E("1.0 TCe LPG", "LPG", 100, 50)], "Sedan"),
    M("Sandero I", "BS", 2008, 2012, [E("1.2 16V", "Benzin", 75, 50), E("1.4 MPI", "Benzin", 75, 50), E("1.5 dCi", "Dizel", 70, 50), E("1.6 MPI", "Benzin", 105, 50)], "Hatchback"),
    M("Sandero II", "B52", 2012, 2020, [E("1.0 SCe", "Benzin", 73, 50), E("1.2 16V", "Benzin", 75, 50), E("1.5 dCi", "Dizel", 90, 50), E("1.0 TCe LPG", "LPG", 100, 50)], "Hatchback"),
    M("Sandero III", "BJI", 2020, 2026, [E("1.0 SCe", "Benzin", 65, 50), E("1.0 TCe", "Benzin", 90, 50), E("1.0 TCe LPG", "LPG", 100, 50)], "Hatchback"),
    M("Sandero Stepway II", "B52", 2012, 2020, [E("0.9 TCe", "Benzin", 90, 50), E("1.5 dCi", "Dizel", 90, 50), E("1.0 TCe LPG", "LPG", 100, 50)], "SUV"),
    M("Duster I", "HS", 2010, 2017, [E("1.6 16V", "Benzin", 105, 50), E("1.5 dCi", "Dizel", 110, 50), E("1.6 LPG", "LPG", 105, 50)], "SUV"),
    M("Duster II", "HM", 2017, 2024, [E("1.0 TCe", "Benzin", 100, 50), E("1.3 TCe", "Benzin", 150, 50), E("1.5 Blue dCi", "Dizel", 115, 50), E("1.0 TCe LPG", "LPG", 100, 50)], "SUV"),
    M("Duster III", "P1310", 2024, 2026, [E("1.0 TCe", "Benzin", 100, 50), E("1.2 TCe", "Hibrit", 130, 50), E("1.6 Hybrid", "Hibrit", 140, 50)], "SUV"),
    M("Lodgy", "J92", 2012, 2022, [E("1.2 TCe", "Benzin", 115, 55), E("1.6 MPI", "Benzin", 100, 55), E("1.5 dCi", "Dizel", 110, 55)], "MPV"),
    M("Dokker", "KE", 2012, 2021, [E("1.2 TCe", "Benzin", 115, 50), E("1.6 MPI", "Benzin", 100, 50), E("1.5 dCi", "Dizel", 90, 50)], "Van"),
    M("Jogger", "RJK", 2021, 2026, [E("1.0 TCe", "Benzin", 110, 50), E("1.0 TCe LPG", "LPG", 100, 50), E("1.6 Hybrid", "Hibrit", 140, 50)], "MPV"),
    M("Spring", "B10", 2021, 2026, [E("Spring Electric", "Elektrik", 45, 0), E("Spring Extreme", "Elektrik", 65, 0)], "SUV"),
]))

# ============================ PEUGEOT =======================================
GROUPS.append(("Peugeot", "VF3", [
    M("106", "1A", 2000, 2003, [E("1.1", "Benzin", 60, 45), E("1.4", "Benzin", 75, 45), E("1.5 D", "Dizel", 58, 45)], "Hatchback"),
    M("206", "2A", 2000, 2009, [E("1.1", "Benzin", 60, 50), E("1.4", "Benzin", 75, 50), E("1.6 16V", "Benzin", 110, 50), E("1.4 HDi", "Dizel", 70, 50), E("1.6 HDi", "Dizel", 110, 50)], "Hatchback"),
    M("207", "WA", 2006, 2014, [E("1.4", "Benzin", 75, 50), E("1.4 VTi", "Benzin", 95, 50), E("1.6 VTi", "Benzin", 120, 50), E("1.6 HDi", "Dizel", 92, 50), E("1.6 HDi 110", "Dizel", 110, 50)], "Hatchback"),
    M("208 I", "A9", 2012, 2019, [E("1.0 VTi", "Benzin", 68, 50), E("1.2 VTi", "Benzin", 82, 50), E("1.2 PureTech", "Benzin", 110, 50), E("1.6 HDi", "Dizel", 92, 50), E("1.6 BlueHDi", "Dizel", 120, 50)], "Hatchback"),
    M("208 II", "UB", 2019, 2026, [E("1.2 PureTech", "Benzin", 75, 44), E("1.2 PureTech 100", "Benzin", 100, 44), E("1.5 BlueHDi", "Dizel", 100, 44), E("e-208", "Elektrik", 136, 0)], "Hatchback"),
    M("307", "3A", 2001, 2008, [E("1.4", "Benzin", 75, 60), E("1.6 16V", "Benzin", 110, 60), E("2.0 16V", "Benzin", 140, 60), E("1.6 HDi", "Dizel", 90, 60), E("2.0 HDi", "Dizel", 110, 60)], "Hatchback"),
    M("308 I", "T7", 2007, 2013, [E("1.4 VTi", "Benzin", 95, 60), E("1.6 VTi", "Benzin", 120, 60), E("1.6 THP", "Benzin", 156, 60), E("1.6 HDi", "Dizel", 92, 60), E("1.6 e-HDi", "Dizel", 115, 60)], "Hatchback"),
    M("308 II", "T9", 2013, 2021, [E("1.2 PureTech", "Benzin", 110, 53), E("1.2 PureTech 130", "Benzin", 130, 53), E("1.6 THP GT", "Benzin", 205, 53), E("1.6 BlueHDi", "Dizel", 120, 53), E("2.0 BlueHDi", "Dizel", 150, 53)], "Hatchback"),
    M("308 III", "P5", 2021, 2026, [E("1.2 PureTech", "Benzin", 110, 52), E("1.2 PureTech 130", "Benzin", 130, 52), E("1.5 BlueHDi", "Dizel", 130, 52), E("1.6 Hybrid", "Hibrit", 180, 52), E("e-308", "Elektrik", 156, 0)], "Hatchback"),
    M("407", "6D", 2004, 2011, [E("1.8", "Benzin", 125, 66), E("2.0", "Benzin", 140, 66), E("2.2", "Benzin", 163, 66), E("1.6 HDi", "Dizel", 110, 66), E("2.0 HDi", "Dizel", 136, 66), E("2.7 V6 HDi", "Dizel", 205, 66)], "Sedan"),
    M("408", "EM", 2012, 2022, [E("1.2 PureTech", "Benzin", 130, 60), E("1.6 THP", "Benzin", 165, 60), E("1.6 HDi", "Dizel", 115, 60), E("2.0 BlueHDi", "Dizel", 150, 60)], "Sedan"),
    M("508 I", "W2", 2011, 2018, [E("1.6 VTi", "Benzin", 120, 70), E("1.6 THP", "Benzin", 156, 70), E("1.6 HDi", "Dizel", 112, 70), E("2.0 BlueHDi", "Dizel", 140, 70), E("2.0 BlueHDi 180", "Dizel", 180, 70)], "Sedan"),
    M("508 II", "R8", 2018, 2026, [E("1.6 PureTech", "Benzin", 180, 55), E("1.5 BlueHDi", "Dizel", 130, 55), E("2.0 BlueHDi", "Dizel", 160, 55), E("1.6 Hybrid", "Hibrit", 225, 55)], "Sedan"),
    M("2008 I", "A94", 2013, 2019, [E("1.2 PureTech", "Benzin", 82, 50), E("1.2 PureTech 110", "Benzin", 110, 50), E("1.6 HDi", "Dizel", 92, 50), E("1.6 BlueHDi 120", "Dizel", 120, 50)], "SUV"),
    M("2008 II", "UD", 2019, 2026, [E("1.2 PureTech", "Benzin", 100, 44), E("1.2 PureTech 130", "Benzin", 130, 44), E("1.5 BlueHDi", "Dizel", 100, 44), E("e-2008", "Elektrik", 136, 0)], "SUV"),
    M("3008 I", "0U", 2009, 2016, [E("1.6 VTi", "Benzin", 120, 60), E("1.6 THP", "Benzin", 156, 60), E("1.6 HDi", "Dizel", 112, 60), E("2.0 HDi", "Dizel", 150, 60)], "SUV"),
    M("3008 II", "P84", 2016, 2023, [E("1.2 PureTech", "Benzin", 130, 53), E("1.6 THP", "Benzin", 165, 53), E("1.5 BlueHDi", "Dizel", 130, 53), E("2.0 BlueHDi", "Dizel", 180, 53), E("1.6 Hybrid", "Hibrit", 225, 53)], "SUV"),
    M("3008 III", "P64", 2023, 2026, [E("1.2 PureTech", "Benzin", 136, 55), E("1.6 Hybrid", "Hibrit", 195, 55), E("e-3008", "Elektrik", 210, 0)], "SUV"),
    M("5008 I", "0U", 2009, 2017, [E("1.6 VTi", "Benzin", 120, 60), E("1.6 THP", "Benzin", 156, 60), E("1.6 HDi", "Dizel", 112, 60), E("2.0 HDi", "Dizel", 150, 60)], "MPV"),
    M("5008 II", "P87", 2017, 2026, [E("1.2 PureTech", "Benzin", 130, 56), E("1.6 THP", "Benzin", 165, 56), E("1.5 BlueHDi", "Dizel", 130, 56), E("1.6 Hybrid", "Hibrit", 225, 56)], "SUV"),
    M("Partner", "5", 2000, 2008, [E("1.4", "Benzin", 75, 55), E("1.6", "Benzin", 90, 55), E("1.9 D", "Dizel", 70, 55), E("2.0 HDi", "Dizel", 90, 55)], "Van"),
    M("Partner II", "B9", 2008, 2018, [E("1.6 VTi", "Benzin", 98, 60), E("1.6 HDi", "Dizel", 92, 60), E("1.6 BlueHDi", "Dizel", 120, 60)], "Van"),
    M("Rifter", "L1", 2018, 2026, [E("1.2 PureTech", "Benzin", 110, 60), E("1.5 BlueHDi", "Dizel", 130, 60), E("e-Rifter", "Elektrik", 136, 0)], "MPV"),
    M("Traveller", "V", 2016, 2026, [E("2.0 BlueHDi", "Dizel", 150, 70), E("2.0 BlueHDi 180", "Dizel", 180, 70), E("2.0 BlueHDi 225", "Dizel", 225, 70)], "Van"),
    M("Boxer", "230", 2000, 2006, [E("2.0", "Benzin", 110, 90), E("2.8 HDi", "Dizel", 128, 90), E("2.0 HDi", "Dizel", 90, 90)], "Van"),
    M("Boxer II", "250", 2006, 2026, [E("2.2 HDi", "Dizel", 120, 90), E("2.2 BlueHDi", "Dizel", 140, 90), E("3.0 HDi", "Dizel", 177, 90), E("e-Boxer", "Elektrik", 120, 0)], "Van"),
    M("RCZ", "T7", 2010, 2015, [E("1.6 THP", "Benzin", 156, 55), E("1.6 THP 200", "Benzin", 200, 55), E("2.0 HDi", "Dizel", 163, 55)], "Coupe"),
]))

# ============================ CITROEN =======================================
GROUPS.append(("Citroën", "VF7", [
    M("C1", "PN", 2005, 2014, [E("1.0", "Benzin", 68, 35), E("1.4 HDi", "Dizel", 54, 35)], "Hatchback"),
    M("C1 II", "PA", 2014, 2022, [E("1.0 VTi", "Benzin", 68, 35), E("1.2 PureTech", "Benzin", 82, 35)], "Hatchback"),
    M("C2", "JM", 2003, 2009, [E("1.1", "Benzin", 60, 41), E("1.4", "Benzin", 75, 41), E("1.6 VTS", "Benzin", 122, 41), E("1.4 HDi", "Dizel", 70, 41)], "Hatchback"),
    M("C3 I", "FC", 2002, 2010, [E("1.1", "Benzin", 60, 45), E("1.4", "Benzin", 75, 45), E("1.6 16V", "Benzin", 110, 45), E("1.4 HDi", "Dizel", 70, 45), E("1.6 HDi", "Dizel", 92, 45)], "Hatchback"),
    M("C3 II", "SC", 2010, 2016, [E("1.0 VTi", "Benzin", 68, 50), E("1.2 VTi", "Benzin", 82, 50), E("1.4 VTi", "Benzin", 95, 50), E("1.4 HDi", "Dizel", 70, 50), E("1.6 HDi", "Dizel", 92, 50)], "Hatchback"),
    M("C3 III", "SX", 2016, 2024, [E("1.2 PureTech", "Benzin", 68, 44), E("1.2 PureTech 82", "Benzin", 82, 44), E("1.2 PureTech 110", "Benzin", 110, 44), E("1.5 BlueHDi", "Dizel", 100, 44)], "Hatchback"),
    M("C3 IV", "CC21", 2024, 2026, [E("1.2 PureTech", "Benzin", 100, 44), E("1.2 Hybrid", "Hibrit", 100, 44), E("ë-C3", "Elektrik", 113, 0)], "Hatchback"),
    M("C4 I", "LA", 2004, 2010, [E("1.4 16V", "Benzin", 88, 60), E("1.6 16V", "Benzin", 110, 60), E("2.0 16V", "Benzin", 140, 60), E("1.6 HDi", "Dizel", 92, 60), E("2.0 HDi", "Dizel", 138, 60)], "Hatchback"),
    M("C4 II", "B7", 2010, 2018, [E("1.4 VTi", "Benzin", 95, 60), E("1.6 VTi", "Benzin", 120, 60), E("1.6 THP", "Benzin", 156, 60), E("1.6 HDi", "Dizel", 92, 60), E("2.0 BlueHDi", "Dizel", 150, 60)], "Hatchback"),
    M("C4 III", "C41", 2020, 2026, [E("1.2 PureTech", "Benzin", 130, 50), E("1.5 BlueHDi", "Dizel", 130, 50), E("ë-C4", "Elektrik", 136, 0)], "Hatchback"),
    M("C5 I", "DC", 2001, 2008, [E("1.8 16V", "Benzin", 117, 66), E("2.0 16V", "Benzin", 140, 66), E("2.0 HDi", "Dizel", 110, 66), E("2.2 HDi", "Dizel", 136, 66)], "Sedan"),
    M("C5 II", "RD", 2008, 2017, [E("1.6 VTi", "Benzin", 120, 71), E("1.6 THP", "Benzin", 156, 71), E("1.6 HDi", "Dizel", 112, 71), E("2.0 BlueHDi", "Dizel", 150, 71)], "Sedan"),
    M("C5 X", "E43", 2021, 2026, [E("1.2 PureTech", "Benzin", 130, 55), E("1.6 PureTech", "Benzin", 180, 55), E("1.6 Hybrid", "Hibrit", 225, 55)], "SUV"),
    M("C6", "T6", 2005, 2012, [E("2.7 V6 HDi", "Dizel", 208, 72), E("3.0 V6 HDi", "Dizel", 240, 72)], "Sedan"),
    M("C8", "U6", 2002, 2014, [E("2.0 16V", "Benzin", 136, 80), E("2.0 HDi", "Dizel", 120, 80), E("2.2 HDi", "Dizel", 137, 80)], "MPV"),
    M("Berlingo I", "M", 2000, 2008, [E("1.4", "Benzin", 75, 55), E("1.6", "Benzin", 90, 55), E("1.9 D", "Dizel", 70, 55), E("2.0 HDi", "Dizel", 90, 55)], "Van"),
    M("Berlingo II", "B9", 2008, 2018, [E("1.6 VTi", "Benzin", 98, 60), E("1.6 HDi", "Dizel", 92, 60), E("1.6 BlueHDi", "Dizel", 120, 60)], "Van"),
    M("Berlingo III", "K9", 2018, 2026, [E("1.2 PureTech", "Benzin", 110, 60), E("1.5 BlueHDi", "Dizel", 130, 60), E("ë-Berlingo", "Elektrik", 136, 0)], "Van"),
    M("Xsara Picasso", "N68", 2000, 2010, [E("1.6", "Benzin", 95, 55), E("1.8", "Benzin", 117, 55), E("1.6 HDi", "Dizel", 110, 55), E("2.0 HDi", "Dizel", 90, 55)], "MPV"),
    M("C3 Picasso", "SH", 2009, 2017, [E("1.4 VTi", "Benzin", 95, 50), E("1.6 VTi", "Benzin", 120, 50), E("1.6 HDi", "Dizel", 92, 50), E("1.6 e-HDi", "Dizel", 115, 50)], "MPV"),
    M("C4 Picasso I", "UD", 2007, 2013, [E("1.6 VTi", "Benzin", 120, 60), E("1.6 THP", "Benzin", 156, 60), E("1.6 HDi", "Dizel", 110, 60), E("2.0 HDi", "Dizel", 138, 60)], "MPV"),
    M("C4 Picasso II", "3D", 2013, 2018, [E("1.2 PureTech", "Benzin", 130, 55), E("1.6 THP", "Benzin", 165, 55), E("1.6 BlueHDi", "Dizel", 120, 55), E("2.0 BlueHDi", "Dizel", 150, 55)], "MPV"),
    M("Grand C4 Picasso", "3D", 2013, 2018, [E("1.2 PureTech", "Benzin", 130, 55), E("1.6 THP", "Benzin", 165, 55), E("1.6 BlueHDi", "Dizel", 120, 55), E("2.0 BlueHDi", "Dizel", 150, 55)], "MPV"),
    M("Jumpy", "V", 2000, 2006, [E("1.9 D", "Dizel", 70, 80), E("2.0 HDi", "Dizel", 94, 80), E("1.6", "Benzin", 90, 80)], "Van"),
    M("Jumpy II", "V", 2007, 2016, [E("2.0 HDi", "Dizel", 120, 80), E("1.6 HDi", "Dizel", 90, 80)], "Van"),
    M("Jumpy III", "V", 2016, 2026, [E("2.0 BlueHDi", "Dizel", 150, 70), E("2.0 BlueHDi 180", "Dizel", 180, 70), E("ë-Jumpy", "Elektrik", 136, 0)], "Van"),
    M("Jumper", "230", 2000, 2006, [E("2.0", "Benzin", 110, 90), E("2.0 HDi", "Dizel", 90, 90), E("2.8 HDi", "Dizel", 128, 90)], "Van"),
    M("Jumper II", "250", 2006, 2026, [E("2.2 HDi", "Dizel", 120, 90), E("2.2 BlueHDi", "Dizel", 140, 90), E("3.0 HDi", "Dizel", 177, 90), E("ë-Jumper", "Elektrik", 120, 0)], "Van"),
]))

# ============================ DS ============================================
GROUPS.append(("DS", "VF7", [
    M("DS3", "SA", 2010, 2019, [E("1.2 PureTech", "Benzin", 82, 50), E("1.6 THP", "Benzin", 156, 50), E("1.6 e-HDi", "Dizel", 115, 50)], "Hatchback"),
    M("DS3 Crossback", "D34", 2018, 2026, [E("1.2 PureTech", "Benzin", 100, 44), E("1.5 BlueHDi", "Dizel", 130, 44), E("ë-DS3", "Elektrik", 136, 0)], "SUV"),
    M("DS4", "NX", 2011, 2018, [E("1.6 VTi", "Benzin", 120, 60), E("1.6 THP", "Benzin", 165, 60), E("1.6 e-HDi", "Dizel", 115, 60), E("2.0 BlueHDi", "Dizel", 163, 60)], "Hatchback"),
    M("DS4 II", "D41", 2021, 2026, [E("1.2 PureTech", "Benzin", 130, 55), E("1.5 BlueHDi", "Dizel", 130, 55), E("1.6 E-Tense", "Hibrit", 225, 55)], "Hatchback"),
    M("DS5", "KF", 2011, 2018, [E("1.6 THP", "Benzin", 156, 60), E("1.6 e-HDi", "Dizel", 115, 60), E("2.0 BlueHDi", "Dizel", 180, 60), E("2.0 Hybrid4", "Hibrit", 200, 60)], "Hatchback"),
    M("DS7 Crossback", "X74", 2017, 2026, [E("1.2 PureTech", "Benzin", 130, 55), E("1.6 PureTech", "Benzin", 225, 55), E("1.5 BlueHDi", "Dizel", 130, 55), E("1.6 E-Tense", "Hibrit", 300, 55)], "SUV"),
    M("DS9", "X83", 2020, 2026, [E("1.6 PureTech", "Benzin", 225, 60), E("1.6 E-Tense", "Hibrit", 250, 60)], "Sedan"),
]))

# ============================ FIAT ==========================================
GROUPS.append(("Fiat", "ZFA", [
    M("Panda II", "169", 2003, 2012, [E("1.1", "Benzin", 54, 35), E("1.2", "Benzin", 60, 35), E("1.4", "Benzin", 100, 35), E("1.3 Multijet", "Dizel", 70, 35), E("1.2 LPG", "LPG", 60, 35)], "Hatchback"),
    M("Panda III", "319", 2012, 2026, [E("1.2", "Benzin", 69, 37), E("0.9 TwinAir", "Benzin", 85, 37), E("1.3 Multijet", "Dizel", 75, 37), E("1.2 EasyPower LPG", "LPG", 69, 37), E("Panda Hybrid", "Hibrit", 70, 37)], "Hatchback"),
    M("Punto II", "188", 2000, 2010, [E("1.2", "Benzin", 60, 47), E("1.4", "Benzin", 95, 47), E("1.3 Multijet", "Dizel", 70, 47), E("1.9 JTD", "Dizel", 80, 47)], "Hatchback"),
    M("Grande Punto", "199", 2005, 2012, [E("1.2", "Benzin", 65, 45), E("1.4", "Benzin", 77, 45), E("1.4 T-Jet", "Benzin", 120, 45), E("1.3 Multijet", "Dizel", 75, 45), E("1.6 Multijet", "Dizel", 120, 45)], "Hatchback"),
    M("Punto Evo", "199", 2009, 2018, [E("1.2", "Benzin", 65, 45), E("1.4", "Benzin", 77, 45), E("1.4 MultiAir", "Benzin", 135, 45), E("1.3 Multijet", "Dizel", 75, 45), E("1.6 Multijet", "Dizel", 120, 45)], "Hatchback"),
    M("500", "312", 2007, 2026, [E("1.2", "Benzin", 69, 35), E("0.9 TwinAir", "Benzin", 85, 35), E("1.3 Multijet", "Dizel", 75, 35), E("1.2 LPG", "LPG", 69, 35), E("500e", "Elektrik", 118, 0)], "Hatchback"),
    M("500X", "334", 2014, 2026, [E("1.0 FireFly", "Benzin", 120, 48), E("1.3 FireFly", "Benzin", 150, 48), E("1.6 E-Torq", "Benzin", 110, 48), E("1.3 Multijet", "Dizel", 95, 48), E("1.6 Multijet", "Dizel", 120, 48)], "SUV"),
    M("500L", "330", 2012, 2022, [E("1.4", "Benzin", 95, 50), E("0.9 TwinAir", "Benzin", 105, 50), E("1.3 Multijet", "Dizel", 85, 50), E("1.6 Multijet", "Dizel", 120, 50)], "MPV"),
    M("Bravo", "198", 2007, 2014, [E("1.4", "Benzin", 90, 58), E("1.4 T-Jet", "Benzin", 120, 58), E("1.6 Multijet", "Dizel", 105, 58), E("2.0 Multijet", "Dizel", 165, 58)], "Hatchback"),
    M("Brava", "182", 2000, 2002, [E("1.2", "Benzin", 80, 60), E("1.6", "Benzin", 103, 60), E("1.8", "Benzin", 113, 60), E("1.9 JTD", "Dizel", 100, 60)], "Hatchback"),
    M("Stilo", "192", 2001, 2010, [E("1.2", "Benzin", 80, 58), E("1.6", "Benzin", 103, 58), E("1.8", "Benzin", 133, 58), E("1.9 JTD", "Dizel", 115, 58), E("2.4 Abarth", "Benzin", 170, 58)], "Hatchback"),
    M("Tipo I", "356", 2015, 2026, [E("1.4", "Benzin", 95, 50), E("1.4 T-Jet", "Benzin", 120, 50), E("1.6 E-Torq", "Benzin", 110, 50), E("1.6 Multijet", "Dizel", 120, 50), E("1.4 LPG", "LPG", 95, 50)], "Sedan"),
    M("Croma", "194", 2005, 2010, [E("1.8", "Benzin", 140, 62), E("2.2", "Benzin", 147, 62), E("1.9 Multijet", "Dizel", 120, 62), E("2.4 Multijet", "Dizel", 200, 62)], "Sedan"),
    M("Doblo", "263", 2010, 2026, [E("1.4", "Benzin", 95, 60), E("1.6 Multijet", "Dizel", 105, 60), E("2.0 Multijet", "Dizel", 135, 60), E("1.4 T-Jet LPG", "LPG", 120, 60)], "Van"),
    M("Ducato", "250", 2006, 2026, [E("2.3 Multijet", "Dizel", 130, 90), E("2.3 Multijet 180", "Dizel", 180, 90), E("3.0 Multijet", "Dizel", 177, 90), E("e-Ducato", "Elektrik", 122, 0)], "Van"),
    M("Qubo", "225", 2008, 2019, [E("1.4", "Benzin", 73, 45), E("1.3 Multijet", "Dizel", 75, 45)], "MPV"),
    M("Freemont", "345", 2011, 2016, [E("2.0 Multijet", "Dizel", 140, 70), E("2.0 Multijet 170", "Dizel", 170, 70), E("3.6 V6", "Benzin", 280, 70)], "SUV"),
    M("Sedici", "189", 2006, 2014, [E("1.6", "Benzin", 107, 50), E("1.9 Multijet", "Dizel", 120, 50), E("2.0 Multijet", "Dizel", 135, 50)], "SUV"),
]))

# ============================ ALFA ROMEO ====================================
GROUPS.append(("Alfa Romeo", "ZAR", [
    M("147", "937", 2000, 2010, [E("1.6 TS", "Benzin", 120, 60), E("2.0 TS", "Benzin", 150, 60), E("3.2 V6 GTA", "Benzin", 250, 60), E("1.9 JTD", "Dizel", 115, 60), E("1.9 JTDm", "Dizel", 150, 60)], "Hatchback"),
    M("156", "932", 2000, 2005, [E("1.6 TS", "Benzin", 120, 63), E("1.8 TS", "Benzin", 140, 63), E("2.0 TS", "Benzin", 155, 63), E("2.5 V6", "Benzin", 192, 63), E("1.9 JTD", "Dizel", 115, 63), E("2.4 JTD", "Dizel", 150, 63)], "Sedan"),
    M("159", "939", 2005, 2011, [E("1.8 MPI", "Benzin", 140, 70), E("1.9 JTS", "Benzin", 160, 70), E("2.2 JTS", "Benzin", 185, 70), E("1.9 JTDm", "Dizel", 120, 70), E("2.4 JTDm", "Dizel", 200, 70)], "Sedan"),
    M("Giulietta", "940", 2010, 2020, [E("1.4 TB", "Benzin", 120, 60), E("1.4 TB MultiAir", "Benzin", 170, 60), E("1.6 JTDm", "Dizel", 105, 60), E("2.0 JTDm", "Dizel", 170, 60)], "Hatchback"),
    M("MiTo", "955", 2008, 2018, [E("1.4", "Benzin", 78, 45), E("1.4 TB", "Benzin", 135, 45), E("1.4 MultiAir", "Benzin", 170, 45), E("1.3 JTDm", "Dizel", 95, 45), E("1.6 JTDm", "Dizel", 120, 45)], "Hatchback"),
    M("Giulia", "952", 2016, 2026, [E("2.0 Turbo", "Benzin", 200, 58), E("2.0 Turbo 280", "Benzin", 280, 58), E("2.2 JTDm", "Dizel", 160, 58), E("2.2 JTDm 210", "Dizel", 210, 58), E("2.9 V6 Quadrifoglio", "Benzin", 510, 58)], "Sedan"),
    M("Stelvio", "949", 2017, 2026, [E("2.0 Turbo", "Benzin", 200, 64), E("2.0 Turbo 280", "Benzin", 280, 64), E("2.2 JTDm", "Dizel", 190, 64), E("2.9 V6 Quadrifoglio", "Benzin", 510, 64)], "SUV"),
    M("Tonale", "965", 2022, 2026, [E("1.5 Hybrid", "Hibrit", 160, 55), E("1.3 PHEV", "Hibrit", 280, 55), E("1.6 Diesel", "Dizel", 130, 55)], "SUV"),
    M("Brera", "939", 2006, 2010, [E("2.2 JTS", "Benzin", 185, 70), E("3.2 V6", "Benzin", 260, 70), E("2.4 JTDm", "Dizel", 210, 70)], "Coupe"),
    M("Spider", "939", 2006, 2010, [E("2.2 JTS", "Benzin", 185, 70), E("3.2 V6", "Benzin", 260, 70)], "Roadster"),
    M("4C", "960", 2013, 2020, [E("1.75 TBi", "Benzin", 240, 40)], "Coupe"),
]))

# ============================ LANCIA ========================================
GROUPS.append(("Lancia", "ZLA", [
    M("Ypsilon II", "843", 2003, 2011, [E("1.2", "Benzin", 60, 40), E("1.4", "Benzin", 95, 40), E("1.3 Multijet", "Dizel", 70, 40)], "Hatchback"),
    M("Ypsilon III", "846", 2011, 2026, [E("0.9 TwinAir", "Benzin", 85, 40), E("1.2", "Benzin", 69, 40), E("1.3 Multijet", "Dizel", 95, 40), E("1.2 LPG", "LPG", 69, 40)], "Hatchback"),
    M("Musa", "350", 2004, 2012, [E("1.4", "Benzin", 77, 47), E("1.4 16V", "Benzin", 95, 47), E("1.3 Multijet", "Dizel", 70, 47)], "MPV"),
    M("Delta III", "844", 2008, 2014, [E("1.4 T-Jet", "Benzin", 120, 58), E("1.4 MultiAir", "Benzin", 140, 58), E("1.6 Multijet", "Dizel", 120, 58), E("2.0 Multijet", "Dizel", 165, 58)], "Hatchback"),
    M("Phedra", "179", 2002, 2010, [E("2.0 16V", "Benzin", 136, 80), E("2.0 JTD", "Dizel", 109, 80), E("2.2 JTD", "Dizel", 128, 80)], "MPV"),
]))
