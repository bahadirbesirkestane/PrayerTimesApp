"""Gizlilik politikasının web sayfasını ve mağaza kopyasını uygulamadaki metinden üretir.

Kullanım: python tools/gizlilik_sayfasi.py
Kaynak: android/app/src/main/res/values/strings.xml (gizlilik_*). Çıktı: docs/gizlilik/index.html, magaza/gizlilik-politikasi.md
Metni yalnızca strings.xml'de değiştir, sonra bunu çalıştır; GizlilikTest üçünün aynı olduğunu denetler.
"""
import html
import xml.etree.ElementTree as ET
from pathlib import Path

KOK = Path(__file__).resolve().parent.parent
m = {e.get("name"): (e.text or "").replace("\\'", "'") for e in ET.parse(KOK / "android/app/src/main/res/values/strings.xml").iter("string")}
bolumler = [(m[f"gizlilik_b{i}"], m[f"gizlilik_m{i}"]) for i in range(1, 100) if f"gizlilik_b{i}" in m]
baslik = f"Vakit Çıkmadan: {m['gizlilik_baslik']}"

h = html.escape
govde = "".join(f"<h2>{h(b)}</h2>\n<p>{h(t)}</p>\n" for b, t in bolumler)
(KOK / "docs/gizlilik").mkdir(parents=True, exist_ok=True)
(KOK / "docs/gizlilik/index.html").write_text(f"""<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{h(baslik)}</title>
<style>
body{{font:17px/1.6 system-ui,"Segoe UI",Roboto,sans-serif;max-width:720px;margin:0 auto;padding:32px 20px 64px;color:#1c2333;background:#f4f7fc}}
h1{{font-size:28px;line-height:1.25;margin:0 0 4px}} h2{{font-size:19px;margin:28px 0 6px}} p{{margin:0 0 8px}} .tarih{{color:#5b6478;font-size:15px}}
@media (prefers-color-scheme:dark){{body{{color:#e6e9f2;background:#11162b}} .tarih{{color:#9aa3b8}}}}
</style>
</head>
<body>
<h1>{h(baslik)}</h1>
<p class="tarih">{h(m['gizlilik_tarih'])}</p>
<p>{h(m['gizlilik_giris'])}</p>
{govde}</body>
</html>
""", encoding="utf-8", newline="\n")
(KOK / "magaza/gizlilik-politikasi.md").write_text(
    f"# {baslik}\n\n{m['gizlilik_tarih']}\n\n{m['gizlilik_giris']}\n\n" + "".join(f"## {b}\n\n{t}\n\n" for b, t in bolumler)
    + "Bu dosya `tools/gizlilik_sayfasi.py` ile üretilir; yayımlanan adres: https://bahadirbesirkestane.github.io/PrayerTimesApp/gizlilik/\n",
    encoding="utf-8", newline="\n")
print(len(bolumler), "bölüm yazıldı")
