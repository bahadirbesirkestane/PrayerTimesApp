"""Cihaz içi vakit hesabını (Diyanet modeli) bir Diyanet tablosuyla karşılaştırır.

Kullanım: python -I tools/kalibrasyon.py <vakit_dosyasi.txt> [enlem] [boylam]
Dosya formatı: ggaayy SS:DD x6 (İmsak Güneş Öğle İkindi Akşam Yatsı)

Model (2024-2026 Sakarya verisiyle doğrulandı):
- Güneş konumu (deklinasyon, zaman denklemi) günün 00:00 UT anı için bir kez hesaplanır
- İmsak -18°, Güneş/Akşam -0.833°, Yatsı -17°, İkindi: gölge = 1 x boy + öğle gölgesi
- Temkin (dk): İmsak 0, Güneş -7, Öğle +5, İkindi +4, Akşam +7, Yatsı 0
Android uygulamasındaki PrayerCalc.kt bu dosyanın birebir karşılığıdır.
"""
import math
import sys
from collections import Counter
from datetime import date

NAMES = ["imsak", "gunes", "ogle", "ikindi", "aksam", "yatsi"]
TEMKIN = [0, -7, 5, 4, 7, 0]
# (imsak, ufuk, yatsı yüksekliği, dakika payı); PrayerCalc.kt içindeki Yontem ile aynı (ADR-028)
DIYANET = (-18, -0.833, -17, TEMKIN)
SULEYMANIYE = (-9, -1, -9, [-0.5, -0.5, 0.5, 0.5, 0.5, 0.5, -0.5])


def julian(y, m, d):
    if m <= 2:
        y -= 1
        m += 12
    a = y // 100
    b = 2 - a + a // 4
    return math.floor(365.25 * (y + 4716)) + math.floor(30.6001 * (m + 1)) + d + b - 1524.5


def sun_position(jd):
    d = jd - 2451545.0
    g = math.radians((357.529 + 0.98560028 * d) % 360)
    q = (280.459 + 0.98564736 * d) % 360
    L = math.radians((q + 1.915 * math.sin(g) + 0.020 * math.sin(2 * g)) % 360)
    e = math.radians(23.439 - 0.00000036 * d)
    ra = math.degrees(math.atan2(math.cos(e) * math.sin(L), math.cos(L))) / 15.0
    decl = math.asin(math.sin(e) * math.sin(L))
    eqt = q / 15.0 - (ra % 24)
    eqt = (eqt + 12) % 24 - 12
    return decl, eqt


def compute(day: date, lat, lng, tz=3.0, yontem=DIYANET):
    """Yerel saatle gece yarısından itibaren dakika (tam sayı) olarak 6 vakit; Süleymaniye'de 7.: yatsının bitişi."""
    imsak, ufuk, yatsi, pay = yontem
    decl, eqt = sun_position(julian(day.year, day.month, day.day))
    phi = math.radians(lat)
    noon = 12 - eqt

    def ha(alt):
        x = (math.sin(math.radians(alt)) - math.sin(phi) * math.sin(decl)) / (math.cos(phi) * math.cos(decl))
        return math.degrees(math.acos(max(-1.0, min(1.0, x)))) / 15.0

    asr = math.degrees(math.atan(1 / (1 + math.tan(abs(phi - decl)))))
    hours = [noon - ha(imsak), noon - ha(ufuk), noon, noon + ha(asr), noon + ha(ufuk), noon + ha(yatsi)]
    if yontem is SULEYMANIYE:
        hours.append(noon + ha(-18))
    return [math.floor((h + tz - lng / 15.0) * 60 + t + 0.5) for h, t in zip(hours, pay)]


def kerahat_sinirlari(day: date, lat, lng, tz=3.0):
    """Süleymaniye ölçüsünde doğuş kerahatinin bitişi ve batış kerahatinin başlangıcı: güneş 5°'de (ADR-029)."""
    v = compute(day, lat, lng, tz, (5, 5, 5, [0, 0.5, 0, 0, -0.5, 0]))
    return v[1], v[4]


def load(path):
    rows = []
    with open(path, encoding="utf-8-sig") as f:
        for line in f:
            p = line.split()
            if len(p) not in (7, 8):   # Süleymaniye tablolarında 8. sütun: yatsının bitişi
                continue
            d = p[0]
            day = date(2000 + int(d[4:6]), int(d[2:4]), int(d[0:2]))
            rows.append((day, [int(x[:2]) * 60 + int(x[3:5]) for x in p[1:]]))
    return rows


def main():
    path = sys.argv[1]
    lat = float(sys.argv[2]) if len(sys.argv) > 2 else 40.78
    lng = float(sys.argv[3]) if len(sys.argv) > 3 else 30.42
    rows = load(path)
    print(f"{path}: {len(rows)} gün, konum {lat}, {lng}")
    total = exact = worst = 0
    for i, n in enumerate(NAMES):
        c = Counter(mins[i] - compute(day, lat, lng)[i] for day, mins in rows)
        total += sum(c.values())
        exact += c[0]
        worst = max([worst] + [abs(k) for k in c])
        print(f"  {n:7} fark(dk)->gün: {dict(sorted(c.items()))}")
    print(f"  TOPLAM: %{100 * exact / total:.1f} birebir, en büyük fark {worst} dk")


if __name__ == "__main__":
    main()
