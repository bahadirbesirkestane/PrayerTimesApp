package com.namazvakti

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** İlk açılış, 2. adım. İzinler verilmeden de geçilebilir. */
@Composable
fun IlkIzinler(izinler: IzinDurumu, bitti: () -> Unit) = Sayfa(16.dp) {
    Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
        Baslik(stringResource(R.string.ilk_izin_baslik), boy = 28)
        Govde(stringResource(R.string.ilk_izin_aciklama), boy = 16)
    }
    IzinKarti(R.drawable.ic_zil, R.string.izin_bildirim, R.string.izin_bildirim_aciklama, R.string.izin_bildirim_dugme, izinler.bildirim, izinler.bildirimiAc)
    IzinKarti(R.drawable.ic_saat, R.string.izin_zaman, R.string.izin_zaman_aciklama, R.string.izin_zaman_dugme, izinler.kesinZaman, izinler.kesinZamaniAc)
    if (izinler.tamam) AnaDugme(R.string.izin_bitti, tikla = bitti)
    else TextButton(bitti, Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
        Text(stringResource(R.string.izin_simdi_degil), fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun IzinKarti(ikon: Int, baslik: Int, aciklama: Int, dugme: Int, verildi: Boolean, iste: () -> Unit) = Kart {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Ikon(ikon, renk.vurgu, 26.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Baslik(stringResource(baslik))
                Govde(stringResource(aciklama))
            }
        }
        if (verildi) Row(Modifier.heightIn(min = 32.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Ikon(R.drawable.ic_tamam, renk.vurgu, 26.dp)
            Text(stringResource(R.string.izin_verildi), color = renk.vurgu, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        } else AnaDugme(dugme, tikla = iste)
    }
}

@Composable
fun AyarlarEkrani(konum: Konum, git: (Ekran) -> Unit, geri: () -> Unit) = Sayfa(16.dp, { SayfaBasligi(R.string.ayarlar, geri) }) {
    val ctx = LocalContext.current
    Kart {
        AyarSatiri(R.drawable.ic_konum, R.string.konum, konum.ad) { git(Ekran.KONUM) }
        Cizgi()
        AyarSatiri(R.drawable.ic_zil, R.string.bildirimler, stringResource(R.string.ayar_bildirim_aciklama)) { git(Ekran.BILDIRIMLER) }
        Cizgi()
        AyarSatiri(R.drawable.ic_saat, R.string.yontem_baslik, stringResource(konum.yontem.ad)) { git(Ekran.YONTEM) }
    }
    Kart {
        AyarSatiri(R.drawable.ic_bilgi, R.string.amac_baslik, stringResource(R.string.amac_ozet)) { git(Ekran.AMAC) }
        Cizgi()
        AyarSatiri(R.drawable.ic_ogle, R.string.hesap_baslik) { git(Ekran.HESAP) }
        Cizgi()
        AyarSatiri(R.drawable.ic_soru, R.string.yardim_baslik, stringResource(R.string.yardim_ozet)) { git(Ekran.YARDIM) }
        Cizgi()
        AyarSatiri(R.drawable.ic_kilit, R.string.gizlilik_baslik, stringResource(R.string.gizlilik_ozet)) { git(Ekran.GIZLILIK) }
    }
    Kart {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), Arrangement.spacedBy(10.dp)) {
            Baslik(stringResource(R.string.hakkinda), boy = 17)
            Govde(stringResource(R.string.hakkinda_resmi))
            Govde(stringResource(R.string.hakkinda_gizlilik))
            val surum = remember { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty() }
            Govde(stringResource(R.string.surum, surum), boy = 14)
        }
    }
}

@Composable
private fun AyarSatiri(ikon: Int, baslik: Int, aciklama: String? = null, tikla: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = tikla).heightIn(min = 66.dp).padding(horizontal = 16.dp, vertical = 10.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Ikon(ikon, renk.vurgu)
    Column(Modifier.weight(1f)) {
        Text(stringResource(baslik), color = renk.yazi, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        if (aciklama != null) Govde(aciklama, boy = 14)
    }
    Ikon(R.drawable.ic_sag, renk.soluk, 20.dp)
}

@Composable
fun AmacEkrani(git: (Ekran) -> Unit, geri: () -> Unit) = Sayfa(16.dp, { SayfaBasligi(R.string.amac_baslik, geri) }) {
    MetinKarti(R.string.amac_neden_baslik, R.string.amac_neden, R.string.amac_niyet)
    MetinKarti(R.string.amac_vakit_baslik, R.string.amac_vakit_1, R.string.amac_vakit_2, R.string.amac_vakit_3) {
        AnaDugme(R.string.amac_vakit_dugme, Modifier.padding(top = 4.dp)) { git(Ekran.HESAP) }
    }
    MetinKarti(R.string.amac_soz_baslik, R.string.amac_soz_1, R.string.amac_soz_2, R.string.amac_soz_3)
    Spacer(Modifier.height(8.dp))
}

/** Bölüm başlıkları ve metinleri, sırasıyla. Web sayfası da bu sırayla üretilir (tools/gizlilik_sayfasi.py). */
val GIZLILIK_BOLUMLERI = listOf(
    R.string.gizlilik_b1 to R.string.gizlilik_m1, R.string.gizlilik_b2 to R.string.gizlilik_m2, R.string.gizlilik_b3 to R.string.gizlilik_m3,
    R.string.gizlilik_b4 to R.string.gizlilik_m4, R.string.gizlilik_b5 to R.string.gizlilik_m5, R.string.gizlilik_b6 to R.string.gizlilik_m6,
    R.string.gizlilik_b7 to R.string.gizlilik_m7, R.string.gizlilik_b8 to R.string.gizlilik_m8, R.string.gizlilik_b9 to R.string.gizlilik_m9,
)

/** Play, gizlilik politikasının uygulamanın içinde de bulunmasını ister; internet olmadığı için metnin kendisi gösterilir. */
@Composable
fun GizlilikEkrani(geri: () -> Unit) = Sayfa(16.dp, { SayfaBasligi(R.string.gizlilik_baslik, geri) }) {
    SelectionContainer {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
            Govde(stringResource(R.string.gizlilik_tarih), boy = 14)
            Govde(stringResource(R.string.gizlilik_giris), renk = renk.yazi, boy = 16)
            GIZLILIK_BOLUMLERI.forEach { (b, m) -> MetinKarti(b, m) }
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun MetinKarti(baslik: Int, vararg metinler: Int, alt: @Composable () -> Unit = {}) = Kart {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), Arrangement.spacedBy(10.dp)) {
        Baslik(stringResource(baslik))
        metinler.forEach { Govde(stringResource(it), renk = renk.yazi, boy = 16) }
        alt()
    }
}

/** Hesap ölçüsü seçimi (ADR-028): iki seçenek ve bugünün saatleri yan yana. */
@Composable
fun YontemEkrani(konum: Konum, donusSayaci: Int, degistir: (() -> Unit) -> Unit, geri: () -> Unit) = Sayfa(16.dp, { SayfaBasligi(R.string.yontem_baslik, geri) }) {
    val ctx = LocalContext.current
    Govde(stringResource(R.string.yontem_giris), renk = renk.yazi, boy = 16)
    Kart(Modifier.selectableGroup()) {
        Yontem.entries.forEachIndexed { i, y ->
            if (i > 0) Cizgi()
            val secili = y == konum.yontem
            Row(
                Modifier.fillMaxWidth().selectable(secili, role = Role.RadioButton) { if (!secili) degistir { Depo.yontem(ctx, y) } }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
            ) {
                RadioButton(secili, onClick = null)
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(y.ad), color = renk.yazi, fontSize = 17.sp, fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium)
                    Govde(stringResource(if (y == Yontem.DIYANET) R.string.yontem_diyanet_aciklama else R.string.yontem_suleymaniye_aciklama))
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(renk.kerahat).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        Ikon(R.drawable.ic_bilgi, renk.kerahatYazi)
        Govde(stringResource(R.string.yontem_oruc), Modifier.weight(1f), renk = renk.kerahatYazi)
    }
    Baslik(stringResource(R.string.yontem_bugun, konum.ad), Modifier.padding(top = 8.dp))
    val gunler = remember(konum.id, donusSayaci) {
        val bugun = LocalDate.now(konum.zone)
        Yontem.entries.map { Vakitler.gun(konum.copy(yontem = it), bugun) }
    }
    Kart {
        YontemSatiri(null, stringResource(R.string.yontem_sutun_diyanet), stringResource(R.string.yontem_sutun_suleymaniye))
        VAKIT_ADLARI.forEachIndexed { i, ad ->
            Cizgi()
            YontemSatiri(stringResource(ad), Vakitler.saat(gunler[0].dakikalar[i]), Vakitler.saat(gunler[1].dakikalar[i]))
        }
    }
    Govde(stringResource(R.string.yontem_yatsi_sonu, Vakitler.saat(gunler[1].yatsiSonu!!)))
    Govde(stringResource(R.string.yontem_kaynak))
    Spacer(Modifier.height(8.dp))
}

/** [ad] null ise sütun başlıkları */
@Composable
private fun YontemSatiri(ad: String?, sol: String, sag: String) = Row(
    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.heightIn(min = 46.dp).padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    Text(ad.orEmpty(), Modifier.weight(1f), color = renk.yazi, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    listOf(sol to 1f, sag to 1.4f).forEach { (metin, en) ->
        Text(metin, Modifier.weight(en), color = if (ad == null) renk.soluk else renk.yazi, fontSize = if (ad == null) 14.sp else 17.sp,
            textAlign = TextAlign.End, style = TextStyle(fontFeatureSettings = "tnum"))
    }
}

@Composable
fun HesapEkrani(yontem: Yontem, git: (Ekran) -> Unit, geri: () -> Unit) = Sayfa(16.dp, { SayfaBasligi(R.string.hesap_baslik, geri) }) {
    Govde(stringResource(R.string.hesap_giris), renk = renk.yazi, boy = 16)
    Baslik(stringResource(R.string.hesap_adimlar_baslik), Modifier.padding(top = 8.dp))
    Kart {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
            listOf(R.string.hesap_adim_1, R.string.hesap_adim_2, R.string.hesap_adim_3).forEachIndexed { i, adim ->
                Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(14.dp)) {
                    Text("${i + 1}", color = renk.vurgu, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                    Govde(stringResource(adim), Modifier.weight(1f), renk = renk.yazi, boy = 16)
                }
            }
        }
    }
    Baslik(stringResource(R.string.hesap_yontem_baslik), Modifier.padding(top = 8.dp))
    val diyanet = yontem == Yontem.DIYANET
    Govde(stringResource(if (diyanet) R.string.hesap_yontem else R.string.hesap_yontem_s), renk = renk.yazi, boy = 16)
    VakitTablosu(if (diyanet) R.string.hesap_imsak else R.string.hesap_imsak_s, R.string.hesap_gunes, R.string.hesap_ogle, R.string.hesap_ikindi, R.string.hesap_aksam,
        if (diyanet) R.string.hesap_yatsi else R.string.hesap_yatsi_s)
    Govde(stringResource(if (diyanet) R.string.hesap_pay else R.string.hesap_pay_s))
    AnaDugme(R.string.hesap_ayrinti_dugme) { git(Ekran.HESAP_AYRINTI) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(renk.kerahat).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        Ikon(R.drawable.ic_bilgi, renk.kerahatYazi)
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.hesap_dogruluk_baslik), color = renk.kerahatYazi, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Govde(stringResource(if (diyanet) R.string.hesap_dogruluk else R.string.hesap_dogruluk_s), renk = renk.kerahatYazi)
            Govde(stringResource(R.string.hesap_not), renk = renk.kerahatYazi)
        }
    }
    Spacer(Modifier.height(8.dp))
}

/** Vakit sırasıyla altı açıklama */
@Composable
private fun VakitTablosu(vararg aciklamalar: Int) {
    val adGenisligi = with(LocalDensity.current) { 16.sp.toDp() * 4.25f }   // açıklamalar büyük yazıda da aynı hizada başlasın
    Kart {
        aciklamalar.forEachIndexed { i, aciklama ->
            if (i > 0) Cizgi()
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Ikon(VAKIT_IKONLARI[i], renk.vurgu, 22.dp)
                Text(stringResource(VAKIT_ADLARI[i]), Modifier.width(adGenisligi), color = renk.yazi, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Govde(stringResource(aciklama), Modifier.weight(1f))
            }
        }
    }
}

/** Formüllerin tamamı, sayısal bir örnek ve kurumlar arasındaki fark. PrayerCalc değişirse burası da güncellenir (ADR-027). */
@Composable
fun HesapAyrintiEkrani(yontem: Yontem, geri: () -> Unit) = Sayfa(16.dp, { SayfaBasligi(R.string.ayrinti_baslik, geri) }) {
    Govde(stringResource(R.string.ayrinti_giris), renk = renk.yazi, boy = 16)
    FormulKarti(R.string.ayrinti_gunes_baslik, R.string.ayrinti_gunes, R.string.ayrinti_gunes_formul, R.string.ayrinti_gunes_not)
    FormulKarti(R.string.ayrinti_ogle_baslik, null, R.string.ayrinti_ogle_formul, R.string.ayrinti_ogle_not)
    FormulKarti(R.string.ayrinti_aci_baslik, null, R.string.ayrinti_aci_formul, R.string.ayrinti_aci_not)
    Baslik(stringResource(R.string.ayrinti_olcu_baslik), Modifier.padding(top = 8.dp))
    if (yontem == Yontem.DIYANET) {
        VakitTablosu(R.string.ayrinti_olcu_imsak, R.string.ayrinti_olcu_gunes, R.string.ayrinti_olcu_ogle,
            R.string.ayrinti_olcu_ikindi, R.string.ayrinti_olcu_aksam, R.string.ayrinti_olcu_yatsi)
        Govde(stringResource(R.string.ayrinti_olcu_not))
    } else {
        VakitTablosu(R.string.ayrinti_olcu_imsak_s, R.string.ayrinti_olcu_gunes_s, R.string.ayrinti_olcu_ogle_s,
            R.string.ayrinti_olcu_ikindi_s, R.string.ayrinti_olcu_aksam_s, R.string.ayrinti_olcu_yatsi_s)
        Govde(stringResource(R.string.ayrinti_olcu_not_s))
    }
    FormulKarti(R.string.ayrinti_ornek_baslik, R.string.ayrinti_ornek_giris, R.string.ayrinti_ornek_formul, R.string.ayrinti_ornek_sonuc)
    Baslik(stringResource(R.string.ayrinti_fark_baslik), Modifier.padding(top = 8.dp))
    Govde(stringResource(R.string.ayrinti_fark_1), renk = renk.yazi, boy = 16)
    Kart {
        listOf(
            R.string.ayrinti_fark_diyanet_ad to R.string.ayrinti_fark_diyanet,
            R.string.ayrinti_fark_suleymaniye_ad to R.string.ayrinti_fark_suleymaniye,
            R.string.ayrinti_fark_diger_ad to R.string.ayrinti_fark_diger,
        ).forEachIndexed { i, (ad, aciklama) ->
            if (i > 0) Cizgi()
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(16.dp, 12.dp), Arrangement.spacedBy(2.dp)) {
                Text(stringResource(ad), color = renk.yazi, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Govde(stringResource(aciklama))
            }
        }
    }
    Govde(stringResource(R.string.ayrinti_fark_not))
    MetinKarti(R.string.ayrinti_sinir_baslik, R.string.ayrinti_sinir)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun FormulKarti(baslik: Int, giris: Int?, formul: Int, aciklama: Int) = Kart {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), Arrangement.spacedBy(10.dp)) {
        Baslik(stringResource(baslik))
        if (giris != null) Govde(stringResource(giris))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(renk.zemin).padding(12.dp), Arrangement.spacedBy(6.dp)) {
            stringResource(formul).split('\n').forEach { Govde(it, renk = renk.yazi, boy = 16) }   // satır satır: uzun formül kırılınca karışmasın
        }
        Govde(stringResource(aciklama))
    }
}

@Composable
fun YardimEkrani(izinler: IzinDurumu, geri: () -> Unit) = Sayfa(16.dp, { SayfaBasligi(R.string.yardim_baslik, geri) }) {
    val ctx = LocalContext.current
    Govde(stringResource(R.string.yardim_giris), renk = renk.yazi, boy = 16)
    IzinKarti(R.drawable.ic_saat, R.string.yardim_1_baslik, R.string.yardim_1, R.string.izin_zaman_dugme, izinler.kesinZaman, izinler.kesinZamaniAc)
    Kart {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), Arrangement.spacedBy(4.dp)) {
            Baslik(stringResource(R.string.yardim_2_baslik))
            Govde(stringResource(R.string.yardim_2))
            AnaDugme(R.string.yardim_2_dugme, Modifier.padding(top = 10.dp)) { uygulamaBilgileriniAc(ctx) }
        }
    }
    Kart {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), Arrangement.spacedBy(4.dp)) {
            Baslik(stringResource(R.string.yardim_3_baslik))
            Govde(stringResource(R.string.yardim_3))
        }
    }
    Govde(stringResource(R.string.yardim_pil))
}
