package com.namazvakti

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** İlk açılış, 1. adım */
@Composable
fun IlkKonum(sec: (Ilce) -> Unit) = YerSecici(sec) {
    Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
        Baslik(stringResource(R.string.ilk_konum_baslik), boy = 28)
        Govde(stringResource(R.string.ilk_konum_aciklama), boy = 16)
    }
}

@Composable
fun KonumEkrani(surum: Int, degistir: (() -> Unit) -> Unit, geri: () -> Unit) {
    val ctx = LocalContext.current
    val konumlar = remember(surum) { Depo.konumlar(ctx) }
    val aktif = remember(surum) { Depo.aktifKonum(ctx)?.id }
    YerSecici({ ilce -> degistir { Depo.konumEkle(ctx, ilce) }; geri() }, { SayfaBasligi(R.string.konum, geri) }) {
        Kart(Modifier.padding(top = 4.dp)) {
            konumlar.forEachIndexed { i, k ->
                if (i > 0) Cizgi()
                val secili = k.id == aktif
                Row(
                    Modifier.fillMaxWidth().selectable(secili, role = Role.RadioButton) { degistir { Depo.aktifKonumId(ctx, k.id) } }
                        .heightIn(min = 60.dp).padding(start = 16.dp, end = 4.dp),
                    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
                ) {
                    RadioButton(secili, onClick = null)
                    Text(k.ad, Modifier.weight(1f), color = renk.yazi, fontSize = 17.sp, fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal)
                    if (konumlar.size > 1) IconButton({ degistir { Depo.konumSil(ctx, k.id) } }) {
                        Ikon(R.drawable.ic_sil, renk.soluk, 22.dp, stringResource(R.string.konum_sil, k.ad))
                    }
                }
            }
        }
        Baslik(stringResource(R.string.konum_ekle), Modifier.padding(top = 20.dp))
    }
}

/** Arama kutusu ve il listesi; il seçilince ilçeleri. Arama il ve ilçe adlarında birlikte yapılır. */
@Composable
private fun YerSecici(sec: (Ilce) -> Unit, baslik: @Composable () -> Unit = {}, ust: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val hepsi = remember { Ilceler.hepsi(ctx) }
    val iller = remember { hepsi.map { it.il }.distinct() }
    var il by rememberSaveable { mutableStateOf<String?>(null) }
    var arama by rememberSaveable { mutableStateOf("") }
    val bulunan = remember(arama) { Ilceler.ara(hepsi, arama) }
    val liste = remember { LazyListState() }
    val odak = LocalFocusManager.current
    val secVeTemizle = { i: Ilce -> odak.clearFocus(); arama = ""; il = null; sec(i) }

    BackHandler(enabled = il != null || arama.isNotEmpty()) { if (arama.isNotEmpty()) arama = "" else il = null }
    LaunchedEffect(il) { liste.scrollToItem(0) }

    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 16.dp)) {
            val secilenIl = il
            if (secilenIl == null) baslik()
            else Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ il = null }, Modifier.offset((-12).dp)) { Ikon(R.drawable.ic_geri, renk.yazi, aciklama = stringResource(R.string.geri)) }
                Baslik(stringResource(R.string.ilce_secin, secilenIl), Modifier.padding(vertical = 12.dp), boy = 22)
            }
        }
        LazyColumn(Modifier.widthIn(max = 600.dp).fillMaxWidth(), liste, PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)) {
            val secilenIl = il
            if (secilenIl == null) {
                item("ust") { Column { ust() } }
                item("ara") {
                    OutlinedTextField(
                        arama, { arama = it }, Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        placeholder = { Text(stringResource(R.string.konum_ara)) },
                        leadingIcon = { Ikon(R.drawable.ic_ara, renk.soluk, 22.dp) },
                        trailingIcon = if (arama.isEmpty()) null else {
                            { IconButton({ arama = "" }) { Ikon(R.drawable.ic_kapat, renk.soluk, 22.dp, stringResource(R.string.aramayi_temizle)) } }
                        },
                        singleLine = true, shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = renk.kart, focusedContainerColor = renk.kart),
                    )
                }
                when {
                    arama.isBlank() -> satirlar(iller, { it }, ileri = true) { odak.clearFocus(); il = it }
                    bulunan.isEmpty() -> item("yok") { Govde(stringResource(R.string.konum_bulunamadi), Modifier.padding(16.dp)) }
                    else -> satirlar(bulunan, { it.tamAd }, ileri = false, secVeTemizle)
                }
            } else {
                satirlar(hepsi.filter { it.il == secilenIl }, { it.ad }, ileri = false, secVeTemizle)
            }
        }
    }
}

private fun <T> LazyListScope.satirlar(liste: List<T>, ad: (T) -> String, ileri: Boolean, sec: (T) -> Unit) =
    items(liste.size) { i -> Satir(ad(liste[i]), ileri, i == 0, i == liste.lastIndex) { sec(liste[i]) } }

/** Birlikte tek kart gibi görünen satırlar */
@Composable
private fun Satir(ad: String, ileri: Boolean, ilk: Boolean, son: Boolean, sec: () -> Unit) {
    val ust = if (ilk) 20.dp else 0.dp
    val alt = if (son) 20.dp else 0.dp
    Surface(color = renk.kart, shape = RoundedCornerShape(ust, ust, alt, alt)) {
        Column {
            if (!ilk) Cizgi()
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = sec).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(ad, Modifier.weight(1f), color = renk.yazi, fontSize = 17.sp)
                if (ileri) Ikon(R.drawable.ic_sag, renk.soluk, 20.dp)
            }
        }
    }
}
