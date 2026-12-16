package com.namazvakti

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.time.ZonedDateTime

/**
 * Pil dostu zamanlama: her an yalnızca BİR tetik kuruludur (bir sonraki bildirim).
 * Tetik çalışınca bildirim gösterilir ve bir sonraki kurulur. Arka planda çalışan servis yoktur.
 * setExactAndAllowWhileIdle: dakikasında, derin uykuda da çalışır; çalar saat ikonu/ekranı yoktur.
 *
 * Kullanıcı kesin zamanlama iznini geri alırsa sistem kesin tetiği haber vermeden siler. Zincir kopmasın diye
 * kesin tetiğin biraz sonrasına izin gerektirmeyen bir yedek de kurulur; kesin tetik çalışınca yedek ileri alınır.
 */
object Planlayici {
    private const val EYLEM = "com.namazvakti.UYARI"
    private const val YEDEK_EYLEM = "com.namazvakti.YEDEK"
    private const val YEDEK_GECIKME_MS = 60_000L

    private fun bekleyenNiyet(ctx: Context, eylem: String) = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, UyariAlici::class.java).setAction(eylem),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun kesinZamanlamaVar(ctx: Context): Boolean {
        val am = ctx.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    private fun yakinUyarilar(ctx: Context, konum: Konum): List<Uyari> {
        val bugun = ZonedDateTime.now(konum.zone).toLocalDate()
        return Vakitler.uyarilar(ctx, konum, bugun.minusDays(1), 4)   // sabah uyarısı önceki geceye sarkabilir
    }

    /** İzin denetimle kurulum arasında geri alınabilir; o durumda izinsiz tetiğe düşülür. */
    private fun kur(ctx: Context, zamanMs: Long, niyet: PendingIntent): Boolean {
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (kesinZamanlamaVar(ctx)) try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, zamanMs, niyet)
            return true
        } catch (_: SecurityException) { }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, zamanMs, niyet)
        return false
    }

    /**
     * Zamanı gelmiş uyarıları gösterir ve sonraki tetiği kurar. Tetik gelince, uygulama açılınca, telefon yeniden
     * başlayınca, saat veya izin değişince çağrılır; böylece geciken tetik beklerken araya giren olay uyarıyı silmez.
     */
    fun isle(ctx: Context) {
        Depo.hazirla(ctx)
        val simdi = System.currentTimeMillis()
        // Telefonun saati geri alındıysa kayıt gelecekte kalır ve bildirimleri susturur
        val islenen = Depo.islenenMs(ctx).let { if (it > simdi + 2 * 60_000) simdi else it }
        val konum = Depo.aktifKonum(ctx)
        val liste = konum?.let { yakinUyarilar(ctx, it) }.orEmpty()
        val gelen = Vakitler.gosterilecekler(liste, islenen, simdi)
        // Tek bildirimin hatası (ör. eski Android'de okunamayan ses) sonraki tetiğin kurulmasını engellemesin
        gelen.forEach {
            try { Bildirim.goster(ctx, it, konum!!) } catch (e: RuntimeException) { Log.e("Planlayici", "Bildirim gösterilemedi", e) }
        }
        val yeni = maxOf(islenen, simdi, gelen.maxOfOrNull { it.epochMs } ?: 0)
        Depo.islenenMs(ctx, yeni)
        tetikKur(ctx, Vakitler.sonraki(liste, yeni, simdi))
        Widgetlar.yenile(ctx)   // tetik kurulduktan sonra: bildirim önceliklidir
    }

    /**
     * Kural veya konum değişikliği. Önce eski ayara göre bekleyen uyarı gösterilir, sonra [kaydet] çalışır.
     * Yeni ayar geçmişe uygulanmaz, yalnızca bundan sonrası için tetik kurulur.
     */
    fun ayarDegistir(ctx: Context, kaydet: () -> Unit) {
        isle(ctx)
        kaydet()
        val simdi = System.currentTimeMillis()
        val islenen = maxOf(Depo.islenenMs(ctx), simdi)
        Depo.islenenMs(ctx, islenen)
        tetikKur(ctx, Vakitler.sonraki(Depo.aktifKonum(ctx)?.let { yakinUyarilar(ctx, it) }.orEmpty(), islenen, simdi))
        Widgetlar.yenile(ctx)
    }

    private fun tetikKur(ctx: Context, sonraki: Uyari?) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val niyet = bekleyenNiyet(ctx, EYLEM)
        val yedek = bekleyenNiyet(ctx, YEDEK_EYLEM)
        am.cancel(yedek)
        if (sonraki == null) am.cancel(niyet)
        else if (kur(ctx, sonraki.epochMs, niyet))
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, sonraki.epochMs + YEDEK_GECIKME_MS, yedek)
    }
}

class UyariAlici : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Planlayici.isle(context)
}

/** Yeniden başlatma, uygulama güncellemesi, saat/saat dilimi değişimi → tetiği yeniden kur. */
class SistemAlici : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Planlayici.isle(context)
}
