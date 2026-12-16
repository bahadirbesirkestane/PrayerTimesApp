package com.namazvakti

import android.content.Context
import androidx.annotation.StringRes
import java.time.Duration
import java.time.ZonedDateTime

/** strings.xml'e erişim. Birim testi dosyayı doğrudan okur, böylece bildirim metinleri cihazsız sınanır. */
fun interface Metinler {
    fun al(@StringRes id: Int, vararg degerler: Any): String
}

fun Context.metinler() = Metinler { id, degerler -> getString(id, *degerler) }

/** Günün altı vakti, sırasıyla */
val VAKIT_ADLARI = listOf(R.string.imsak, R.string.gunes, R.string.ogle, R.string.ikindi, R.string.aksam, R.string.yatsi)

val Yontem.ad: Int
    @StringRes get() = when (this) {
        Yontem.DIYANET -> R.string.yontem_diyanet
        Yontem.SULEYMANIYE -> R.string.yontem_suleymaniye
    }

val Namaz.ad: Int
    @StringRes get() = when (this) {
        Namaz.SABAH -> R.string.sabah
        Namaz.OGLE -> R.string.ogle
        Namaz.IKINDI -> R.string.ikindi
        Namaz.AKSAM -> R.string.aksam
        Namaz.YATSI -> R.string.yatsi
    }

val Kerahat.ad: Int
    @StringRes get() = when (this) {
        Kerahat.SABAH -> R.string.kerahat_sabah
        Kerahat.ISTIVA -> R.string.kerahat_istiva
        Kerahat.IKINDI -> R.string.kerahat_ikindi
    }

/** Bildirim başlığı; kalan süre gerçek saate göre hesaplanır (gecikme olursa doğru kalır). */
fun Metinler.baslik(u: Uyari, simdi: ZonedDateTime): String {
    val kalan = ((Duration.between(simdi, u.hedef).seconds + 30) / 60).coerceAtLeast(0)
    val namaz = u.namaz?.let { al(it.ad) } ?: ""
    return when (u.tip) {
        UyariTipi.GIRIS_ONCESI -> if (kalan > 0) al(R.string.b_vakte_kaldi, namaz, kalan) else al(R.string.b_vakit_girdi, namaz)
        UyariTipi.VAKTINDE -> al(R.string.b_vakit_girdi, namaz)
        UyariTipi.CIKIS_ONCESI -> al(R.string.b_cikmaya_kaldi, namaz, kalan)
        UyariTipi.KERAHAT_ONCESI -> if (kalan > 0) al(R.string.b_kerahate_kaldi, kalan) else al(R.string.b_kerahat_basladi)
        UyariTipi.KERAHAT_BASI -> al(R.string.b_kerahat_basladi)
        UyariTipi.KERAHAT_SONU -> al(R.string.b_kerahat_bitti)
    }
}

fun Metinler.govde(u: Uyari, konum: Konum): String {
    val n = u.namaz
    val saat = Vakitler.saat(u.hedef)
    return when {
        n == Namaz.YATSI && u.tip == UyariTipi.CIKIS_ONCESI && konum.yontem.yatsiSonu != null -> al(R.string.b_yatsi_sonu_govde, saat, konum.ad)
        n != null && u.tip == UyariTipi.CIKIS_ONCESI -> al(R.string.b_cikis_govde, al(VAKIT_ADLARI[n.cikis]), saat, konum.ad)
        n != null -> al(R.string.b_giris_govde, al(VAKIT_ADLARI[n.giris]), saat, konum.ad)
        u.tip == UyariTipi.KERAHAT_SONU -> al(R.string.b_giris_govde, al(u.kerahat!!.ad), saat, konum.ad)
        else -> al(R.string.b_kerahat_govde, al(u.kerahat!!.ad), saat, Vakitler.saat(u.kerahatBitis!!), konum.ad)
    }
}

/** Bildirimler ekranındaki tek satırlık özet: "10 dk önce, çıkmadan 30 dk önce" */
fun Metinler.ozet(k: NamazKurali): String = listOfNotNull(
    al(R.string.ozet_once, k.girisOncesiDk).takeIf { k.girisOncesiAcik },
    al(R.string.ozet_girince).takeIf { k.vaktindeAcik },
    al(R.string.ozet_cikmadan, k.cikisOncesiDk).takeIf { k.cikisOncesiAcik },
).ifEmpty { listOf(al(R.string.ozet_kapali)) }.joinToString(", ").replaceFirstChar { it.uppercaseChar() }
