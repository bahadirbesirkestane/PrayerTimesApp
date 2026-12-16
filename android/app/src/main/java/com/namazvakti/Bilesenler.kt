package com.namazvakti

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Vakit sırasıyla: İmsak … Yatsı */
val VAKIT_IKONLARI = listOf(R.drawable.ic_imsak, R.drawable.ic_gunes, R.drawable.ic_ogle, R.drawable.ic_ikindi, R.drawable.ic_aksam, R.drawable.ic_yatsi)

/** Yanında yazısı olan süs ikonu; tek başına düğmeyse [aciklama] verilir. */
@Composable
fun Ikon(@DrawableRes id: Int, renk: Color, boy: Dp = 24.dp, aciklama: String? = null) =
    Icon(painterResource(id), aciklama, Modifier.size(boy), tint = renk)

@Composable
fun Baslik(metin: String, modifier: Modifier = Modifier, boy: Int = 18) =
    Text(metin, modifier.semantics { heading() }, color = renk.yazi, fontSize = boy.sp, lineHeight = (boy * 1.3).sp, fontWeight = FontWeight.Bold)

@Composable
fun Govde(metin: String, modifier: Modifier = Modifier, renk: Color = com.namazvakti.renk.soluk, boy: Int = 15) =
    Text(metin, modifier, color = renk, fontSize = boy.sp, lineHeight = (boy * 1.4).sp)

@Composable
fun SayfaBasligi(@StringRes metin: Int, geri: () -> Unit) = Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
    IconButton(geri, Modifier.offset((-12).dp)) { Ikon(R.drawable.ic_geri, renk.yazi, aciklama = stringResource(R.string.geri)) }
    Baslik(stringResource(metin), boy = 24)
}

/** Kaydırılan sayfa; [ust] (geri düğmeli başlık) yerinde durur. Kaydırma yeri saklanmaz: ekran her açılışta baştan başlar. */
@Composable
fun Sayfa(aralik: Dp = 12.dp, ust: @Composable () -> Unit = {}, icerik: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 16.dp)) { ust() }
        Column(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(remember { ScrollState(0) }).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(aralik), content = icerik,
        )
    }

@Composable
fun Kart(modifier: Modifier = Modifier, icerik: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(renk.kart), content = icerik)

@Composable
fun Cizgi() = HorizontalDivider(color = renk.cizgi)

@Composable
fun AnaDugme(@StringRes metin: Int, modifier: Modifier = Modifier, tikla: () -> Unit) =
    Button(tikla, modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(18.dp)) {
        Text(stringResource(metin), fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
