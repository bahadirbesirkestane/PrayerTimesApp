package com.namazvakti

import android.content.Context
import java.time.LocalDate
import java.time.ZonedDateTime

object Vakitler {
    /** Geciken bir uyarı zamanından en çok bu kadar sonra gösterilir (gece yarısı "yatsı girdi" denmesin). */
    private const val EN_COK_GECIKME_DK = 120L

    /** Günün vakitleri, cihaz içi hesapla (her yıl, her konum). */
    fun gun(konum: Konum, tarih: LocalDate) = GunVakitleri(
        tarih, hesapla(konum, tarih),
        PrayerCalc.yatsiSonu(tarih, konum.enlem, konum.boylam, utcFark(konum, tarih), konum.yontem),
        PrayerCalc.kerahatSinirlari(tarih, konum.enlem, konum.boylam, utcFark(konum, tarih), konum.yontem),
        konum.yontem.istiva,
    )

    fun hesapla(konum: Konum, tarih: LocalDate): IntArray =
        PrayerCalc.hesapla(tarih, konum.enlem, konum.boylam, utcFark(konum, tarih), konum.yontem)

    private fun utcFark(konum: Konum, tarih: LocalDate) =
        konum.zone.rules.getOffset(tarih.atStartOfDay(konum.zone).toInstant()).totalSeconds / 3600.0

    fun durum(konum: Konum, kerahatlar: List<KerahatKurali>, simdi: ZonedDateTime): AnlikDurum {
        val gun = gun(konum, simdi.toLocalDate())
        val bugun = gun.dakikalar
        val dk = simdi.hour * 60 + simdi.minute
        val kerahatBitis = kerahatlar.map(gun::aralik).filter { (b, s) -> dk in b until s }.maxOfOrNull { it.second }
        val i = bugun.indexOfFirst { it > dk }
        if (i >= 0) return AnlikDurum(bugun, i, false, bugun[i] - dk, kerahatBitis, gun.yatsiSonu)
        val imsak = gun(konum, simdi.toLocalDate().plusDays(1)).dakikalar[0]
        return AnlikDurum(bugun.copyOf().also { it[0] = imsak }, 0, true, 24 * 60 - dk + imsak, kerahatBitis, gun.yatsiSonu)
    }

    /** Sıradaki vaktin anı; widget sayacı buna göre geri sayar. */
    fun siradakiAn(konum: Konum, durum: AnlikDurum, bugun: LocalDate): ZonedDateTime =
        an(konum, if (durum.yarin) bugun.plusDays(1) else bugun, durum.dakikalar[durum.siradaki])

    /** Widget'ın yeniden çizilmesi gereken an: sıradaki vakit veya (vakitler yeni güne geçsin diye) gece yarısı. */
    fun widgetYenileme(konum: Konum, durum: AnlikDurum, bugun: LocalDate): ZonedDateTime =
        minOf(siradakiAn(konum, durum, bugun), bugun.plusDays(1).atStartOfDay(konum.zone))

    /** Saniyesiz sayaçta saat hanesinin düşeceği an (2 sa 00 dk → 1 sa 59 dk); son saatte vaktin kendisi. */
    fun saatHanesiDegisimi(hedef: ZonedDateTime, kalanDk: Int): ZonedDateTime =
        if (kalanDk < 60) hedef else hedef.minusMinutes(kalanDk / 60 * 60 - 1L)

    fun an(konum: Konum, tarih: LocalDate, dakika: Int): ZonedDateTime =
        tarih.atStartOfDay(konum.zone).plusMinutes(dakika.toLong())

    fun uyarilar(ctx: Context, konum: Konum, baslangic: LocalDate, gunSayisi: Int): List<Uyari> =
        uyarilar(konum, Depo.kurallar(ctx), Depo.kerahatKurallari(ctx), baslangic, gunSayisi)

    /** [baslangic, baslangic+gunSayisi) aralığındaki tüm uyarılar, zamana göre sıralı. */
    fun uyarilar(
        konum: Konum, kurallar: List<NamazKurali>, kerahatlar: List<KerahatKurali>,
        baslangic: LocalDate, gunSayisi: Int,
    ): List<Uyari> {
        val liste = mutableListOf<Uyari>()
        fun ekle(zaman: ZonedDateTime, tip: UyariTipi, dk: Int, hedef: ZonedDateTime, gecerli: ZonedDateTime,
                 namaz: Namaz? = null, kerahat: Kerahat? = null, kerahatBitis: ZonedDateTime? = null) {
            val sinir = zaman.plusMinutes(EN_COK_GECIKME_DK)
            liste += Uyari(zaman, tip, dk, hedef, if (gecerli < sinir) gecerli else sinir, namaz, kerahat, kerahatBitis)
        }
        for (i in 0 until gunSayisi) {
            val tarih = baslangic.plusDays(i.toLong())
            val bugun = gun(konum, tarih)
            val yarin by lazy { gun(konum, tarih.plusDays(1)) }
            for (k in kurallar) {
                val n = k.namaz
                val giris = an(konum, tarih, bugun.dakikalar[n.giris])
                val yatsiSonu = bugun.yatsiSonu.takeIf { n == Namaz.YATSI }
                val cikis = if (yatsiSonu != null) an(konum, tarih, yatsiSonu)
                else if (n.cikisErtesiGun) an(konum, tarih.plusDays(1), yarin.dakikalar[n.cikis])
                else an(konum, tarih, bugun.dakikalar[n.cikis])
                if (k.girisOncesiAcik && k.girisOncesiDk > 0)
                    ekle(giris.minusMinutes(k.girisOncesiDk.toLong()), UyariTipi.GIRIS_ONCESI, k.girisOncesiDk, giris, cikis, n)
                if (k.vaktindeAcik)
                    ekle(giris, UyariTipi.VAKTINDE, 0, giris, cikis, n)
                if (k.cikisOncesiAcik && k.cikisOncesiDk > 0)
                    // Vakit, seçilen süreden kısaysa uyarı girişte gelir; vakit girmeden "çıkmasına … kaldı" denmez
                    ekle(maxOf(cikis.minusMinutes(k.cikisOncesiDk.toLong()), giris), UyariTipi.CIKIS_ONCESI, k.cikisOncesiDk, cikis, cikis, n)
            }
            for (k in kerahatlar) {
                val (b, s) = bugun.aralik(k)
                val bas = an(konum, tarih, b)
                val son = an(konum, tarih, s)
                if (k.oncesiAcik && k.oncesiDk > 0)
                    ekle(bas.minusMinutes(k.oncesiDk.toLong()), UyariTipi.KERAHAT_ONCESI, k.oncesiDk, bas, son, kerahat = k.kerahat, kerahatBitis = son)
                if (k.baslarkenAcik)
                    ekle(bas, UyariTipi.KERAHAT_BASI, 0, bas, son, kerahat = k.kerahat, kerahatBitis = son)
                if (k.bitinceAcik)
                    ekle(son, UyariTipi.KERAHAT_SONU, 0, son, son.plusMinutes(EN_COK_GECIKME_DK), kerahat = k.kerahat, kerahatBitis = son)
            }
        }
        return liste.sortedBy { it.epochMs }
    }

    /** Bu kadar yakındaki uyarı "şimdi" sayılır. Geniş tutulursa vakit bildirimi erken gelir. */
    private const val SIMDI_PAYI_MS = 1000L

    /**
     * Şimdi gösterilecek uyarılar: [islenenMs] sonrasında zamanı gelmiş ve hâlâ geçerli olanlar.
     * Tetik gecikince aynı vaktin "girmeden" ve "girdi" uyarıları birikebilir; yalnızca sonuncusu gösterilir.
     */
    fun gosterilecekler(liste: List<Uyari>, islenenMs: Long, simdiMs: Long): List<Uyari> = liste
        .filter { it.epochMs > islenenMs && it.epochMs <= simdiMs + SIMDI_PAYI_MS && it.sonGecerli.toInstant().toEpochMilli() > simdiMs }
        .groupBy { (it.namaz ?: it.kerahat) to (it.tip == UyariTipi.CIKIS_ONCESI || it.tip == UyariTipi.KERAHAT_SONU) }
        .values.map { grup -> grup.maxBy { it.epochMs } }
        .sortedBy { it.epochMs }

    /** Tetiği kurulacak ilk uyarı. [gosterilecekler] ile aynı sınırı kullanır: hiçbir uyarı ikisinin arasına düşmez. Saat biraz geri alınırsa gösterilmiş uyarı yeniden kurulmaz. */
    fun sonraki(liste: List<Uyari>, islenenMs: Long, simdiMs: Long): Uyari? =
        liste.firstOrNull { it.epochMs > simdiMs + SIMDI_PAYI_MS && it.epochMs > islenenMs }

    fun saat(z: ZonedDateTime) = "%02d:%02d".format(z.hour, z.minute)
    fun saat(dk: Int) = "%02d:%02d".format(dk / 60, dk % 60)
}
