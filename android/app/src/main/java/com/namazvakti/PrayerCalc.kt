package com.namazvakti

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Hesap ölçüsü (ADR-028). Adlar ayarlarda kayıtlıdır, değiştirme.
 * [imsak], [ufuk], [yatsi]: güneşin yüksekliği (derece). [pay]: vakitlere eklenen dakika (temkin); ±0,5 yalnızca
 * yuvarlamanın yönünü değiştirir. [yatsiSonu]: yatsının imsaktan önce bittiği yükseklik, yoksa null.
 * [kerahat]: güneş bundan alçakken doğuş ve batış kerahati sürer; null ise süreler dakikayladır ve kullanıcı ayarlar.
 * [istiva]: öğleden önceki kerahatin sabit süresi (dk), yoksa null.
 */
enum class Yontem(val imsak: Double, val ufuk: Double, val yatsi: Double, internal val pay: DoubleArray,
                  val yatsiSonu: Double? = null, val kerahat: Double? = null, val istiva: Int? = null) {
    DIYANET(-18.0, -0.833, -17.0, doubleArrayOf(0.0, -7.0, 5.0, 4.0, 7.0, 0.0)),
    /** Süleymaniye Takvimi'nin 2026 saatlerinden çıkarıldı: pay yok, imsak ve güneş aşağı, diğerleri yukarı yuvarlanır. */
    SULEYMANIYE(-9.0, -1.0, -9.0, doubleArrayOf(-0.5, -0.5, 0.5, 0.5, 0.5, 0.5), yatsiSonu = -18.0, kerahat = 5.0, istiva = 4),
}

/**
 * Namaz vakti hesabı (internet gerekmez). Varsayılan ölçü Diyanet'inkidir; diğeri için bkz. [Yontem].
 *
 * Sakarya için 2024-2026 Diyanet tablolarıyla doğrulandı: vakitlerin ~%96,5'i birebir,
 * kalanlar en fazla 1 dk farklı. Ayrıntı: tools/kalibrasyon.py (bu dosyanın Python karşılığı).
 *
 * - Güneş konumu (deklinasyon, zaman denklemi) günün 00:00 UT anı için bir kez hesaplanır
 *   (Diyanet tablolarıyla en iyi uyum bu şekilde elde edildi).
 * - İmsak -18°, Güneş/Akşam -0.833°, Yatsı -17°, İkindi: gölge boyu = 1 × cisim + öğle gölgesi.
 * - Temkin (dk): İmsak 0, Güneş -7, Öğle +5, İkindi +4, Akşam +7, Yatsı 0.
 */
object PrayerCalc {
    /** Yerel saatle gece yarısından itibaren dakika olarak 6 vakit: İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı. */
    fun hesapla(tarih: LocalDate, enlem: Double, boylam: Double, utcFarkSaat: Double, yontem: Yontem = Yontem.DIYANET): IntArray {
        val g = Gun(tarih, enlem, boylam, utcFarkSaat)
        val saatler = doubleArrayOf(
            g.ogle - g.saatAcisi(yontem.imsak),
            g.ogle - g.saatAcisi(yontem.ufuk),
            g.ogle,
            g.ogle + g.saatAcisi(g.ikindiYukseklik),
            g.ogle + g.saatAcisi(yontem.ufuk),
            g.ogle + g.saatAcisi(yontem.yatsi),
        )
        return IntArray(6) { i -> g.dakika(saatler[i], yontem.pay[i]) }
    }

    /** Yatsının bittiği dakika; ölçüde ayrı bir bitiş yoksa (yatsı imsaka kadar sürüyorsa) null. */
    fun yatsiSonu(tarih: LocalDate, enlem: Double, boylam: Double, utcFarkSaat: Double, yontem: Yontem): Int? = yontem.yatsiSonu?.let {
        val g = Gun(tarih, enlem, boylam, utcFarkSaat)
        g.dakika(g.ogle + g.saatAcisi(it), -0.5)
    }

    /** Güneşin kerahat yüksekliğini sabah geçtiği ve akşamüstü indiği dakika; ölçüde yoksa null. */
    fun kerahatSinirlari(tarih: LocalDate, enlem: Double, boylam: Double, utcFarkSaat: Double, yontem: Yontem): Pair<Int, Int>? = yontem.kerahat?.let {
        val g = Gun(tarih, enlem, boylam, utcFarkSaat)
        g.dakika(g.ogle - g.saatAcisi(it), 0.5) to g.dakika(g.ogle + g.saatAcisi(it), -0.5)
    }

    private class Gun(tarih: LocalDate, enlem: Double, private val boylam: Double, private val utcFarkSaat: Double) {
        private val phi = Math.toRadians(enlem)
        private val dekl: Double
        /** Güneşin en yüksek olduğu an, yerin kendi güneş saatiyle */
        val ogle: Double

        init {
            val (d, zamanDenklemi) = gunes(julian(tarih.year, tarih.monthValue, tarih.dayOfMonth))
            dekl = d
            ogle = 12 - zamanDenklemi
        }

        val ikindiYukseklik = Math.toDegrees(atan(1 / (1 + tan(abs(phi - dekl)))))

        fun saatAcisi(yukseklik: Double): Double {
            val x = (sin(Math.toRadians(yukseklik)) - sin(phi) * sin(dekl)) / (cos(phi) * cos(dekl))
            return Math.toDegrees(acos(x.coerceIn(-1.0, 1.0))) / 15.0
        }

        fun dakika(saat: Double, pay: Double) = floor((saat + utcFarkSaat - boylam / 15.0) * 60 + pay + 0.5).toInt()
    }

    private fun julian(yil: Int, ay: Int, gun: Int): Double {
        var y = yil
        var m = ay
        if (m <= 2) { y -= 1; m += 12 }
        val a = y / 100
        val b = 2 - a + a / 4
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + gun + b - 1524.5
    }

    /** (deklinasyon radyan, zaman denklemi saat) */
    private fun gunes(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = Math.toRadians(mod(357.529 + 0.98560028 * d, 360.0))
        val q = mod(280.459 + 0.98564736 * d, 360.0)
        val l = Math.toRadians(mod(q + 1.915 * sin(g) + 0.020 * sin(2 * g), 360.0))
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        val ra = Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15.0
        val dekl = asin(sin(e) * sin(l))
        val eqt = mod(q / 15.0 - mod(ra, 24.0) + 12, 24.0) - 12
        return dekl to eqt
    }

    private fun mod(a: Double, b: Double): Double = a - b * floor(a / b)
}
