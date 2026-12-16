# Vakit Çıkmadan

Namaz vakitlerini hatırlatan, pil dostu ve internetsiz Android uygulaması. İl ve ilçenizi bir kez seçersiniz; vakitleri telefonunuz hesaplar, bildirimi zamanı gelince gösterir.

**Durum:** Geliştiriliyor, henüz Google Play'de değil. iOS sürümü planlanıyor.

<p>
  <img src="docs/gorseller/ana.png" width="190" alt="Ana ekran: ikindi vaktine kalan süre ve günün altı vakti">
  <img src="docs/gorseller/ana_koyu.png" width="190" alt="Ana ekranın koyu tema görünümü">
  <img src="docs/gorseller/bildirimler.png" width="190" alt="Beş vakit ve kerahat için bildirim ayarları">
  <img src="docs/gorseller/yontem.png" width="190" alt="Diyanet ve Süleymaniye Vakfı ölçüleri arasında seçim">
</p>

## Özellikler

- **Kalan süre:** Sıradaki vakte ne kadar kaldığı ve günün altı vakti tek ekranda.
- **Vakit bildirimleri:** Her vakit için ayrı ayrı; girmeden önce, girince ve çıkmadan önce.
- **Kerahat vakitleri:** Günün saatleri ve isteğe bağlı bildirim.
- **Hesap ölçüsü seçimi:** Diyanet veya Süleymaniye Vakfı ölçüsü.
- **Üç widget:** 2×1, 2×2 ve 4×2 boylarında.
- **Konum listesi:** Türkiye'nin 81 ili ve 973 ilçesi; birden çok yer kaydedilebilir.
- **Açık ve koyu tema.**

<img src="docs/gorseller/widgetlar.png" width="380" alt="Ana ekranda üç boy widget">

## Gizlilik

Uygulamanın internet ve konum izni yoktur. Hesap açılmaz; reklam veya izleme aracı içermez. Ayarlarınız telefonda kalır, yedeklenmez.

| İzin | Neden |
|---|---|
| `POST_NOTIFICATIONS` | Bildirim göstermek |
| `SCHEDULE_EXACT_ALARM` | Bildirimin tam dakikasında gelmesi; verilmezse bildirim gecikebilir |
| `RECEIVE_BOOT_COMPLETED` | Telefon yeniden başlayınca sıradaki bildirimi kurmak |

Derleme sırasında son paketin izinleri denetlenir. Bu listede olmayan bir izin veya dışa açık bir bileşen çıkarsa derleme durur.

## Vakitler nasıl hesaplanır?

Güneşin konumu, ABD Deniz Gözlemevi'nin (USNO) yaklaşık güneş koordinatları formülüyle bulunur. Her vakit, güneşin belli bir yüksekliğine karşılık gelir.

| Ölçü | İmsak | Güneş ve akşam | Yatsı | Güvenlik payı |
|---|---|---|---|---|
| Diyanet | −18° | −0,833° | −17° | Güneş −7, öğle +5, ikindi +4, akşam +7 dk |
| Süleymaniye Vakfı | −9° | −1° | −9°, bitişi −18° | Yok |

2026 vakitleriyle karşılaştırma sonucu:

| Ölçü | Yer sayısı | Birebir aynı | En büyük fark |
|---|---|---|---|
| Diyanet | 20 | %94,2 | 1 dakika |
| Süleymaniye Vakfı | 8 | %98,5 | 1 dakika |

> Bu uygulama resmî değildir. Diyanet İşleri Başkanlığı, Süleymaniye Vakfı veya başka bir kurumla bağı yoktur. Oruç ve namaz için güvendiğiniz kaynağa danışın.

## Nasıl çalışır?

Arka planda sürekli çalışan bir servis yoktur. Her an yalnızca sıradaki bildirim için alarm kurulur; alarm çalışınca bildirim gösterilir ve bir sonraki kurulur. Kesin alarmın bir dakika sonrasına, izin geri alınırsa zincir kopmasın diye bir yedek eklenir.

| Dosya | Görevi |
|---|---|
| `PrayerCalc.kt` | Güneşin konumundan vakit hesabı |
| `Vakitler.kt` | Günün vakitleri ve bildirim listesi |
| `Planlayici.kt` | Alarmları kurma ve yenileme |
| `Depo.kt` | Ayarları saklama, eski sürümden taşıma |
| `Widgetlar.kt` | Ana ekran widget'ları |
| `AnaEkran.kt`, `Manzara.kt` | Ana ekran ve gökyüzü çizimi |

Kaynak kod: `android/app/src/main/java/com/namazvakti/`

## Derleme

Gerekenler: JDK 17 veya üstü, Android SDK 36.1 ve Build Tools 36.1.0. Uygulama Android 8.0 ve üstünde çalışır.

```bash
git clone https://github.com/bahadirbesirkestane/PrayerTimesApp.git
cd PrayerTimesApp/android
./gradlew testDebugUnitTest assembleDebug
```

Windows'ta son satır `.\gradlew.bat testDebugUnitTest assembleDebug` olur. SDK bulunamazsa `android/local.properties` dosyasına `sdk.dir=...` yazın.

APK'nın yeri: `android/app/build/outputs/apk/debug/app-debug.apk`

Yayın paketini imzalamak için `android/keystore.properties.example` dosyasını `keystore.properties` adıyla kopyalayıp doldurun. Bu dosyayı ve imza anahtarını depoya eklemeyin.

**Testler:** Kurumların yayımladığı vakit tabloları bu depoda yoktur. Tablo isteyen testler bu yüzden atlanır, diğerleri çalışır.

## Teknoloji ve kaynaklar

- Kotlin ve Jetpack Compose; widget'lar `RemoteViews` ile
- İlçe koordinatları [Wikidata](https://www.wikidata.org/wiki/Wikidata:Licensing) kayıtlarından (CC0), `tools/ilce_listesi.py` ile üretildi

## Lisans

Henüz bir lisans belirlenmedi.
