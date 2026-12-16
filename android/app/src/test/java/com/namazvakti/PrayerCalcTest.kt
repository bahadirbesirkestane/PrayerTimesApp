package com.namazvakti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.text.Normalizer
import java.time.LocalDate
import kotlin.math.abs

/** Cihaz içi hesabı gerçek Diyanet tablolarıyla (data/, yalnızca test verisi) karşılaştırır. Tablolar herkese açık depoda yoktur; orada bu testler atlanır. */
class PrayerCalcTest {
    private fun dogrula(dosya: File, konum: Konum, enAzOran: Double) {
        assumeTrue("Tablo yok: $dosya", dosya.exists())
        val tablo = tabloOku(dosya)
        assertTrue("Tablo boş: $dosya", tablo.size > 100)
        var toplam = 0; var ayni = 0; var enBuyuk = 0
        for ((tarih, dk) in tablo) {
            val h = Vakitler.hesapla(konum, tarih)
            for (i in 0 until 6) {
                val f = abs(dk[i] - h[i]); toplam++
                if (f == 0) ayni++
                if (f > enBuyuk) enBuyuk = f
            }
        }
        val oran = 100.0 * ayni / toplam
        println("${dosya.name}: ${tablo.size} gün, %${"%.1f".format(oran)} birebir, en büyük fark $enBuyuk dk")
        assertTrue("${dosya.name}: en büyük fark $enBuyuk dk", enBuyuk <= 1)
        assertTrue("${dosya.name}: birebir oran %$oran", oran >= enAzOran)
    }

    private val sakarya = Konum("s", "Sakarya", 40.78, 30.42)

    @Test fun sakarya2026() = dogrula(File("../../data/Sakarya_2026.txt"), sakarya, 95.0)
    @Test fun sakarya2025() = dogrula(File("../../data/Serdivan_2025.txt"), sakarya, 95.0)
    @Test fun sakarya2024() = dogrula(File("../../data/Serdivan_2024_H2.txt"), sakarya, 95.0)

    /** "Hesabın ayrıntıları" sayfasındaki örnek (strings.xml, ayrinti_ornek_*) uygulamanın hesabıyla aynı olmalı. */
    @Test fun hesapSayfasindakiOrnek() {
        val h = PrayerCalc.hesapla(LocalDate.of(2026, 3, 21), 39.93, 32.86, 3.0).map { Vakitler.saat(it) }
        assertEquals(listOf("05:20", "06:44", "13:01", "16:26", "19:08", "20:26"), h)
        val metin = File("src/main/res/values/strings.xml").readLines().filter { "ayrinti_ornek_" in it }.joinToString()
        h.forEach { assertTrue("$it sayfada yok", it in metin) }
    }

    /**
     * Uygulamadaki ilçe koordinatlarıyla 20 yer. Diyanet'in noktası ilçe merkezinden birkaç km farklı olabildiği için
     * birebir oran yöntemin kendi ölçütünden (%95) düşük olabilir; en büyük fark yine 1 dk'yı geçmemeli.
     * Tek istisna Muratpaşa: Diyanet'in tablosu bütün Antalya içindir ve noktası ilçe merkezinin ~4 km batısındadır.
     */
    @Test fun illerVeIlceler() {
        val ilceler = ilceListesi().associateBy { ascii(it.il) + "_" + ascii(it.ad) }
        val klasor = File("../../data/iller")
        assumeTrue("Tablo yok: $klasor", klasor.exists())
        val dosyalar = klasor.listFiles()!!.sorted()
        assertEquals(20, dosyalar.size)
        dosyalar.forEach { d ->
            val ilce = ilceler.getValue(d.name.removeSuffix("_2026.txt"))
            dogrula(d, Konum(ilce.kimlik, ilce.tamAd, ilce.enlem, ilce.boylam),
                if (ilce.kimlik == "Antalya/Muratpaşa") 80.0 else 85.0)
        }
    }

    /** Süleymaniye Vakfı ölçüsü (ADR-028), vakfın yayımladığı 2026 saatleriyle: 8 yer, altı vakit ve yatsının bitişi. */
    @Test fun suleymaniyeOlcusu() {
        val ilceler = ilceListesi().associateBy { ascii(it.il) + "_" + ascii(it.ad) }
        val klasor = File("../../data/suleymaniye")
        assumeTrue("Tablo yok: $klasor", klasor.exists())
        val dosyalar = klasor.listFiles()!!.sorted()
        assertEquals(8, dosyalar.size)
        dosyalar.forEach { d ->
            val ilce = ilceler.getValue(d.name.removeSuffix("_2026.txt"))
            val konum = Konum(ilce.kimlik, ilce.tamAd, ilce.enlem, ilce.boylam, yontem = Yontem.SULEYMANIYE)
            val tablo = tabloOku(d)
            assertEquals(365, tablo.size)
            dogrula(d, konum, 95.0)
            val fark = tablo.map { (tarih, dk) -> abs(dk[6] - Vakitler.gun(konum, tarih).yatsiSonu!!) }
            assertTrue("${d.name}: yatsının bitişi", fark.max() <= 1 && fark.count { it == 0 } >= 365 * .95)
        }
    }

    private fun ascii(m: String) = Normalizer.normalize(m.replace('ı', 'i'), Normalizer.Form.NFD).replace(Regex("[^A-Za-z ]"), "")
}

/** Test tablosu: ggaayy SS:DD x6 (Süleymaniye'de 7.: yatsının bitişi) → gün, dakikalar */
fun tabloOku(dosya: File): Map<LocalDate, List<Int>> = dosya.readLines().filter { it.isNotBlank() }.associate { satir ->
    val p = satir.removePrefix("﻿").trim().split(Regex("\\s+"))
    LocalDate.of(2000 + p[0].substring(4, 6).toInt(), p[0].substring(2, 4).toInt(), p[0].substring(0, 2).toInt()) to
        p.drop(1).map { it.substringBefore(':').toInt() * 60 + it.substringAfter(':').toInt() }
}

fun ilceListesi() = Ilceler.coz(File("src/main/assets/ilceler.txt").readText())
