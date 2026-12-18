package com.namazvakti

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

enum class Ekran { ANA, KONUM, BILDIRIMLER, AYARLAR, AMAC, YONTEM, HESAP, HESAP_AYRINTI, YARDIM, GIZLILIK }

/** Ekranlar arası geçiş. Alt menü yok; ana ekrandan açılan her ekran geri düğmesiyle kapanır. */
@Composable
fun Uygulama(donusSayaci: Int) {
    val ctx = LocalContext.current
    var surum by remember { mutableIntStateOf(0) }
    /** Açık ekranların adları, en üstteki sonda */
    var yigin by rememberSaveable { mutableStateOf(arrayListOf(Ekran.ANA.name)) }
    var izinAdimi by rememberSaveable { mutableStateOf(false) }

    val degistir: (() -> Unit) -> Unit = { kaydet -> Planlayici.ayarDegistir(ctx, kaydet); surum++ }
    val git: (Ekran) -> Unit = { if (yigin.last() != it.name) yigin = ArrayList(yigin + it.name) }
    val geri: () -> Unit = { if (yigin.size > 1) yigin = ArrayList(yigin.dropLast(1)) }
    val izinler = izinDurumu(donusSayaci + surum)
    val konum = remember(surum, donusSayaci) { Depo.aktifKonum(ctx) }

    Box(Modifier.fillMaxSize().background(renk.zemin)) {
        when {
            // Hazır konum gelmez: önce il ve ilçe seçilir, sonra izinler anlatılır
            konum == null -> IlkKonum { ilce -> izinAdimi = !izinler.tamam; degistir { Depo.konumEkle(ctx, ilce) } }
            izinAdimi -> IlkIzinler(izinler) { izinAdimi = false }
            else -> {
                BackHandler(enabled = yigin.size > 1, onBack = geri)
                val ekran = Ekran.valueOf(yigin.last())
                key(ekran) {
                    when (ekran) {
                        Ekran.ANA -> AnaEkran(konum, surum + donusSayaci, izinler, git)
                        Ekran.KONUM -> KonumEkrani(surum, degistir, geri)
                        Ekran.BILDIRIMLER -> BildirimlerEkrani(konum, donusSayaci, degistir, geri)
                        Ekran.AYARLAR -> AyarlarEkrani(konum, git, geri)
                        Ekran.AMAC -> AmacEkrani(git, geri)
                        Ekran.YONTEM -> YontemEkrani(konum, donusSayaci, degistir, geri)
                        Ekran.HESAP -> HesapEkrani(konum.yontem, git, geri)
                        Ekran.HESAP_AYRINTI -> HesapAyrintiEkrani(konum.yontem, geri)
                        Ekran.YARDIM -> YardimEkrani(izinler, geri)
                        Ekran.GIZLILIK -> GizlilikEkrani(geri)
                    }
                }
            }
        }
    }
}
