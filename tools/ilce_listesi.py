"""Uygulamadaki il/ilçe koordinat listesini üretir (geliştirici aracı; uygulama internete çıkmaz).

Kullanım: python -I tools/ilce_listesi.py <cikti.txt> [rapor.txt]

- İl/ilçe adları: Türkçe Vikipedi "Türkiye'nin ilçeleri" listesi (973 ilçe).
- Koordinatlar: her maddenin Wikidata kaydı (P625). Wikidata verisi CC0'dır.
- Vikipedi listesindeki koordinat yalnızca çapraz denetim içindir; farklı olanlar rapora yazılır.
Çıktı satırı: İl|İlçe|enlem|boylam
"""
import json
import math
import re
import subprocess
import sys
import time
import urllib.parse

# Maddenin Wikidata kaydı eksik veya kayık olanlar: ilçenin ikinci Wikidata kaydından alındı (enlem, boylam)
DUZELTME = {
    ("Siirt", "Merkez"): (37.9253, 41.9444),        # Q2278307
    ("Şanlıurfa", "Bozova"): (37.3708, 38.5333),    # Q49101396
    ("Manisa", "Demirci"): (39.0474, 28.6584),      # Q1011968
    ("Kütahya", "Emet"): (39.3333, 29.2667),        # Q1859664
    ("Kütahya", "Aslanapa"): (39.2167, 29.8667),    # Q2534870
    ("Sivas", "Ulaş"): (39.4444, 37.0414),          # Q2192942 (madde kaydı Altınyayla'nın koordinatını taşıyor)
    # Wikidata noktası şehir merkezinden kayık; Diyanet tablosuyla uyum da bunu gösterdi (iller_karsilastir.py)
    ("Antalya", "Muratpaşa"): (36.8942, 30.7181),
    ("Hatay", "Antakya"): (36.2039, 36.1636),
    ("Kocaeli", "Başiskele"): (40.7124, 29.9285),   # Q16468567
}


def al(adres, **p):
    if p:
        adres += "?" + urllib.parse.urlencode(p)
    # curl: Windows sertifika deposundaki eski kayıt Python'un TLS doğrulamasını düşürebiliyor
    return subprocess.run(["curl", "-sSfL", "-m", "60", "--retry", "5", "-A", "ilce-listesi/1.0", adres],
                          check=True, capture_output=True).stdout.decode("utf-8")


def baglanti(hucre):
    m = re.search(r"\[\[([^\]|]+)(?:\|([^\]]+))?\]\]", hucre)
    if m:
        return m.group(1).strip(), (m.group(2) or m.group(1)).strip()
    ad = re.sub(r"'''|\|", "", hucre).strip()
    return ad, ad


def derece(d, dk, sn, yon):
    v = float(d) + float(dk or 0) / 60 + float(sn or 0) / 3600
    return -v if yon in "SW" else v


def vikipedi_listesi():
    metin = al("https://tr.wikipedia.org/w/index.php", title="Türkiye'nin ilçeleri", action="raw")
    tablo = metin[metin.index("== İlçelerin listesi =="):metin.index("== Ayrıca bakınız ==")]
    sonuc = []
    for satir in re.split(r"\n\|-[^\n]*", tablo)[1:]:
        h = [s for s in satir.strip().split("\n") if s.startswith("|")]
        if len(h) < 2:
            continue
        il = baglanti(h[0])[1]
        madde, ad = baglanti(h[1])
        k = re.search(r"params=(\d+)_(\d+)?_?([\d.]+)?_?([NS])_(\d+)_(\d+)?_?([\d.]+)?_?([EW])", satir)
        konum = (derece(*k.groups()[:4]), derece(*k.groups()[4:])) if k else None
        sonuc.append((il, ad, madde, konum))
    return sonuc


def wikidata_konumlari(maddeler):
    """Vikipedi maddesi -> (enlem, boylam)"""
    kimlik = {}
    for i in range(0, len(maddeler), 50):
        y = json.loads(al("https://tr.wikipedia.org/w/api.php", action="query", prop="pageprops",
                          ppprop="wikibase_item", redirects=1, format="json", titles="|".join(maddeler[i:i + 50])))["query"]
        ileri = {x["from"]: x["to"] for x in y.get("normalized", []) + y.get("redirects", [])}
        sayfa = {p["title"]: p.get("pageprops", {}).get("wikibase_item") for p in y["pages"].values()}
        for m in maddeler[i:i + 50]:
            s = m
            while s in ileri:
                s = ileri[s]
            kimlik[m] = sayfa.get(s)
        time.sleep(3)
    konum = {}
    ks = sorted({k for k in kimlik.values() if k})
    for i in range(0, len(ks), 50):
        y = json.loads(al("https://www.wikidata.org/w/api.php", action="wbgetentities", props="claims",
                          format="json", ids="|".join(ks[i:i + 50])))["entities"]
        for k, v in y.items():
            p625 = [c for c in v.get("claims", {}).get("P625", []) if c["mainsnak"].get("datavalue")]
            p625.sort(key=lambda c: c["rank"] != "preferred")
            if p625:
                d = p625[0]["mainsnak"]["datavalue"]["value"]
                konum[k] = (d["latitude"], d["longitude"])
        time.sleep(3)
    return {m: konum.get(k) for m, k in kimlik.items()}


def km(a, b):
    return math.hypot((a[0] - b[0]) * 111.2, (a[1] - b[1]) * 111.2 * math.cos(math.radians(a[0])))


def main():
    liste = vikipedi_listesi()
    wd = wikidata_konumlari([m for _, _, m, _ in liste])
    cikti, rapor = [], []
    for il, ad, madde, viki in liste:
        if ad == il:
            ad = "Merkez"
        k = DUZELTME.get((il, ad)) or wd[madde]
        if not k:
            rapor.append(f"EKSIK {il}|{ad} madde={madde} vikipedi={viki}")
            continue
        if viki and km(k, viki) > 5 and (il, ad) not in DUZELTME:
            rapor.append(f"FARK {km(k, viki):6.1f} km {il}|{ad} wikidata={k[0]:.4f},{k[1]:.4f} vikipedi={viki[0]:.4f},{viki[1]:.4f}")
        cikti.append((il, ad, k))
    abece = "aâbcçdefgğhıiîjklmnoöpqrsştuüûvwxyz"
    sira = lambda s: [abece.find(c) for c in s.replace("İ", "i").replace("I", "ı").lower()]
    cikti.sort(key=lambda x: (sira(x[0]), x[1] != "Merkez", sira(x[1])))
    with open(sys.argv[1], "w", encoding="utf-8", newline="\n") as f:
        f.writelines(f"{il}|{ad}|{k[0]:.4f}|{k[1]:.4f}\n" for il, ad, k in cikti)
    ozet = f"{len(liste)} ilçe okundu, {len(cikti)} yazıldı, {len({x[0] for x in cikti})} il, {len(rapor)} uyarı"
    with open(sys.argv[2] if len(sys.argv) > 2 else "NUL", "w", encoding="utf-8") as f:
        f.write(ozet + "\n" + "\n".join(sorted(rapor, reverse=True)))
    print(ozet)


if __name__ == "__main__":
    main()
