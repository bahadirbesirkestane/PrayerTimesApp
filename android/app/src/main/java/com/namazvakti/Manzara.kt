package com.namazvakti

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

private fun yol(veri: String): Path = PathParser().parsePathString(veri).toPath()

// Tepeler 390 birim genişlikte, 100 birim yükseklikte çizildi; genişlik ekrana uydurulur
private val TEPELER = listOf(
    "M0 20C50 -8 90 -4 140 16S240 32 290 14 360 -4 390 6V100H0z",
    "M0 42C60 20 110 32 170 44S300 36 390 28V100H0z",
    "M0 60C80 46 150 64 220 62S340 50 390 54V100H0z",
).map(::yol)

/** Tabanı (0,0), boyu 1 olan çam */
private val CAM = Path().apply {
    for (i in 0 until 4) {
        val yari = .13f + .06f * i
        val tepe = -1f + .22f * i
        moveTo(0f, tepe); lineTo(yari, tepe + .36f); lineTo(-yari, tepe + .36f); close()
    }
}

/** Ana ekranın üstündeki manzara: açık temada gündüz, koyu temada gece. Ekran okuyucu için süstür, etiketi yoktur. */
@Composable
fun Manzara(gece: Boolean, modifier: Modifier) = Canvas(modifier) {
    val d = density
    val gok = if (gece) arrayOf(0f to Color(0xFF0E1533), .55f to Color(0xFF37346B), .82f to Color(0xFFA8607A), 1f to Color(0xFFE39A62))
    else arrayOf(0f to Color(0xFFA9D3FA), .55f to Color(0xFFD6EAFC), .82f to Color(0xFFFDE9CB), 1f to Color(0xFFFBD39A))
    drawRect(Brush.verticalGradient(*gok))

    if (gece) listOf(.10f to .21f, .24f to .12f, .46f to .09f, .64f to .19f, .85f to .27f, .92f to .13f, .15f to .40f)
        .forEachIndexed { i, (x, y) -> drawCircle(Color(0xCCFFFFFF), (1f + i % 3 * .15f) * d, Offset(size.width * x, size.height * y)) }
    else listOf(Triple(.21f, .20f, 46f), Triple(.29f, .175f, 30f), Triple(.83f, .37f, 44f)).forEach { (x, y, en) ->
        drawOval(Color(0x8CFFFFFF), Offset(size.width * x - en * d, size.height * y - 6 * d), androidx.compose.ui.geometry.Size(2 * en * d, 13 * d))
    }

    val taban = size.height - 100 * d
    val gunes = Offset(size.width - 52 * d, taban + 6 * d)
    val gunesRengi = if (gece) Color(0xFFFFE0A8) else Color(0xFFFFC24D)
    drawCircle(gunesRengi, 46 * d, gunes, alpha = .25f)
    drawCircle(gunesRengi, 24 * d, gunes)

    val tepeRenkleri = if (gece) listOf(Color(0xFF3C3A68), Color(0xFF262B52), Color(0xFF161D38))
    else listOf(Color(0xFF9DB7DC), Color(0xFF7396C4), Color(0xFF4E769F))
    TEPELER.forEachIndexed { i, tepe ->
        withTransform({ translate(0f, taban); scale(size.width / 390f, d, Offset.Zero) }) { drawPath(tepe, tepeRenkleri[i]) }
    }

    val camRengi = if (gece) Color(0xFF0C1226) else Color(0xFF2C5068)
    fun DrawScope.cam(x: Float, asagi: Float, boy: Float) =
        withTransform({ translate(x, taban + asagi * d); scale(boy * d, boy * d, Offset.Zero) }) { drawPath(CAM, camRengi) }
    cam(34 * d, 76f, 74f); cam(68 * d, 78f, 48f); cam(10 * d, 78f, 50f)
    cam(size.width - 38 * d, 76f, 42f); cam(size.width - 14 * d, 78f, 58f)
}
