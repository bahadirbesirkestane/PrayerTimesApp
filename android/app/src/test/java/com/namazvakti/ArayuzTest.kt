package com.namazvakti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.xml.parsers.DocumentBuilderFactory

/** strings.xml'i doğrudan okur; bildirim metinleri cihazsız sınanır. */
fun testMetinleri(): Metinler {
    val ogeler = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/values/strings.xml")).getElementsByTagName("string")
    val metinler = List(ogeler.length) { ogeler.item(it) }.associate { it.attributes.getNamedItem("name").nodeValue to it.textContent }
    val adlar = R.string::class.java.fields.associate { it.getInt(null) to it.name }
    return Metinler { id, degerler -> metinler.getValue(adlar.getValue(id)).format(*degerler) }
}

/** Ana ekranın gösterdiği bilgi, konum araması ve metinler. */
class ArayuzTest {
    private val sakarya = Konum("s", "Sakarya", 40.78, 30.42)
    private val gun = LocalDate.of(2026, 12, 15)
    private val v = Vakitler.gun(sakarya, gun).dakikalar
    private val kerahatlar = Kerahat.entries.map { KerahatKurali(it) }

    private fun an(dk: Int, saniye: Long = 0): ZonedDateTime = Vakitler.an(sakarya, gun, dk).plusSeconds(saniye)
    private fun durum(dk: Int, saniye: Long = 0, k: List<KerahatKurali> = kerahatlar) = Vakitler.durum(sakarya, k, an(dk, saniye))

    /** Günün her dakikasında kalan süre, sıradaki vaktin gerçek anına eşit olmalı. */
    @Test fun kalanSureHerDakikaDogru() {
        val yarinImsak = Vakitler.gun(sakarya, gun.plusDays(1)).dakikalar[0]
        for (dk in 0 until 24 * 60) {
            val d = durum(dk)
            assertTrue("$dk", d.kalanDk > 0)
            val hedef = if (d.yarin) Vakitler.an(sakarya, gun.plusDays(1), yarinImsak) else an(v[d.siradaki])
            assertEquals("$dk", hedef, an(dk).plusMinutes(d.kalanDk.toLong()))
            assertEquals("$dk", d.yarin, dk >= v[5])
        }
    }

    /** Widget günün her dakikasında sıradaki vakte saymalı; vakitte ve gece yarısı yenilenmeli, sayaç sıfırın altına inmemeli. */
    @Test fun widgetSayaciVeYenilemesi() {
        val geceYarisi = gun.plusDays(1).atStartOfDay(sakarya.zone)
        for (dk in 0 until 24 * 60) {
            val d = durum(dk)
            val hedef = Vakitler.siradakiAn(sakarya, d, gun)
            val yenile = Vakitler.widgetYenileme(sakarya, d, gun)
            assertEquals("$dk", an(dk).plusMinutes(d.kalanDk.toLong()), hedef)
            assertTrue("$dk", yenile > an(dk, 59) && yenile <= hedef)
            assertEquals("$dk", if (dk >= v[5]) geceYarisi else hedef, yenile)
        }
    }

    /** Saniyesiz widget: her an yazan "sa dk", ana ekrandaki kalan süreyle aynı olmalı ve tetik saat hanesi değişince çalmalı. */
    @Test fun saniyesizSayacAnaEkranlaAyni() {
        for (dk in 0 until 24 * 60) {
            val d = durum(dk)
            val hedef = Vakitler.siradakiAn(sakarya, d, gun)
            val saat = d.kalanDk / 60
            for (sn in listOf(0, 1, 30, 59)) {
                val ms = java.time.Duration.between(an(dk, sn.toLong()).plusNanos(20_000_000), hedef).toMillis() - saat * 3_600_000L + Widgetlar.YUVARLAMA_MS
                assertEquals("$dk:$sn", d.kalanDk % 60L, ms / 1000 / 60)                       // eski Android: keser
                assertEquals("$dk:$sn", d.kalanDk % 60L, Math.round((ms - 499) / 1000f) / 60L)  // yeni Android: yuvarlar
            }
            val degisim = Vakitler.saatHanesiDegisimi(hedef, d.kalanDk)
            assertTrue("$dk", degisim > an(dk, 59) && degisim <= hedef)
            if (degisim < hedef) assertEquals("$dk", saat * 60 - 1L, java.time.Duration.between(degisim, hedef).toMinutes())
        }
        assertEquals("2 sa 17 dk", testMetinleri().al(R.string.widget_sa_dk, 2).format("17:54"))
    }

    @Test fun vakitGirinceSonrakineGecer() {
        assertEquals(1, durum(v[3] - 1, 59).kalanDk)
        assertEquals(3, durum(v[3] - 1, 59).siradaki)
        assertEquals(4, durum(v[3]).siradaki)
    }

    @Test fun yatsidanSonraYarininImsaki() {
        val yarin = Vakitler.gun(sakarya, gun.plusDays(1)).dakikalar
        val d = durum(v[5])
        assertTrue(d.yarin)
        assertEquals(0, d.siradaki)
        assertEquals(yarin[0], d.dakikalar[0])
        assertEquals("diğerleri bugünün", v.drop(1), d.dakikalar.drop(1))
        assertFalse(durum(0).yarin)
    }

    @Test fun kerahatEtiketiYalnizcaKerahatte() {
        assertNull(durum(v[4] - 46).kerahatBitis)
        assertEquals(v[4], durum(v[4] - 45).kerahatBitis)
        assertEquals(v[4], durum(v[4] - 1, 59).kerahatBitis)
        assertNull(durum(v[4]).kerahatBitis)
        assertEquals(v[1] + 45, durum(v[1]).kerahatBitis)
        assertEquals(v[2], durum(v[2] - 10).kerahatBitis)
        assertEquals("kullanıcının süresi", v[4], durum(v[4] - 60, k = kerahatlar.map { it.copy(sure = 60) }).kerahatBitis)
    }

    @Test fun kerahatAnahtariSureleriKorur() {
        val k = KerahatKurali(Kerahat.IKINDI, sure = 39, oncesiAcik = true, oncesiDk = 7, bitinceAcik = true)
        assertTrue(k.acik)
        assertEquals(KerahatKurali(Kerahat.IKINDI, sure = 39, oncesiDk = 7), k.acikYap(false))
        assertEquals(KerahatKurali(Kerahat.IKINDI, sure = 39, oncesiDk = 7, baslarkenAcik = true), k.acikYap(false).acikYap(true))
    }

    @Test fun aramadaTurkceHarfSartDegil() {
        val liste = ilceListesi()
        fun ilk(m: String) = Ilceler.ara(liste, m).first().kimlik
        assertEquals("İstanbul/Şişli", ilk("sisli"))
        assertEquals("İstanbul/Şişli", ilk("ŞİŞLİ"))
        assertEquals("İstanbul/Şişli", ilk("SISLI "))
        assertEquals("Sakarya/Adapazarı", ilk("adapa"))
        assertEquals("Iğdır/Merkez", ilk("igdir"))
        assertEquals("İstanbul/Üsküdar", ilk("uskudar istanbul"))
        assertTrue(Ilceler.ara(liste, "izmir").let { l -> l.size == 30 && l.all { it.il == "İzmir" } })
        assertEquals(emptyList<Ilce>(), Ilceler.ara(liste, "  "))
        assertEquals(emptyList<Ilce>(), Ilceler.ara(liste, "xyz"))
        assertTrue("her ilçe tam adıyla bulunur", liste.all { it in Ilceler.ara(liste, Ilceler.sade(it.tamAd)) })
    }

    @Test fun kuralOzeti() {
        val m = testMetinleri()
        assertEquals("10 dk önce, çıkmadan 30 dk önce", m.ozet(NamazKurali(Namaz.OGLE)))
        assertEquals("Vakit girince", m.ozet(NamazKurali(Namaz.OGLE, false, 10, true, false)))
        assertEquals("Kapalı", m.ozet(NamazKurali(Namaz.OGLE, false, 10, false, false)))
    }
}
