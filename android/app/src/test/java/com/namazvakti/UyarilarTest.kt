package com.namazvakti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime

class UyarilarTest {
    private val metin = testMetinleri()
    private val sakarya = Konum("sakarya", "Sakarya", 40.78, 30.42)
    private val kurallar = Namaz.entries.map { NamazKurali(it) }               // varsayılan: -10 dk, çıkmadan 30 dk
    private val kerahatlar = Kerahat.entries.map { KerahatKurali(it) }         // varsayılan: hepsi kapalı
    private val gun = LocalDate.of(2026, 11, 29)

    private fun uyarilar(kurallar: List<NamazKurali> = this.kurallar, kerahatlar: List<KerahatKurali> = this.kerahatlar) =
        Vakitler.uyarilar(sakarya, kurallar, kerahatlar, gun, 1)

    private fun ms(z: ZonedDateTime) = z.toInstant().toEpochMilli()

    @Test fun yilSonundaHesapDevamEder() {
        val liste = Vakitler.uyarilar(sakarya, kurallar, kerahatlar, LocalDate.of(2026, 12, 31), 2)
        val imsak = Vakitler.gun(sakarya, LocalDate.of(2027, 1, 1)).dakikalar[0]
        val yatsiCikis = liste.first { it.namaz == Namaz.YATSI && it.tip == UyariTipi.CIKIS_ONCESI }
        assertEquals(LocalDate.of(2027, 1, 1), yatsiCikis.zaman.toLocalDate())
        assertEquals(imsak - 30, yatsiCikis.zaman.hour * 60 + yatsiCikis.zaman.minute)
        assertEquals("günde 5 vakit × 2 uyarı", 20, liste.size)
    }

    @Test fun konumDegisinceYenidenHesaplanir() {
        val istanbul = Konum("ist", "İstanbul", 41.01, 28.98)
        val tarih = LocalDate.of(2027, 3, 1)
        val a = Vakitler.gun(sakarya, tarih).dakikalar
        val b = Vakitler.gun(istanbul, tarih).dakikalar
        assertNotEquals(a[2], b[2])
        assertTrue("İstanbul öğlesi Sakarya'dan ~6 dk sonra", b[2] - a[2] in 5..7)
    }

    @Test fun ikindiKerahatiAksamdan45DkOnce() {
        assertTrue("kerahat varsayılan kapalı", uyarilar().none { it.kerahat != null })
        val aksam = Vakitler.gun(sakarya, gun).dakikalar[4]
        val k = uyarilar(kerahatlar = kerahatlar.map { if (it.kerahat == Kerahat.IKINDI) it.copy(baslarkenAcik = true) else it })
            .single { it.tip == UyariTipi.KERAHAT_BASI }
        assertEquals(Vakitler.saat(aksam - 45), Vakitler.saat(k.zaman))
        assertEquals("Kerahat vakti başladı", metin.baslik(k, k.zaman))
        assertEquals("Güneş batarken: ${Vakitler.saat(aksam - 45)}–${Vakitler.saat(aksam)} · Sakarya", metin.govde(k, sakarya))
    }

    @Test fun butunBildirimMetinleri() {
        val v = Vakitler.gun(sakarya, gun).dakikalar
        val liste = uyarilar(
            kurallar.map { it.copy(vaktindeAcik = it.namaz == Namaz.OGLE, girisOncesiAcik = it.namaz == Namaz.OGLE, cikisOncesiAcik = it.namaz == Namaz.OGLE) },
            listOf(KerahatKurali(Kerahat.SABAH, oncesiAcik = true, baslarkenAcik = true, bitinceAcik = true)),
        ).associate { it.tip to (metin.baslik(it, it.zaman) to metin.govde(it, sakarya)) }
        val ogle = "Öğle: ${Vakitler.saat(v[2])} · Sakarya"
        val kerahat = "Güneş doğarken: ${Vakitler.saat(v[1])}–${Vakitler.saat(v[1] + 45)} · Sakarya"
        assertEquals(mapOf(
            UyariTipi.GIRIS_ONCESI to ("Öğle vaktine 10 dk kaldı" to ogle),
            UyariTipi.VAKTINDE to ("Öğle vakti girdi" to ogle),
            UyariTipi.CIKIS_ONCESI to ("Öğle vaktinin çıkmasına 30 dk kaldı" to "Vaktin çıkışı (İkindi): ${Vakitler.saat(v[3])} · Sakarya"),
            UyariTipi.KERAHAT_ONCESI to ("Kerahat vaktine 10 dk kaldı" to kerahat),
            UyariTipi.KERAHAT_BASI to ("Kerahat vakti başladı" to kerahat),
            UyariTipi.KERAHAT_SONU to ("Kerahat vakti bitti" to "Güneş doğarken: ${Vakitler.saat(v[1] + 45)} · Sakarya"),
        ), liste)
    }

    /** Süleymaniye Vakfı ölçüsünde yatsı imsakta değil, aynı gece güneş 18° alttayken biter. */
    @Test fun suleymaniyeOlcusundeYatsiAyniGeceBiter() {
        val konum = sakarya.copy(yontem = Yontem.SULEYMANIYE)
        val liste = Vakitler.uyarilar(konum, kurallar, kerahatlar, gun, 1)
        val v = Vakitler.gun(konum, gun)
        val u = liste.single { it.namaz == Namaz.YATSI && it.tip == UyariTipi.CIKIS_ONCESI }
        assertEquals(gun, u.hedef.toLocalDate())
        assertEquals(Vakitler.saat(v.yatsiSonu!! - 30), Vakitler.saat(u.zaman))
        assertEquals("Vaktin çıkışı: ${Vakitler.saat(v.yatsiSonu!!)} · Sakarya", metin.govde(u, konum))
        val giris = liste.single { it.namaz == Namaz.YATSI && it.tip == UyariTipi.GIRIS_ONCESI }
        assertTrue("yatsı bitince giriş uyarısı geçersiz", giris.sonGecerli <= u.hedef)
        assertEquals(10, liste.size)
        assertEquals("Diyanet ölçüsünde bitiş imsak", null, Vakitler.gun(sakarya, gun).yatsiSonu)
    }

    /** "Çıkmadan" süresi vakitten uzunsa uyarı girişte gelir, metni kalan gerçek süreyi söyler. */
    @Test fun cikisUyarisiVakitGirmedenGelmez() {
        val uzun = Namaz.entries.map { NamazKurali(it, girisOncesiAcik = false, vaktindeAcik = true, cikisOncesiDk = 240) }
        for (y in Yontem.entries) for (ay in 1..12) {
            val konum = sakarya.copy(yontem = y)
            Vakitler.uyarilar(konum, uzun, emptyList(), LocalDate.of(2026, ay, 21), 1).groupBy { it.namaz }.forEach { (n, l) ->
                val giris = l.single { it.tip == UyariTipi.VAKTINDE }
                assertTrue("$y $ay $n", l.single { it.tip == UyariTipi.CIKIS_ONCESI }.zaman >= giris.zaman)
            }
        }
        val konum = sakarya.copy(yontem = Yontem.SULEYMANIYE)
        val v = Vakitler.gun(konum, gun).dakikalar
        val u = Vakitler.uyarilar(konum, uzun, emptyList(), gun, 1).single { it.namaz == Namaz.AKSAM && it.tip == UyariTipi.CIKIS_ONCESI }
        assertEquals(Vakitler.saat(v[4]), Vakitler.saat(u.zaman))
        assertEquals("Akşam vaktinin çıkmasına ${v[5] - v[4]} dk kaldı", metin.baslik(u, u.zaman))
    }

    /** Süleymaniye Vakfı ölçüsünde kerahat güneşin 5° yüksekliğine göredir; kayıtlı süre ayarı kullanılmaz (ADR-029). */
    @Test fun kerahatSecilenOlcuyeUyar() {
        val k = Kerahat.entries.map { KerahatKurali(it, sure = 100, baslarkenAcik = true, bitinceAcik = true) }
        val konum = sakarya.copy(yontem = Yontem.SULEYMANIYE)
        for (ay in 1..12) {
            val tarih = LocalDate.of(2026, ay, 21)
            val g = Vakitler.gun(konum, tarih)
            val (sabah, istiva, ikindi) = k.map(g::aralik)
            assertEquals(g.dakikalar[1], sabah.first)
            assertEquals(g.dakikalar[2] - 4 to g.dakikalar[2], istiva)
            assertEquals(g.dakikalar[4], ikindi.second)
            listOf(sabah, ikindi).forEach { (b, s) -> assertTrue("$tarih ${s - b} dk", s - b in 28..42) }
            val u = Vakitler.uyarilar(konum, emptyList(), k, tarih, 1)
            assertEquals(Vakitler.saat(sabah.second), Vakitler.saat(u.single { it.kerahat == Kerahat.SABAH && it.tip == UyariTipi.KERAHAT_SONU }.zaman))
            assertEquals(Vakitler.saat(ikindi.first), Vakitler.saat(u.single { it.kerahat == Kerahat.IKINDI && it.tip == UyariTipi.KERAHAT_BASI }.zaman))
        }
        val d = Vakitler.gun(sakarya, gun)
        assertEquals("Diyanet ölçüsünde kullanıcının süresi", d.dakikalar[1] + 100, d.aralik(k[0]).second)
        val an = Vakitler.an(konum, gun, Vakitler.gun(konum, gun).dakikalar[4] - 5)
        assertEquals(Vakitler.gun(konum, gun).dakikalar[4], Vakitler.durum(konum, k, an).kerahatBitis)
        assertEquals(Vakitler.gun(konum, gun).yatsiSonu, Vakitler.durum(konum, k, an).yatsiSonu)
    }

    // ---- Geciken tetik (kesin zamanlama izni yokken) ----

    private fun ogleGirisOncesi() = uyarilar().single { it.namaz == Namaz.OGLE && it.tip == UyariTipi.GIRIS_ONCESI }

    @Test fun tamZamanindaGosterilirVeTekrarEdilmez() {
        val u = ogleGirisOncesi()
        assertEquals(listOf(u), Vakitler.gosterilecekler(uyarilar(), u.epochMs - 1, u.epochMs))
        assertEquals(emptyList<Uyari>(), Vakitler.gosterilecekler(uyarilar(), u.epochMs, u.epochMs + 1000))
        assertEquals("Öğle vaktine 10 dk kaldı", metin.baslik(u, u.zaman))
    }

    @Test fun birSaatGecikenBildirimKaybolmazMetniDogruKalir() {
        val u = ogleGirisOncesi()
        val simdi = u.zaman.plusMinutes(60)
        assertEquals(listOf(u), Vakitler.gosterilecekler(uyarilar(), u.epochMs - 1, ms(simdi)))
        assertEquals("Öğle vakti girdi", metin.baslik(u, simdi))
    }

    @Test fun ayniNamazinBirikenUyarilarindanSonuncusuGosterilir() {
        val liste = uyarilar(kurallar.map { it.copy(vaktindeAcik = true) })
        val giris = liste.single { it.namaz == Namaz.OGLE && it.tip == UyariTipi.VAKTINDE }
        assertEquals(listOf(giris), Vakitler.gosterilecekler(liste, ms(giris.zaman.minusMinutes(11)), ms(giris.zaman.plusMinutes(20))))
    }

    @Test fun birDakikaSonrakiVakitErkenBildirilmez() {
        val liste = uyarilar(kurallar.map { it.copy(girisOncesiDk = 1, vaktindeAcik = true) }).filter { it.namaz == Namaz.AKSAM }
        val (once, giris) = liste
        assertEquals(60_000, giris.epochMs - once.epochMs)
        assertEquals(listOf(once), Vakitler.gosterilecekler(liste, once.epochMs - 1, once.epochMs))
        assertEquals(giris, Vakitler.sonraki(liste, once.epochMs, once.epochMs))
        assertEquals(listOf(giris), Vakitler.gosterilecekler(liste, once.epochMs, giris.epochMs))
    }

    /** Uygulama hangi anda açılırsa açılsın her uyarı ya şimdi gösterilir ya da sonraki tetiktir. */
    @Test fun uyariGosterimleTetikArasindaKaybolmaz() {
        val u = ogleGirisOncesi()
        for (fark in listOf(-5000L, -1001, -1000, -999, 0, 1, 999)) {
            val simdi = u.epochMs + fark
            assertTrue("fark $fark", u in Vakitler.gosterilecekler(uyarilar(), u.epochMs - 60_000, simdi) ||
                u == Vakitler.sonraki(uyarilar(), simdi, simdi))
        }
    }

    @Test fun saatBirkacSaniyeGeriAlininceTekrarEdilmez() {
        val u = ogleGirisOncesi()
        val sonra = Vakitler.sonraki(uyarilar(), u.epochMs + 3000, u.epochMs - 2000)!!
        assertTrue(sonra.epochMs > u.epochMs)
    }

    @Test fun ayniDakikadakiIkiUyariDaGosterilir() {
        val v = Vakitler.gun(sakarya, gun).dakikalar
        val liste = uyarilar(kurallar.map { if (it.namaz == Namaz.AKSAM) it.copy(girisOncesiAcik = false, vaktindeAcik = true, cikisOncesiDk = v[5] - v[4]) else it })
        val ikisi = liste.filter { it.namaz == Namaz.AKSAM }
        assertEquals(ikisi[0].epochMs, ikisi[1].epochMs)
        assertEquals(ikisi, Vakitler.gosterilecekler(liste, ikisi[0].epochMs - 1, ikisi[0].epochMs))
        assertEquals(2, ikisi.map { Bildirim.kimlik(it) }.toSet().size)
    }

    @Test fun geceyeSarkanSabahUyarisindanSonraZincirSurer() {
        val haziran = LocalDate.of(2027, 6, 20)
        val yalnizSabah = listOf(NamazKurali(Namaz.SABAH, girisOncesiDk = 240, cikisOncesiAcik = false))
        fun pencere(bugun: LocalDate) = Vakitler.uyarilar(sakarya, yalnizSabah, emptyList(), bugun.minusDays(1), 4)
        val u = pencere(haziran).first { it.zaman.toLocalDate() == haziran }
        assertEquals("imsaktan önceki gece", haziran.plusDays(1), u.hedef.toLocalDate())
        assertEquals(haziran.plusDays(1), Vakitler.sonraki(pencere(haziran), u.epochMs, u.epochMs)?.zaman?.toLocalDate())
    }

    @Test fun vaktiCikmisVeyaCokGecikmisUyariGosterilmez() {
        val cikis = uyarilar().single { it.namaz == Namaz.OGLE && it.tip == UyariTipi.CIKIS_ONCESI }
        assertTrue(cikis !in Vakitler.gosterilecekler(uyarilar(), cikis.epochMs - 1, ms(cikis.hedef)))
        val yatsi = uyarilar().single { it.namaz == Namaz.YATSI && it.tip == UyariTipi.GIRIS_ONCESI }
        assertEquals(emptyList<Uyari>(), Vakitler.gosterilecekler(uyarilar(), yatsi.epochMs - 1, ms(yatsi.zaman.plusHours(3))))
    }
}
