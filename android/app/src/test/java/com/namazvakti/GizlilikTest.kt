package com.namazvakti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Uygulamadaki gizlilik politikası, yayımlanan web sayfasıyla aynı olmalı (tools/gizlilik_sayfasi.py). */
class GizlilikTest {
    private val metinler = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/values/strings.xml"))
        .getElementsByTagName("string").let { l -> List(l.length) { l.item(it) } }
        .associate { it.attributes.getNamedItem("name").nodeValue to it.textContent }

    @Test fun webSayfasiUygulamaylaAyni() {
        val sayfa = File("../../docs/gizlilik/index.html").readText()
        val gerekenler = listOf("gizlilik_tarih", "gizlilik_giris") + GIZLILIK_BOLUMLERI.indices.flatMap { listOf("gizlilik_b${it + 1}", "gizlilik_m${it + 1}") }
        gerekenler.forEach { ad ->
            val metin = metinler.getValue(ad).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#x27;")
            assertTrue("$ad web sayfasında yok veya eski; tools/gizlilik_sayfasi.py çalıştır", metin in sayfa)
        }
        assertEquals("bölüm sayısı", metinler.keys.count { it.matches(Regex("gizlilik_b\\d+")) }, GIZLILIK_BOLUMLERI.size)
    }

    /** Play: gizlilik politikasında geliştirici veya uygulama adı ve iletişim yolu bulunmalı. */
    @Test fun gerekliBilgilerVar() {
        val tum = metinler.filterKeys { it.startsWith("gizlilik_") }.values.joinToString(" ")
        listOf("Vakit Çıkmadan", "Apisan", "@gmail.com", "Yürürlük tarihi").forEach { assertTrue(it, it in tum) }
    }
}
