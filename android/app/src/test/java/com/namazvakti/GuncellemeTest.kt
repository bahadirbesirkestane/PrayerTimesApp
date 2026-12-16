package com.namazvakti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ADR-015: eski sürümlerin kayıtları aynen okunmalı. Buradaki metinler eski sürümün yazdığı biçimdir; değiştirme, yenisini ekle. */
class GuncellemeTest {
    /** Kerahat kanalı ayrılırken yalnızca uygulamanın okuyabildiği ses kopyalanır; başkası Android 9–12'de hata verir. */
    @Test fun kerahatKanalinaOkunabilenSesKopyalanir() {
        assertTrue("sessiz", Bildirim.sesKopyalanir(null))
        assertTrue(Bildirim.sesKopyalanir("content://settings/system/notification_sound"))
        assertTrue(Bildirim.sesKopyalanir("content://media/internal/audio/media/42?title=Ping"))
        assertFalse(Bildirim.sesKopyalanir("content://media/external/audio/media/42"))
        assertFalse(Bildirim.sesKopyalanir("content://com.baska.uygulama/ses"))
    }

    private val konum11 = """[{"id":"sakarya","ad":"Sakarya (Serdivan)","enlem":40.78,"boylam":30.42,"bolge":"Europe\/Istanbul"},""" +
        """{"id":"k1764500000000","ad":"Köy","enlem":40.5,"boylam":30.1,"bolge":"Europe\/Istanbul"}]"""

    @Test fun surum11KonumlariKorunur() {
        val k = Depo.konumlariCoz(konum11)
        assertEquals(listOf("sakarya", "k1764500000000"), k.map { it.id })
        assertEquals(Konum("k1764500000000", "Köy", 40.5, 30.1), k[1])
    }

    @Test fun surum11KurallariKorunur() {
        val k = Depo.kurallariCoz("""{"OGLE":{"go":false,"god":25,"v":true,"co":false,"cod":45}}""")
        assertEquals(NamazKurali(Namaz.OGLE, false, 25, true, false, 45), k.single { it.namaz == Namaz.OGLE })
        assertEquals(NamazKurali(Namaz.SABAH), k.single { it.namaz == Namaz.SABAH })
    }

    @Test fun surum11VarsayilanKerahatiAcikKalir() {
        val yaz = Depo.gecis(mapOf("konumlar" to konum11, "aktif" to "sakarya"))
        assertEquals(setOf("kerahat"), yaz.keys)
        val k = Depo.kerahatlariCoz(yaz["kerahat"]).associateBy { it.kerahat }
        assertTrue(k.getValue(Kerahat.IKINDI).baslarkenAcik)
        assertEquals(45, k.getValue(Kerahat.IKINDI).sure)
        assertEquals(KerahatKurali(Kerahat.SABAH), k[Kerahat.SABAH])
    }

    @Test fun surum11KerahatSecimiEzilmez() =
        assertTrue(Depo.gecis(mapOf("konumlar" to konum11, "kerahat" to "{}")).isEmpty())

    @Test fun yeniKurulumBosBaslar() {
        assertTrue(Depo.gecis(emptyMap<String, Any>()).isEmpty())
        assertTrue(Depo.konumlariCoz(null).isEmpty())
        assertTrue(Depo.kerahatlariCoz(null).none { it.baslarkenAcik || it.oncesiAcik || it.bitinceAcik })
    }

    @Test fun guncelSurumdeGecisYok() =
        assertTrue(Depo.gecis(mapOf("surum" to Depo.AYAR_SURUMU, "konumlar" to konum11)).isEmpty())

    /** 1.2 ve öncesinde ölçü kaydı yoktu: güncelleme kimsenin saatini değiştirmez. */
    @Test fun eskiKayittaDiyanetOlcusuKalir() {
        assertEquals(Yontem.DIYANET, Depo.yontemCoz(null))
        assertEquals(Yontem.DIYANET, Depo.yontemCoz("BILINMEYEN"))
        assertEquals(Yontem.SULEYMANIYE, Depo.yontemCoz("SULEYMANIYE"))
        assertEquals(Yontem.DIYANET, Depo.konumlariCoz(konum11).first().yontem)
        assertEquals(listOf("DIYANET", "SULEYMANIYE"), Yontem.entries.map { it.name })
    }

    /** Kayıtlarda enum adları duruyor; adı değişen öğenin ayarı kaybolur. */
    @Test fun kayittaKullanilanAdlarDegismedi() {
        assertEquals(listOf("SABAH", "OGLE", "IKINDI", "AKSAM", "YATSI"), Namaz.entries.map { it.name })
        assertEquals(listOf("SABAH", "ISTIVA", "IKINDI"), Kerahat.entries.map { it.name })
        assertEquals("vakit_uyari", Bildirim.KANAL)
    }

    @Test fun ilceListesiTam() {
        val l = ilceListesi()
        assertEquals(973, l.size)
        assertEquals(973, l.map { it.kimlik }.toSet().size)
        assertEquals(973, l.map { it.enlem to it.boylam }.toSet().size)
        assertEquals(81, l.map { it.il }.toSet().size)
        assertTrue(l.all { it.enlem in 35.8..42.2 && it.boylam in 25.6..44.9 })
        assertEquals("Serdivan, Sakarya", l.single { it.kimlik == "Sakarya/Serdivan" }.tamAd)
        assertEquals("Edirne", l.single { it.kimlik == "Edirne/Merkez" }.tamAd)
        assertFalse(l.any { '|' in it.ad })
    }
}
