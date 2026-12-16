package com.namazvakti

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", Locale.forLanguageTag("tr-TR"))

/** Yalnızca ekran görünürken, dakika başlarında yenilenir. */
@Composable
private fun simdi(bolge: ZoneId, yenile: Int): ZonedDateTime {
    var an by remember(bolge, yenile) { mutableStateOf(ZonedDateTime.now(bolge)) }
    val yasam = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(bolge, yenile) {
        yasam.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                an = ZonedDateTime.now(bolge)
                delay(60_000L - System.currentTimeMillis() % 60_000L)
            }
        }
    }
    return an
}

@Composable
fun AnaEkran(konum: Konum, yenile: Int, izinler: IzinDurumu, git: (Ekran) -> Unit) {
    val ctx = LocalContext.current
    val an = simdi(konum.zone, yenile)
    val kerahatlar = remember(yenile) { Depo.kerahatKurallari(ctx) }
    val durum = remember(an, konum, kerahatlar) { Vakitler.durum(konum, kerahatlar, an) }
    val yatay = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            Manzara(renk.koyu, Modifier.matchParentSize())
            Column(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                UstDugmeler(konum.ad, git)
                Spacer(Modifier.height(20.dp))
                KalanSure(durum)
                Text(an.format(TARIH), Modifier.padding(top = 4.dp), color = renk.gokYazi, fontSize = 16.sp, textAlign = TextAlign.Center)
                durum.kerahatBitis?.let { KerahatEtiketi(it) }
                // Tepelerin görüneceği boşluk; etiket varken manzara zıplamasın diye daralır
                Spacer(Modifier.height(if (durum.kerahatBitis != null) 74.dp else 112.dp))
            }
        }
        Column(
            Modifier.offset(y = (-24).dp).windowInsetsPadding(yatay).widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!izinler.bildirim) IzinUyarisi(R.string.uyari_kapali, R.string.uyari_ac, izinler.bildirimiAc)
            else if (!izinler.kesinZaman) IzinUyarisi(R.string.uyari_gecikebilir, R.string.uyari_duzelt, izinler.kesinZamaniAc)
            VakitListesi(durum)
        }
        Spacer(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)))
    }
}

@Composable
private fun UstDugmeler(ad: String, git: (Ekran) -> Unit) = Row(Modifier.widthIn(max = 600.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    Box(Modifier.weight(1f)) {
        Row(
            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(renk.gokDugme)
                .clickable(onClickLabel = stringResource(R.string.konum_degistir), role = Role.Button) { git(Ekran.KONUM) }
                .padding(horizontal = 14.dp, vertical = 6.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            Ikon(R.drawable.ic_konum, renk.gokYazi, 20.dp)
            Text(ad, Modifier.weight(1f, fill = false), color = renk.gokYazi, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Ikon(R.drawable.ic_asagi, renk.gokYazi, 18.dp)
        }
    }
    listOf(Triple(R.drawable.ic_zil, R.string.bildirimler, Ekran.BILDIRIMLER), Triple(R.drawable.ic_ayar, R.string.ayarlar, Ekran.AYARLAR)).forEach { (ikon, metin, hedef) ->
        Box(Modifier.size(48.dp).clip(CircleShape).background(renk.gokDugme).clickable(role = Role.Button) { git(hedef) }, Alignment.Center) {
            Ikon(ikon, renk.gokYazi, aciklama = stringResource(metin))
        }
    }
}

@Composable
private fun KalanSure(durum: AnlikDurum) {
    val ad = stringResource(VAKIT_ADLARI[durum.siradaki])
    val sa = durum.kalanDk / 60
    val dk = durum.kalanDk % 60
    val okunus = if (sa > 0) stringResource(R.string.kalan_okunus, ad, sa, dk) else stringResource(R.string.kalan_okunus_dk, ad, dk)
    val birimler = listOf(sa to stringResource(R.string.sa), dk to stringResource(R.string.dk)).drop(if (sa > 0) 0 else 1)
    Column(Modifier.clearAndSetSemantics { contentDescription = okunus }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.vaktine, ad), color = renk.gokYazi, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        BasicText(
            buildAnnotatedString {
                birimler.forEachIndexed { i, (sayi, birim) ->
                    if (i > 0) append(' ')
                    append(sayi.toString())
                    withStyle(SpanStyle(fontSize = .42.em, fontWeight = FontWeight.Medium, letterSpacing = 0.em)) { append(" $birim") }
                }
            },
            style = TextStyle(color = renk.gokYazi, fontWeight = FontWeight.Bold, letterSpacing = (-.02).em, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
            maxLines = 1, softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 68.sp, stepSize = 2.sp),
        )
    }
}

@Composable
private fun KerahatEtiketi(bitis: Int) = Row(
    Modifier.padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(renk.kerahat).padding(horizontal = 14.dp, vertical = 6.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    Ikon(R.drawable.ic_saat, renk.kerahatYazi, 18.dp)
    Text(stringResource(R.string.kerahat_etiketi, Vakitler.saat(bitis)), color = renk.kerahatYazi, fontSize = 15.sp, fontWeight = FontWeight.Medium)
}

@Composable
private fun IzinUyarisi(metin: Int, dugme: Int, duzelt: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(renk.uyari).padding(start = 16.dp, top = 6.dp, end = 6.dp, bottom = 6.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    Ikon(R.drawable.ic_uyari, renk.uyariYazi, 22.dp)
    Text(stringResource(metin), Modifier.weight(1f), color = renk.uyariYazi, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    Button(duzelt, Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = renk.uyariYazi, contentColor = renk.uyari)) {
        Text(stringResource(dugme), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VakitListesi(durum: AnlikDurum) = Column(
    Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(24.dp)).background(renk.kart).padding(8.dp),
) {
    VAKIT_ADLARI.forEachIndexed { i, ad ->
        val secili = i == durum.siradaki
        // Yatsıdan sonra bugünün bütün vakitleri geçmiştir, sıradaki imsak yarınındır
        val gecti = !secili && (durum.yarin || i < durum.siradaki)
        val r = if (secili) renk.seciliYazi else if (gecti) renk.soluk else renk.yazi
        val kalin = if (secili) FontWeight.Bold else FontWeight.Medium
        if (i > 0 && !secili && i != durum.siradaki + 1) Cizgi()
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).then(if (secili) Modifier.background(renk.secili) else Modifier)
                .semantics(mergeDescendants = true) {}.heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 4.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
        ) {
            Ikon(VAKIT_IKONLARI[i], r, 22.dp)
            Text(stringResource(ad), Modifier.weight(1f), color = r, fontSize = 17.sp, fontWeight = kalin)
            if (i == Namaz.YATSI.giris && durum.yatsiSonu != null) Text(stringResource(R.string.yatsi_cikis, Vakitler.saat(durum.yatsiSonu)), color = r, fontSize = 15.sp)
            if (secili && durum.yarin) Text(stringResource(R.string.yarin), color = r, fontSize = 15.sp)
            Text(Vakitler.saat(durum.dakikalar[i]), color = r, fontSize = 19.sp, fontWeight = kalin, style = TextStyle(fontFeatureSettings = "tnum"))
        }
    }
}
