package com.namazvakti

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Uygulamanın sabit renkleri (ADR-019). */
class Renkler(
    val koyu: Boolean,
    val zemin: Color, val kart: Color, val yazi: Color, val soluk: Color, val cizgi: Color, val cerceve: Color,
    val vurgu: Color, val vurguYazi: Color,
    val secili: Color, val seciliYazi: Color,
    val kerahat: Color, val kerahatYazi: Color,
    val uyari: Color, val uyariYazi: Color,
    /** Manzara üzerindeki yazı ve yarı saydam düğme zemini */
    val gokYazi: Color, val gokDugme: Color,
)

private val ACIK = Renkler(
    koyu = false,
    zemin = Color(0xFFF1F6FD), kart = Color(0xFFFFFFFF), yazi = Color(0xFF12244A), soluk = Color(0xFF55648A),
    cizgi = Color(0xFFE1E9F5), cerceve = Color(0xFF7F8DAB),
    vurgu = Color(0xFF1B57C4), vurguYazi = Color(0xFFFFFFFF),
    secili = Color(0xFFD9E7FF), seciliYazi = Color(0xFF0F2F73),
    kerahat = Color(0xFFFFEFD2), kerahatYazi = Color(0xFF7A4300),
    uyari = Color(0xFFFFE4E0), uyariYazi = Color(0xFF8C1D18),
    gokYazi = Color(0xFF12244A), gokDugme = Color(0xB8FFFFFF),
)

private val KOYU = Renkler(
    koyu = true,
    zemin = Color(0xFF0F1628), kart = Color(0xFF1A2338), yazi = Color(0xFFF2F4FC), soluk = Color(0xFFA9B3CF),
    cizgi = Color(0xFF28324B), cerceve = Color(0xFF7683A6),
    vurgu = Color(0xFFB3A8FF), vurguYazi = Color(0xFF1B1550),
    secili = Color(0xFF453D85), seciliYazi = Color(0xFFFFFFFF),
    kerahat = Color(0xFF3B2D14), kerahatYazi = Color(0xFFFFD596),
    uyari = Color(0xFF4A2022), uyariYazi = Color(0xFFFFD0CB),
    gokYazi = Color(0xFFFFFFFF), gokDugme = Color(0x800F1628),
)

private val YerelRenkler = staticCompositionLocalOf { ACIK }

val renk: Renkler @Composable get() = YerelRenkler.current

@Composable
fun Tema(icerik: @Composable () -> Unit) {
    val r = if (isSystemInDarkTheme()) KOYU else ACIK
    val sema = if (r.koyu) darkColorScheme() else lightColorScheme()
    CompositionLocalProvider(YerelRenkler provides r) {
        MaterialTheme(
            colorScheme = sema.copy(
                primary = r.vurgu, onPrimary = r.vurguYazi,
                primaryContainer = r.secili, onPrimaryContainer = r.seciliYazi,
                secondaryContainer = r.secili, onSecondaryContainer = r.seciliYazi,
                background = r.zemin, onBackground = r.yazi,
                surface = r.zemin, onSurface = r.yazi, onSurfaceVariant = r.soluk,
                surfaceContainerHigh = r.kart, surfaceContainerHighest = r.cizgi,
                outline = r.cerceve, outlineVariant = r.cizgi,
                error = r.uyariYazi, onError = r.uyari,
            ),
            content = icerik,
        )
    }
}
