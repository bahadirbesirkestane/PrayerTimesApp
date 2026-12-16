package com.namazvakti

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Beş vakit namaz ve vaktin giriş/çıkış sınırları (günün altı vaktindeki sıra: İmsak 0 … Yatsı 5). Adlar Metinler.kt'de. */
enum class Namaz(val giris: Int, val cikis: Int, val cikisErtesiGun: Boolean = false) {
    SABAH(0, 1),
    OGLE(2, 3),
    IKINDI(3, 4),
    AKSAM(4, 5),
    YATSI(5, 0, cikisErtesiGun = true),
}

/**
 * Kerahat (namaz kılmanın mekruh olduğu) vakitleri. Süreler kullanıcı tarafından ayarlanabilir;
 * varsayılanlar Diyanet'in verdiği değerlerdir
 * (doğuştan sonra ve batıştan önce 40–50 dk, öğleden önce 10 dk). Süleymaniye Vakfı ölçüsünde süreler sabittir (ADR-029).
 */
enum class Kerahat(val varsayilanSure: Int) {
    /** Güneş vaktinden itibaren */
    SABAH(45),
    /** Öğle vaktinden önce */
    ISTIVA(10),
    /** Akşam vaktinden önce */
    IKINDI(45)
}

data class Konum(
    val id: String,
    val ad: String,
    val enlem: Double,
    val boylam: Double,
    val bolge: String = "Europe/Istanbul",
    /** Bütün konumlar için ortak ayar; konum kaydına yazılmaz, [Depo.aktifKonum] doldurur. */
    val yontem: Yontem = Yontem.DIYANET,
) {
    val zone: ZoneId get() = runCatching { ZoneId.of(bolge) }.getOrDefault(ZoneId.of("Europe/Istanbul"))
}

data class NamazKurali(
    val namaz: Namaz,
    val girisOncesiAcik: Boolean = true,
    val girisOncesiDk: Int = 10,
    val vaktindeAcik: Boolean = false,
    val cikisOncesiAcik: Boolean = true,
    val cikisOncesiDk: Int = 30,
)

data class KerahatKurali(
    val kerahat: Kerahat,
    val sure: Int = kerahat.varsayilanSure,
    val oncesiAcik: Boolean = false,
    val oncesiDk: Int = 10,
    val baslarkenAcik: Boolean = false,
    val bitinceAcik: Boolean = false,
) {
    val acik get() = oncesiAcik || baslarkenAcik || bitinceAcik

    /** Tek anahtar (ADR-020): açılınca "başlarken" haber verir, kapanınca hepsi kapanır; süreler korunur. */
    fun acikYap(acik: Boolean) = copy(oncesiAcik = false, baslarkenAcik = acik, bitinceAcik = false)
}

class GunVakitleri(
    val tarih: LocalDate,
    val dakikalar: IntArray,
    /** null: yatsı ertesi günün imsakına kadar sürer */
    val yatsiSonu: Int? = null,
    /** Doğuş kerahatinin bitişi, batış kerahatinin başlangıcı; null: kullanıcının ayarladığı süre kullanılır */
    private val kerahatSinirlari: Pair<Int, Int>? = null,
    private val istiva: Int? = null,
) {
    /** Kerahatin başlangıç ve bitiş dakikası */
    fun aralik(k: KerahatKurali): Pair<Int, Int> = when (k.kerahat) {
        Kerahat.SABAH -> dakikalar[1] to (kerahatSinirlari?.first ?: (dakikalar[1] + k.sure))
        Kerahat.ISTIVA -> dakikalar[2] - (istiva ?: k.sure) to dakikalar[2]
        Kerahat.IKINDI -> (kerahatSinirlari?.second ?: (dakikalar[4] - k.sure)) to dakikalar[4]
    }
}

/** Ana ekranın o dakikada göstereceği bilgi. */
class AnlikDurum(
    /** Günün altı vakti; yatsıdan sonra ilk sıradaki imsak yarınındır. */
    val dakikalar: IntArray,
    val siradaki: Int,
    /** Yatsı girdi, sıradaki vakit yarının imsakı */
    val yarin: Boolean,
    val kalanDk: Int,
    /** Şu an kerahat vaktiyse bitiş dakikası */
    val kerahatBitis: Int?,
    /** Yatsı imsaktan önce bitiyorsa bittiği dakika */
    val yatsiSonu: Int? = null,
)

enum class UyariTipi { GIRIS_ONCESI, VAKTINDE, CIKIS_ONCESI, KERAHAT_ONCESI, KERAHAT_BASI, KERAHAT_SONU }

data class Uyari(
    val zaman: ZonedDateTime,
    val tip: UyariTipi,
    val dk: Int,
    /** Namaz: vaktin girdiği/çıktığı an. Kerahat: başlangıç (önce/başında) veya bitiş (sonunda). */
    val hedef: ZonedDateTime,
    /** Tetik gecikirse uyarı en geç bu ana kadar gösterilir; sonrasında bilgi yanlış veya anlamsız olur. */
    val sonGecerli: ZonedDateTime,
    val namaz: Namaz? = null,
    val kerahat: Kerahat? = null,
    val kerahatBitis: ZonedDateTime? = null,
) {
    val epochMs: Long get() = zaman.toInstant().toEpochMilli()
}
