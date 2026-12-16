package com.namazvakti

import android.content.Context
import java.text.Normalizer
import java.util.Locale

/** Bir ilçe ve merkezinin koordinatı. Büyükşehir olmayan illerin il merkezi "Merkez" adıyla durur. */
data class Ilce(val il: String, val ad: String, val enlem: Double, val boylam: Double) {
    /** Kayıtlı konumun kimliği. Güncellemeler arasında değişmemeli. */
    val kimlik get() = "$il/$ad"
    val tamAd get() = if (ad == MERKEZ) il else "$ad, $il"

    companion object { const val MERKEZ = "Merkez" }
}

/** 81 il, 973 ilçe. Uygulamaya gömülü liste; tools/ilce_listesi.py üretir (kaynak: Wikidata, CC0). */
object Ilceler {
    @Volatile private var liste: List<Ilce>? = null

    fun hepsi(ctx: Context): List<Ilce> = liste
        ?: coz(ctx.assets.open("ilceler.txt").bufferedReader().use { it.readText() }).also { liste = it }

    fun coz(metin: String): List<Ilce> = metin.lineSequence().filter { it.isNotBlank() }.map { satir ->
        val (il, ad, enlem, boylam) = satir.trim().split('|')
        Ilce(il, ad, enlem.toDouble(), boylam.toDouble())
    }.toList()

    /** Büyük/küçük harf, Türkçe harf ve şapka farkını siler: "Şişli" → "sisli", "Iğdır" → "igdir". */
    fun sade(metin: String): String = Normalizer.normalize(metin.replace('ı', 'i').replace('I', 'i'), Normalizer.Form.NFD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }.lowercase(Locale.ROOT)

    /** Yazılan her kelime ilçe veya il adındaki bir kelimenin başı olmalı. Adı uyan ilçeler, yalnızca ili uyanlardan önce gelir. */
    fun ara(liste: List<Ilce>, metin: String): List<Ilce> {
        fun kelimeler(m: String) = sade(m).split(' ', ',', '(', ')').filter { it.isNotEmpty() }
        val aranan = kelimeler(metin)
        if (aranan.isEmpty()) return emptyList()
        fun uyar(adlar: List<String>) = aranan.all { a -> adlar.any { it.startsWith(a) } }
        return liste.filter { uyar(kelimeler(it.ad) + kelimeler(it.il)) }
            .sortedBy { if (uyar(kelimeler(if (it.ad == Ilce.MERKEZ) it.il else it.ad))) 0 else 1 }
    }
}
