package com.namazvakti

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private const val EN_COK_ONCE = 240
private const val EN_COK_SURE = 120
/** En kısa vakitler yaklaşık bu kadar sürer (Süleymaniye ölçüsünde sabah ve akşam 39 dk) */
private const val EN_KISA_VAKIT = 39

@Composable
fun BildirimlerEkrani(konum: Konum, donusSayaci: Int, degistir: (() -> Unit) -> Unit, geri: () -> Unit) {
    val ctx = LocalContext.current
    var kurallar by remember { mutableStateOf(Depo.kurallar(ctx)) }
    var kerahatlar by remember { mutableStateOf(Depo.kerahatKurallari(ctx)) }
    val bugun = remember(konum) { Vakitler.gun(konum, LocalDate.now(konum.zone)) }

    Sayfa(ust = { SayfaBasligi(R.string.bildirimler, geri) }) {
        kurallar.forEach { k ->
            NamazKarti(k) { yeni ->
                kurallar = kurallar.map { if (it.namaz == yeni.namaz) yeni else it }
                degistir { Depo.kurallariKaydet(ctx, kurallar) }
            }
        }
        Baslik(stringResource(R.string.kerahat_vakitleri), Modifier.padding(top = 16.dp), boy = 20)
        Govde(stringResource(R.string.kerahat_aciklama))
        Govde(stringResource(if (konum.yontem.kerahat == null) R.string.kerahat_kaynak else R.string.kerahat_kaynak_s))
        Kart {
            kerahatlar.forEachIndexed { i, k ->
                if (i > 0) Cizgi()
                KerahatSatiri(k, bugun, sureAyari = konum.yontem.kerahat == null) { yeni ->
                    kerahatlar = kerahatlar.map { if (it.kerahat == yeni.kerahat) yeni else it }
                    degistir { Depo.kerahatKurallariniKaydet(ctx, kerahatlar) }
                }
            }
        }
        Baslik(stringResource(R.string.ses_baslik), Modifier.padding(top = 16.dp), boy = 20)
        Govde(stringResource(R.string.ses_aciklama))
        Kart(Modifier.padding(bottom = 16.dp)) {
            SesSatiri(R.string.ses_vakit, Bildirim.KANAL, donusSayaci)
            Cizgi()
            SesSatiri(R.string.ses_kerahat, Bildirim.KERAHAT_KANALI, donusSayaci)
        }
    }
}

/** Sesi telefonun kendi ayar ekranı seçtirir; dönünce ([donusSayaci]) adı yeniden okunur. */
@Composable
private fun SesSatiri(baslik: Int, kanal: String, donusSayaci: Int) {
    val ctx = LocalContext.current
    val ses = remember(donusSayaci) { Bildirim.sesAdi(ctx, kanal) }
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { sesAyariniAc(ctx, kanal) }.heightIn(min = 66.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(baslik), color = renk.yazi, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Govde(ses, boy = 14)
        }
        Ikon(R.drawable.ic_sag, renk.soluk, 20.dp)
    }
}

@Composable
private fun NamazKarti(k: NamazKurali, degisti: (NamazKurali) -> Unit) {
    var acik by rememberSaveable { mutableStateOf(false) }
    Kart {
        Row(
            Modifier.fillMaxWidth().acilir(acik) { acik = !acik }.heightIn(min = 66.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
        ) {
            Ikon(VAKIT_IKONLARI[k.namaz.giris], renk.vurgu)
            Column(Modifier.weight(1f)) {
                Text(stringResource(k.namaz.ad), color = renk.yazi, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Govde(LocalContext.current.metinler().ozet(k), boy = 14)
            }
            Ikon(if (acik) R.drawable.ic_yukari else R.drawable.ic_asagi, renk.soluk, 20.dp)
        }
        if (acik) {
            Cizgi()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                KuralSatiri(R.string.kural_girmeden, k.girisOncesiAcik, { degisti(k.copy(girisOncesiAcik = it)) }, k.girisOncesiDk) { degisti(k.copy(girisOncesiDk = it)) }
                KuralSatiri(R.string.kural_girince, k.vaktindeAcik, { degisti(k.copy(vaktindeAcik = it)) })
                KuralSatiri(R.string.kural_cikmadan, k.cikisOncesiAcik, { degisti(k.copy(cikisOncesiAcik = it)) }, k.cikisOncesiDk) { degisti(k.copy(cikisOncesiDk = it)) }
                if (k.cikisOncesiAcik && k.cikisOncesiDk >= EN_KISA_VAKIT) Govde(stringResource(R.string.cikmadan_not), Modifier.padding(bottom = 10.dp), boy = 14)
            }
        }
    }
}

/** Tek anahtar (ADR-020): açılınca "başlarken" haber verir, kapanınca hepsi kapanır. Ayrıntılar satıra dokununca da açılır. */
@Composable
private fun KerahatSatiri(k: KerahatKurali, bugun: GunVakitleri, sureAyari: Boolean, degisti: (KerahatKurali) -> Unit) {
    var ayrinti by rememberSaveable { mutableStateOf(false) }
    val ad = stringResource(k.kerahat.ad)
    val (bas, son) = bugun.aralik(k)
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).acilir(ayrinti) { ayrinti = !ayrinti }.heightIn(min = 66.dp).padding(vertical = 10.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(ad, color = renk.yazi, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Govde(stringResource(R.string.kerahat_bugun, Vakitler.saat(bas), Vakitler.saat(son)), boy = 14)
                }
                Ikon(if (ayrinti) R.drawable.ic_yukari else R.drawable.ic_asagi, renk.soluk, 20.dp)
            }
            Switch(k.acik, { degisti(k.acikYap(it)); ayrinti = it }, Modifier.padding(start = 12.dp).semantics { contentDescription = ad })
        }
        if (ayrinti) Column(Modifier.padding(bottom = 8.dp)) {
            KuralSatiri(R.string.kerahat_onceden, k.oncesiAcik, { degisti(k.copy(oncesiAcik = it)) }, k.oncesiDk) { degisti(k.copy(oncesiDk = it)) }
            KuralSatiri(R.string.kerahat_baslarken, k.baslarkenAcik, { degisti(k.copy(baslarkenAcik = it)) })
            KuralSatiri(R.string.kerahat_bitince, k.bitinceAcik, { degisti(k.copy(bitinceAcik = it)) })
            if (sureAyari) KuralSatiri(R.string.kerahat_sure, null, {}, k.sure, EN_COK_SURE) { degisti(k.copy(sure = it)) }
        }
    }
}

@Composable
private fun Modifier.acilir(acik: Boolean, tikla: () -> Unit): Modifier {
    val durum = stringResource(if (acik) R.string.acildi else R.string.kapandi)
    return clickable(role = Role.Button, onClick = tikla).semantics { stateDescription = durum }
}

/** [acik] null ise anahtarsız satır (yalnızca süre) */
@Composable
private fun KuralSatiri(etiket: Int, acik: Boolean?, acikDegisti: (Boolean) -> Unit, dk: Int? = null, enCok: Int = EN_COK_ONCE, dkDegisti: (Int) -> Unit = {}) {
    val ad = stringResource(etiket)
    var seciliyor by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.heightIn(min = 56.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        // Anahtarın ve sürenin kendi etiketi var; yazı ayrıca okunmasın
        Text(ad, Modifier.weight(1f).clearAndSetSemantics {}, color = renk.yazi, fontSize = 16.sp)
        if (dk != null) {
            val okunus = stringResource(R.string.dakika_sec, ad, dk)
            Row(
                Modifier.clip(RoundedCornerShape(14.dp)).background(renk.zemin).clickable(role = Role.Button) { seciliyor = true }
                    .semantics { contentDescription = okunus }.heightIn(min = 48.dp).padding(horizontal = 12.dp),
                Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.dakika, dk), Modifier.clearAndSetSemantics {}, color = renk.yazi, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Ikon(R.drawable.ic_asagi, renk.soluk, 16.dp)
            }
        }
        if (acik != null) Switch(acik, acikDegisti, Modifier.semantics { contentDescription = ad })
    }
    if (seciliyor && dk != null) DakikaSecici(ad, dk, enCok, { seciliyor = false }) { seciliyor = false; dkDegisti(it) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DakikaSecici(baslik: String, dk: Int, enCok: Int, kapat: () -> Unit, sec: (Int) -> Unit) {
    var metin by rememberSaveable { mutableStateOf(dk.toString()) }
    val deger = metin.toIntOrNull()?.takeIf { it in 1..enCok }
    AlertDialog(
        onDismissRequest = kapat,
        title = { Text(baslik, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20, 30, 45, 60).forEach { d ->
                        FilterChip(deger == d, { metin = d.toString() }, { Text(stringResource(R.string.dakika, d), fontSize = 15.sp) })
                    }
                }
                OutlinedTextField(
                    metin, { metin = it.filter { c -> c in '0'..'9' }.take(3) }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.dakika_birim)) }, singleLine = true, isError = deger == null,
                    supportingText = { if (deger == null) Text(stringResource(R.string.dakika_sinir, enCok)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { deger?.let(sec) }),
                )
            }
        },
        confirmButton = { TextButton({ deger?.let(sec) }, enabled = deger != null) { Text(stringResource(R.string.tamam), fontSize = 16.sp) } },
        dismissButton = { TextButton(kapat) { Text(stringResource(R.string.vazgec), fontSize = 16.sp) } },
    )
}
