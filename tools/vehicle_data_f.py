# -*- coding: utf-8 -*-
"""Land Rover, Jaguar, Jeep, Dodge, Chrysler, Cadillac, Chevrolet, Lada,
Saab, Rover, Alpine, Bentley, Maserati, Ferrari, Lamborghini."""

from vehicle_data_common import E, M

GROUPS = []

# ============================ LAND ROVER ====================================
GROUPS.append(("Land Rover", "SAL", [
    M("Defender 90/110", "L316", 2000, 2016, [E("2.2 TDCi", "Dizel", 122, 60), E("2.4 TDCi", "Dizel", 122, 60), E("2.5 Td5", "Dizel", 122, 60)], "SUV"),
    M("Defender L663", "L663", 2020, 2026, [E("2.0 P300", "Benzin", 300, 90), E("3.0 P400", "Benzin", 400, 90), E("3.0 D300", "Dizel", 300, 90), E("5.0 V8", "Benzin", 525, 90)], "SUV"),
    M("Discovery II", "L318", 2000, 2004, [E("2.5 Td5", "Dizel", 137, 95), E("4.0 V8", "Benzin", 185, 95)], "SUV"),
    M("Discovery III", "L319", 2004, 2009, [E("2.7 TDV6", "Dizel", 190, 85), E("4.4 V8", "Benzin", 299, 85)], "SUV"),
    M("Discovery IV", "L319", 2009, 2016, [E("3.0 TDV6", "Dizel", 245, 82), E("5.0 V8", "Benzin", 375, 82), E("2.7 TDV6", "Dizel", 190, 82)], "SUV"),
    M("Discovery V", "L462", 2016, 2026, [E("2.0 SD4", "Dizel", 240, 77), E("3.0 TD6", "Dizel", 258, 77), E("3.0 Si6", "Benzin", 340, 77)], "SUV"),
    M("Discovery Sport", "L550", 2014, 2026, [E("2.0 TD4", "Dizel", 150, 54), E("2.0 TD4 180", "Dizel", 180, 54), E("2.0 Si4", "Benzin", 240, 54), E("1.5 P300e PHEV", "Hibrit", 309, 54)], "SUV"),
    M("Freelander", "L314", 2000, 2006, [E("1.8", "Benzin", 117, 59), E("2.0 Td4", "Dizel", 112, 59), E("2.5 V6", "Benzin", 177, 59)], "SUV"),
    M("Freelander 2", "L359", 2006, 2014, [E("2.2 TD4", "Dizel", 160, 68), E("3.2 i6", "Benzin", 233, 70)], "SUV"),
    M("Range Rover III", "L322", 2002, 2012, [E("3.0 TD6", "Dizel", 177, 100), E("4.4 V8", "Benzin", 299, 100), E("4.2 V8 SC", "Benzin", 396, 100), E("3.6 TDV8", "Dizel", 272, 100)], "SUV"),
    M("Range Rover IV", "L405", 2013, 2021, [E("3.0 TDV6", "Dizel", 258, 86), E("4.4 SDV8", "Dizel", 340, 86), E("5.0 V8 SC", "Benzin", 510, 86), E("2.0 P400e PHEV", "Hibrit", 404, 86)], "SUV"),
    M("Range Rover V", "L460", 2021, 2026, [E("3.0 D300", "Dizel", 300, 80), E("4.4 V8 P530", "Benzin", 530, 80), E("3.0 P460e PHEV", "Hibrit", 460, 80)], "SUV"),
    M("Range Rover Sport I", "L320", 2005, 2013, [E("2.7 TDV6", "Dizel", 190, 84), E("3.6 TDV8", "Dizel", 272, 84), E("4.4 V8", "Benzin", 299, 84), E("5.0 V8 SC", "Benzin", 510, 84)], "SUV"),
    M("Range Rover Sport II", "L494", 2013, 2022, [E("3.0 TDV6", "Dizel", 258, 80), E("4.4 SDV8", "Dizel", 340, 80), E("5.0 V8 SC", "Benzin", 510, 80), E("2.0 P400e", "Hibrit", 404, 80)], "SUV"),
    M("Range Rover Sport III", "L461", 2022, 2026, [E("3.0 D300", "Dizel", 300, 75), E("4.4 V8 P530", "Benzin", 530, 75), E("3.0 P460e", "Hibrit", 460, 75)], "SUV"),
    M("Range Rover Evoque I", "L538", 2011, 2018, [E("2.2 SD4", "Dizel", 190, 57), E("2.0 Si4", "Benzin", 240, 57), E("2.2 eD4", "Dizel", 150, 57)], "SUV"),
    M("Range Rover Evoque II", "L551", 2018, 2026, [E("2.0 D150", "Dizel", 150, 54), E("2.0 P250", "Benzin", 249, 54), E("1.5 P300e", "Hibrit", 309, 54)], "SUV"),
    M("Range Rover Velar", "L560", 2017, 2026, [E("2.0 D180", "Dizel", 180, 66), E("3.0 D300", "Dizel", 300, 66), E("2.0 P250", "Benzin", 250, 66), E("3.0 P400", "Hibrit", 400, 66)], "SUV"),
]))

# ============================ JAGUAR ========================================
GROUPS.append(("Jaguar", "SAJ", [
    M("X-Type", "X400", 2001, 2009, [E("2.0 V6", "Benzin", 156, 61), E("2.5 V6", "Benzin", 196, 61), E("3.0 V6", "Benzin", 231, 61), E("2.0 D", "Dizel", 130, 61), E("2.2 D", "Dizel", 155, 61)], "Sedan"),
    M("S-Type", "X200", 2000, 2008, [E("2.5 V6", "Benzin", 201, 69), E("3.0 V6", "Benzin", 243, 69), E("4.2 V8", "Benzin", 300, 69), E("2.7 V6 D", "Dizel", 207, 69)], "Sedan"),
    M("XJ X350", "X350", 2003, 2009, [E("3.0 V6", "Benzin", 240, 85), E("4.2 V8", "Benzin", 300, 85), E("2.7 V6 D", "Dizel", 207, 85)], "Sedan"),
    M("XJ X351", "X351", 2010, 2019, [E("3.0 V6 SC", "Benzin", 340, 82), E("5.0 V8 SC", "Benzin", 510, 82), E("3.0 V6 D", "Dizel", 275, 82)], "Sedan"),
    M("XF X250", "X250", 2008, 2015, [E("2.0", "Benzin", 240, 70), E("3.0 V6", "Benzin", 340, 70), E("2.2 D", "Dizel", 190, 70), E("3.0 V6 D", "Dizel", 275, 70)], "Sedan"),
    M("XF X260", "X260", 2015, 2026, [E("2.0 P250", "Benzin", 250, 66), E("2.0 D200", "Dizel", 200, 66), E("3.0 D300", "Dizel", 300, 66)], "Sedan"),
    M("XE", "X760", 2015, 2026, [E("2.0 P200", "Benzin", 200, 62), E("2.0 P300", "Benzin", 300, 62), E("2.0 D180", "Dizel", 180, 62), E("3.0 V6 S", "Benzin", 380, 62)], "Sedan"),
    M("F-Type", "X152", 2013, 2026, [E("2.0 P300", "Benzin", 300, 70), E("3.0 V6 S", "Benzin", 380, 70), E("5.0 V8 R", "Benzin", 550, 70)], "Coupe"),
    M("E-Pace", "X540", 2017, 2026, [E("2.0 P200", "Benzin", 200, 62), E("2.0 P250", "Benzin", 249, 62), E("2.0 D180", "Dizel", 180, 62), E("1.5 P300e", "Hibrit", 309, 62)], "SUV"),
    M("F-Pace", "X761", 2016, 2026, [E("2.0 P250", "Benzin", 250, 82), E("3.0 P400", "Hibrit", 400, 82), E("2.0 D200", "Dizel", 200, 82), E("5.0 V8 SVR", "Benzin", 550, 82)], "SUV"),
    M("I-Pace", "X590", 2018, 2026, [E("I-Pace EV400", "Elektrik", 400, 0)], "SUV"),
]))

# ============================ JEEP ==========================================
GROUPS.append(("Jeep", "1J4", [
    M("Wrangler TJ", "TJ", 2000, 2006, [E("2.4", "Benzin", 147, 72), E("4.0", "Benzin", 190, 72), E("2.5 CRD", "Dizel", 143, 72)], "SUV"),
    M("Wrangler JK", "JK", 2007, 2018, [E("3.6 V6", "Benzin", 284, 85), E("2.8 CRD", "Dizel", 200, 85)], "SUV"),
    M("Wrangler JL", "JL", 2018, 2026, [E("2.0 Turbo", "Benzin", 272, 81), E("3.6 V6", "Benzin", 284, 81), E("2.2 CRD", "Dizel", 200, 81), E("4xe PHEV", "Hibrit", 380, 81)], "SUV"),
    M("Cherokee KJ", "KJ", 2002, 2007, [E("2.4", "Benzin", 150, 77), E("3.7 V6", "Benzin", 211, 77), E("2.5 CRD", "Dizel", 143, 77), E("2.8 CRD", "Dizel", 163, 77)], "SUV"),
    M("Cherokee KK", "KK", 2008, 2013, [E("3.7 V6", "Benzin", 213, 74), E("2.8 CRD", "Dizel", 177, 74)], "SUV"),
    M("Cherokee KL", "KL", 2014, 2023, [E("2.4", "Benzin", 177, 60), E("3.2 V6", "Benzin", 272, 60), E("2.2 CRD", "Dizel", 185, 60)], "SUV"),
    M("Grand Cherokee WJ", "WJ", 2000, 2005, [E("4.0", "Benzin", 190, 78), E("4.7 V8", "Benzin", 230, 78), E("2.7 CRD", "Dizel", 163, 78), E("3.1 TD", "Dizel", 138, 78)], "SUV"),
    M("Grand Cherokee WK", "WK", 2005, 2010, [E("3.7 V6", "Benzin", 214, 78), E("5.7 V8", "Benzin", 326, 78), E("3.0 CRD", "Dizel", 218, 78)], "SUV"),
    M("Grand Cherokee WK2", "WK2", 2011, 2022, [E("3.6 V6", "Benzin", 286, 93), E("5.7 V8", "Benzin", 352, 93), E("3.0 CRD", "Dizel", 241, 93)], "SUV"),
    M("Grand Cherokee WL", "WL", 2021, 2026, [E("3.6 V6", "Benzin", 293, 87), E("5.7 V8", "Benzin", 357, 87), E("2.0 4xe", "Hibrit", 380, 87)], "SUV"),
    M("Compass", "MK49", 2007, 2017, [E("2.0", "Benzin", 156, 51), E("2.4", "Benzin", 170, 51), E("2.0 CRD", "Dizel", 140, 51), E("2.2 CRD", "Dizel", 163, 51)], "SUV"),
    M("Compass II", "MP", 2017, 2026, [E("1.3 T4", "Benzin", 150, 55), E("1.5 T4", "Benzin", 160, 55), E("1.6 D", "Dizel", 120, 55), E("1.3 PHEV", "Hibrit", 240, 55)], "SUV"),
    M("Renegade", "BU", 2014, 2026, [E("1.0 T3", "Benzin", 120, 48), E("1.3 T4", "Benzin", 150, 48), E("1.6 D", "Dizel", 120, 48), E("1.3 PHEV", "Hibrit", 240, 48)], "SUV"),
    M("Patriot", "MK74", 2007, 2017, [E("2.0", "Benzin", 156, 51), E("2.4", "Benzin", 170, 51), E("2.0 CRD", "Dizel", 140, 51)], "SUV"),
    M("Avenger", "J2", 2023, 2026, [E("1.2 Turbo", "Benzin", 100, 44), E("1.2 MHEV", "Hibrit", 100, 44), E("Avenger EV", "Elektrik", 156, 0)], "SUV"),
]))

# ============================ DODGE =========================================
GROUPS.append(("Dodge", "1B3", [
    M("Caliber", "PM", 2006, 2012, [E("1.8", "Benzin", 150, 51), E("2.0", "Benzin", 156, 51), E("2.4", "Benzin", 172, 51), E("2.0 CRD", "Dizel", 140, 51)], "Hatchback"),
    M("Journey", "JC", 2008, 2020, [E("2.4", "Benzin", 173, 78), E("3.6 V6", "Benzin", 287, 78), E("2.0 CRD", "Dizel", 140, 78)], "SUV"),
    M("Nitro", "KA", 2007, 2012, [E("3.7 V6", "Benzin", 210, 74), E("2.8 CRD", "Dizel", 177, 74)], "SUV"),
    M("Challenger", "LC", 2008, 2026, [E("3.6 V6", "Benzin", 305, 70), E("5.7 V8", "Benzin", 375, 70), E("6.2 V8 Hellcat", "Benzin", 707, 70)], "Coupe"),
    M("Charger", "LD", 2005, 2026, [E("3.6 V6", "Benzin", 292, 70), E("5.7 V8", "Benzin", 370, 70), E("6.2 V8 Hellcat", "Benzin", 707, 70)], "Sedan"),
    M("Durango", "WD", 2011, 2026, [E("3.6 V6", "Benzin", 293, 93), E("5.7 V8", "Benzin", 360, 93), E("6.2 V8 Hellcat", "Benzin", 710, 93)], "SUV"),
]))

# ============================ CHRYSLER ======================================
GROUPS.append(("Chrysler", "1C3", [
    M("PT Cruiser", "PT", 2000, 2010, [E("1.6", "Benzin", 116, 57), E("2.0", "Benzin", 141, 57), E("2.4", "Benzin", 150, 57), E("2.2 CRD", "Dizel", 121, 57)], "MPV"),
    M("Sebring", "JS", 2007, 2010, [E("2.0", "Benzin", 156, 64), E("2.4", "Benzin", 173, 64), E("2.7 V6", "Benzin", 186, 64)], "Sedan"),
    M("300C", "LX", 2004, 2010, [E("2.7 V6", "Benzin", 193, 72), E("3.5 V6", "Benzin", 249, 72), E("5.7 V8 HEMI", "Benzin", 340, 72), E("3.0 CRD", "Dizel", 218, 72)], "Sedan"),
    M("300C II", "LD", 2011, 2026, [E("3.6 V6", "Benzin", 292, 70), E("5.7 V8", "Benzin", 363, 70), E("3.0 CRD", "Dizel", 239, 70)], "Sedan"),
    M("Voyager", "RT", 2008, 2016, [E("3.6 V6", "Benzin", 283, 76), E("2.8 CRD", "Dizel", 163, 76)], "MPV"),
]))

# ============================ CADILLAC ======================================
GROUPS.append(("Cadillac", "1G6", [
    M("CTS", "GMX320", 2003, 2007, [E("2.8 V6", "Benzin", 215, 66), E("3.6 V6", "Benzin", 255, 66), E("5.7 V8", "Benzin", 400, 66)], "Sedan"),
    M("CTS II", "GMX322", 2008, 2014, [E("3.0 V6", "Benzin", 276, 66), E("3.6 V6", "Benzin", 304, 66), E("6.2 V8 CTS-V", "Benzin", 564, 66)], "Sedan"),
    M("SRX", "GMT166", 2004, 2009, [E("3.6 V6", "Benzin", 255, 76), E("4.6 V8", "Benzin", 320, 76)], "SUV"),
    M("SRX II", "GMT168", 2010, 2016, [E("3.0 V6", "Benzin", 265, 79), E("3.6 V6", "Benzin", 308, 79)], "SUV"),
    M("XT4", "E2UB", 2018, 2026, [E("2.0 Turbo", "Benzin", 237, 61)], "SUV"),
    M("XT5", "C1UB", 2016, 2026, [E("2.0 Turbo", "Benzin", 250, 82), E("3.6 V6", "Benzin", 310, 82)], "SUV"),
    M("Escalade", "GMT800", 2002, 2006, [E("5.3 V8", "Benzin", 295, 98), E("6.0 V8", "Benzin", 345, 98)], "SUV"),
    M("Escalade", "GMT900", 2007, 2014, [E("6.2 V8", "Benzin", 409, 98)], "SUV"),
]))

# ============================ CHEVROLET =====================================
GROUPS.append(("Chevrolet", "1G1", [
    M("Aveo", "T200", 2002, 2006, [E("1.2", "Benzin", 72, 45), E("1.4", "Benzin", 94, 45), E("1.5", "Benzin", 84, 45)], "Sedan"),
    M("Aveo II", "T250", 2006, 2011, [E("1.2", "Benzin", 84, 46), E("1.4", "Benzin", 101, 46), E("1.5", "Benzin", 84, 46)], "Hatchback"),
    M("Cruze", "J300", 2009, 2016, [E("1.6", "Benzin", 113, 60), E("1.8", "Benzin", 141, 60), E("1.4 Turbo", "Benzin", 140, 60), E("2.0 CDTi", "Dizel", 163, 60)], "Sedan"),
    M("Captiva", "C100", 2006, 2011, [E("2.4", "Benzin", 136, 65), E("3.2 V6", "Benzin", 230, 65), E("2.0 CDTi", "Dizel", 150, 65)], "SUV"),
    M("Captiva II", "C140", 2011, 2018, [E("2.4", "Benzin", 167, 65), E("3.0 V6", "Benzin", 258, 65), E("2.2 CDTi", "Dizel", 184, 65)], "SUV"),
    M("Orlando", "J309", 2010, 2018, [E("1.8", "Benzin", 141, 64), E("2.0 CDTi", "Dizel", 163, 64)], "MPV"),
    M("Spark", "M300", 2009, 2015, [E("1.0", "Benzin", 68, 35), E("1.2", "Benzin", 82, 35)], "Hatchback"),
    M("Lacetti", "J200", 2002, 2009, [E("1.4", "Benzin", 94, 60), E("1.6", "Benzin", 109, 60), E("2.0 CDTi", "Dizel", 121, 60)], "Sedan"),
    M("Kalos", "T200", 2002, 2008, [E("1.2", "Benzin", 72, 45), E("1.4", "Benzin", 94, 45), E("1.5", "Benzin", 84, 45)], "Hatchback"),
    M("Malibu", "Epsilon", 2012, 2020, [E("1.5 Turbo", "Benzin", 160, 62), E("2.0 Turbo", "Benzin", 250, 62), E("2.4", "Benzin", 167, 62)], "Sedan"),
    M("Camaro V", "GMX521", 2010, 2015, [E("3.6 V6", "Benzin", 312, 72), E("6.2 V8 SS", "Benzin", 426, 72)], "Coupe"),
    M("Camaro VI", "GMX621", 2016, 2026, [E("2.0 Turbo", "Benzin", 275, 72), E("3.6 V6", "Benzin", 335, 72), E("6.2 V8 SS", "Benzin", 453, 72)], "Coupe"),
    M("Corvette C5", "C5", 2000, 2004, [E("5.7 V8", "Benzin", 350, 70)], "Coupe"),
    M("Corvette C6", "C6", 2005, 2013, [E("6.0 V8", "Benzin", 400, 70), E("7.0 V8 Z06", "Benzin", 505, 70)], "Coupe"),
    M("Corvette C7", "C7", 2014, 2019, [E("6.2 V8", "Benzin", 466, 70), E("6.2 V8 Z06", "Benzin", 659, 70)], "Coupe"),
    M("Corvette C8", "C8", 2020, 2026, [E("6.2 V8", "Benzin", 482, 70), E("6.2 V8 Z06", "Benzin", 679, 70)], "Coupe"),
    M("Silverado", "GMT800", 2000, 2006, [E("4.3 V6", "Benzin", 200, 98), E("5.3 V8", "Benzin", 295, 98), E("6.6 V8 D", "Dizel", 300, 98)], "Pickup"),
    M("Silverado", "T1XX", 2019, 2026, [E("2.7 Turbo", "Benzin", 310, 91), E("5.3 V8", "Benzin", 355, 91), E("6.6 V8 D", "Dizel", 401, 91)], "Pickup"),
    M("Volt", "G2", 2011, 2019, [E("1.4 Hybrid", "Hibrit", 150, 35), E("Volt EV", "Elektrik", 149, 0)], "Hatchback"),
    M("Bolt EV", "G2", 2017, 2026, [E("Bolt EV", "Elektrik", 200, 0), E("Bolt EUV", "Elektrik", 200, 0)], "Hatchback"),
]))

# ============================ LADA ==========================================
GROUPS.append(("Lada", "XTA", [
    M("Niva 4x4", "2121", 2000, 2026, [E("1.7", "Benzin", 83, 45), E("1.6", "Benzin", 80, 45)], "SUV"),
    M("Kalina", "1117", 2004, 2013, [E("1.4", "Benzin", 97, 50), E("1.6", "Benzin", 98, 50)], "Hatchback"),
    M("Priora", "2170", 2007, 2018, [E("1.6", "Benzin", 98, 50), E("1.8", "Benzin", 123, 50)], "Sedan"),
    M("Granta", "2190", 2011, 2026, [E("1.6", "Benzin", 87, 50), E("1.6 16V", "Benzin", 106, 50), E("1.8", "Benzin", 123, 50)], "Sedan"),
    M("Vesta", "2180", 2015, 2026, [E("1.6", "Benzin", 106, 55), E("1.8", "Benzin", 122, 55), E("1.5", "Benzin", 90, 55)], "Sedan"),
]))

# ============================ SAAB ==========================================
GROUPS.append(("Saab", "YS3", [
    M("9-3", "YS3D", 2000, 2003, [E("2.0 Turbo", "Benzin", 150, 58), E("2.0 T SE", "Benzin", 185, 58), E("2.3", "Benzin", 170, 58)], "Hatchback"),
    M("9-3 II", "YS3F", 2003, 2012, [E("1.8i", "Benzin", 122, 58), E("2.0 T", "Benzin", 175, 58), E("2.0 T 210", "Benzin", 210, 58), E("1.9 TiD", "Dizel", 120, 58), E("1.9 TTiD", "Dizel", 180, 58)], "Sedan"),
    M("9-5", "YS3E", 2000, 2009, [E("2.0 T", "Benzin", 150, 75), E("2.3 T", "Benzin", 185, 75), E("3.0 V6", "Benzin", 200, 75), E("2.2 TiD", "Dizel", 120, 75), E("3.0 TiD", "Dizel", 176, 75)], "Sedan"),
    M("9-2X", "GGA", 2004, 2006, [E("2.0i", "Benzin", 165, 60), E("2.5i", "Benzin", 173, 60)], "Estate"),
]))

# ============================ ROVER =========================================
GROUPS.append(("Rover", "SARR", [
    M("25", "RF", 2000, 2005, [E("1.4", "Benzin", 84, 50), E("1.6", "Benzin", 110, 50), E("1.8", "Benzin", 117, 50), E("2.0 TD", "Dizel", 101, 50)], "Hatchback"),
    M("45", "RJ", 2000, 2005, [E("1.4", "Benzin", 103, 55), E("1.6", "Benzin", 110, 55), E("1.8", "Benzin", 120, 55), E("2.0 V6", "Benzin", 150, 55), E("2.0 TD", "Dizel", 113, 55)], "Sedan"),
    M("75", "RJ", 2000, 2005, [E("1.8", "Benzin", 120, 65), E("2.0 V6", "Benzin", 150, 65), E("2.5 V6", "Benzin", 177, 65), E("2.0 CDTi", "Dizel", 131, 65)], "Sedan"),
    M("400", "HH-R", 2000, 2000, [E("1.4", "Benzin", 103, 55), E("1.6", "Benzin", 110, 55), E("2.0 TD", "Dizel", 105, 55)], "Sedan"),
    M("600", "RH", 2000, 2005, [E("1.8", "Benzin", 120, 65), E("2.0", "Benzin", 131, 65), E("2.0 Ti", "Benzin", 150, 65), E("2.0 TD", "Dizel", 105, 65)], "Sedan"),
    M("800", "Rover 800", 2000, 2005, [E("2.0", "Benzin", 131, 65), E("2.5 V6", "Benzin", 177, 65), E("2.5 V6 Vitesse", "Benzin", 197, 65)], "Sedan"),
]))

# ============================ ALPINE ========================================
GROUPS.append(("Alpine", "VF1", [
    M("A110", "A110", 2017, 2026, [E("1.8 Turbo", "Benzin", 252, 45), E("A110 S", "Benzin", 300, 45), E("A110 R", "Benzin", 300, 45)], "Coupe"),
]))

# ============================ MASERATI ======================================
GROUPS.append(("Maserati", "ZAM", [
    M("Ghibli", "M157", 2013, 2026, [E("3.0 V6", "Benzin", 350, 80), E("3.0 V6 S", "Benzin", 410, 80), E("3.0 V6 D", "Dizel", 275, 80)], "Sedan"),
    M("Quattroporte", "M156", 2004, 2012, [E("4.2 V8", "Benzin", 400, 90), E("4.7 V8 S", "Benzin", 430, 90)], "Sedan"),
    M("Levante", "M161", 2016, 2026, [E("3.0 V6", "Benzin", 350, 80), E("3.0 V6 S", "Benzin", 430, 80), E("3.0 V6 D", "Dizel", 275, 80)], "SUV"),
    M("Grecale", "M182", 2022, 2026, [E("2.0 MHEV", "Hibrit", 300, 64), E("3.0 V6 Trofeo", "Benzin", 530, 64), E("Grecale Folgore EV", "Elektrik", 557, 0)], "SUV"),
]))

# ============================ FERRARI =======================================
GROUPS.append(("Ferrari", "ZFF", [
    M("360 Modena", "F131", 2000, 2005, [E("3.6 V8", "Benzin", 400, 95)], "Coupe"),
    M("F430", "F131", 2005, 2009, [E("4.3 V8", "Benzin", 490, 95)], "Coupe"),
    M("458 Italia", "F142", 2009, 2015, [E("4.5 V8", "Benzin", 570, 86)], "Coupe"),
    M("488 GTB", "F142M", 2015, 2019, [E("3.9 V8 Twin Turbo", "Benzin", 670, 78)], "Coupe"),
    M("F8 Tributo", "F142M", 2019, 2023, [E("3.9 V8 Twin Turbo", "Benzin", 720, 78)], "Coupe"),
    M("Roma", "F169", 2020, 2026, [E("3.9 V8 Twin Turbo", "Benzin", 620, 80)], "Coupe"),
    M("Portofino", "F164", 2017, 2026, [E("3.9 V8 Twin Turbo", "Benzin", 600, 80)], "Roadster"),
    M("California", "F149", 2008, 2014, [E("4.3 V8", "Benzin", 460, 78)], "Roadster"),
    M("SF90 Stradale", "F173", 2019, 2026, [E("4.0 V8 PHEV", "Hibrit", 1000, 68)], "Coupe"),
]))

# ============================ LAMBORGHINI ===================================
GROUPS.append(("Lamborghini", "ZHW", [
    M("Murcielago", "L147", 2001, 2010, [E("6.2 V12", "Benzin", 580, 100), E("6.5 V12 LP640", "Benzin", 640, 100)], "Coupe"),
    M("Gallardo", "L140", 2003, 2013, [E("5.0 V10", "Benzin", 500, 90), E("5.2 V10 LP560", "Benzin", 560, 90)], "Coupe"),
    M("Huracan", "LB724", 2014, 2026, [E("5.2 V10", "Benzin", 610, 80), E("5.2 V10 Performante", "Benzin", 640, 80), E("5.2 V10 STO", "Benzin", 640, 80)], "Coupe"),
    M("Aventador", "LB834", 2011, 2022, [E("6.5 V12", "Benzin", 700, 90), E("6.5 V12 SVJ", "Benzin", 770, 90)], "Coupe"),
    M("Urus", "LB736", 2018, 2026, [E("4.0 V8 Twin Turbo", "Benzin", 650, 85), E("Urus S", "Benzin", 666, 85), E("Urus Performante", "Benzin", 666, 85)], "SUV"),
    M("Revuelto", "LB744", 2023, 2026, [E("6.5 V12 PHEV", "Hibrit", 1015, 80)], "Coupe"),
]))

# ============================ BENTLEY =======================================
GROUPS.append(("Bentley", "SCB", [
    M("Continental GT", "3W", 2003, 2011, [E("6.0 W12", "Benzin", 560, 90), E("4.0 V8", "Benzin", 507, 90)], "Coupe"),
    M("Continental GT II", "3W", 2011, 2018, [E("6.0 W12", "Benzin", 575, 90), E("4.0 V8", "Benzin", 507, 90)], "Coupe"),
    M("Continental GT III", "GT", 2018, 2026, [E("6.0 W12", "Benzin", 635, 90), E("4.0 V8", "Benzin", 550, 90), E("4.0 V8 PHEV", "Hibrit", 680, 75)], "Coupe"),
    M("Flying Spur", "3Y", 2005, 2019, [E("6.0 W12", "Benzin", 560, 90), E("4.0 V8", "Benzin", 507, 90)], "Sedan"),
    M("Flying Spur II", "BFS", 2019, 2026, [E("6.0 W12", "Benzin", 635, 90), E("4.0 V8 PHEV", "Hibrit", 544, 75)], "Sedan"),
    M("Bentayga", "4V", 2015, 2026, [E("6.0 W12", "Benzin", 608, 85), E("4.0 V8", "Benzin", 550, 85), E("3.0 V6 PHEV", "Hibrit", 449, 75)], "SUV"),
]))
