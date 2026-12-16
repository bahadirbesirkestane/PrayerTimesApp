package com.namazvakti

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import java.time.ZonedDateTime

/**
 * Ana ekran widget'ları. Vakit değişince, gece yarısı ve kalan sürenin saat hanesi düşünce yeniden çizilir.
 * Kalan sürede saniye yoktur: dakikayı sistemin sayacı sayar, saat hanesini biz yazarız.
 * Yenileme tetiği telefonu uyandırmaz (RTC): ekran kapalıyken bekler, telefon uyanınca çalışır.
 * Kesin zamanlama izni yoksa yenileme 10 dakikaya kadar gecikebilir ve sayaç eksiye düşerdi; o zaman sayaç yerine vaktin
 * saati gösterilir. İzin geri alınınca sistem kesin tetiği haber vermeden siler; izinsiz yedek bunu yakalar.
 * Bildirim tetiğinden ayrıdır; buradaki bir hata bildirimleri etkilemez.
 */
object Widgetlar {
    private const val IZINSIZ_PENCERE_MS = 10 * 60_000L
    private const val YEDEK_GECIKME_MS = 60_000L
    const val YUVARLAMA_MS = 59_990L   // 60_000 olursa tam saatte sayaç "1:00:00" yazar

    private fun niyet(ctx: Context, eylem: String) = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, WidgetAlici::class.java).setAction(eylem), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Bütün widget'ları çizer ve sonraki yenilemeyi kurar. Ekranda widget yoksa tetik de kurulmaz. */
    fun yenile(ctx: Context) {
        try {
            val yonetici = AppWidgetManager.getInstance(ctx) ?: return
            val kucuk = yonetici.getAppWidgetIds(ComponentName(ctx, KucukWidget::class.java))
            val orta = yonetici.getAppWidgetIds(ComponentName(ctx, OrtaWidget::class.java))
            val serit = yonetici.getAppWidgetIds(ComponentName(ctx, SeritWidget::class.java))
            val am = ctx.getSystemService(AlarmManager::class.java)
            val niyet = niyet(ctx, "com.namazvakti.WIDGET")
            val yedek = niyet(ctx, "com.namazvakti.WIDGET_YEDEK")
            am.cancel(niyet); am.cancel(yedek)
            val konum = Depo.aktifKonum(ctx)
            if (kucuk.isEmpty() && orta.isEmpty() && serit.isEmpty()) return
            if (konum == null) {
                yonetici.updateAppWidget(kucuk, dokununcaAc(ctx, RemoteViews(ctx.packageName, R.layout.widget_bos)))
                yonetici.updateAppWidget(orta, dokununcaAc(ctx, RemoteViews(ctx.packageName, R.layout.widget_bos_orta)))
                yonetici.updateAppWidget(serit, dokununcaAc(ctx, RemoteViews(ctx.packageName, R.layout.widget_bos_serit)))
                return
            }
            val kesin = Planlayici.kesinZamanlamaVar(ctx)
            val simdi = ZonedDateTime.now(konum.zone)
            val durum = Vakitler.durum(konum, emptyList(), simdi)
            val hedef = Vakitler.siradakiAn(konum, durum, simdi.toLocalDate())
            if (kucuk.isNotEmpty()) yonetici.updateAppWidget(kucuk, kucukGorunum(ctx, konum, durum, hedef, kesin))
            if (orta.isNotEmpty()) yonetici.updateAppWidget(orta, ortaGorunum(ctx, konum, durum, hedef, kesin))
            if (serit.isNotEmpty()) yonetici.updateAppWidget(serit, seritGorunum(ctx, konum, durum, hedef, kesin))
            val vakit = Vakitler.widgetYenileme(konum, durum, simdi.toLocalDate())
            val yenileMs = (if (kesin) minOf(vakit, Vakitler.saatHanesiDegisimi(hedef, durum.kalanDk)) else vakit)
                .toInstant().toEpochMilli()
            if (kesin) am.setExact(AlarmManager.RTC, yenileMs, niyet)
            am.setWindow(AlarmManager.RTC, yenileMs + if (kesin) YEDEK_GECIKME_MS else 0, IZINSIZ_PENCERE_MS, yedek)
        } catch (e: RuntimeException) {
            // Örneğin telefon yeniden başladı ama kilidi açılmadı; açılınca sistem yeniden ister
            Log.w("Widgetlar", "Widget yenilenemedi", e)
        }
    }

    private fun dokununcaAc(ctx: Context, g: RemoteViews) = g.apply {
        setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(
            ctx, 1, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE))
    }

    /** Kalan süre ana ekrandaki gibi yukarı yuvarlanır (30 saniye kala "01 dk"); sayaca eklenen [YUVARLAMA_MS] bunun içindir. */
    private fun ust(ctx: Context, yerlesim: Int, konum: Konum, durum: AnlikDurum, hedef: ZonedDateTime, sayacli: Boolean) = RemoteViews(ctx.packageName, yerlesim).apply {
        val ad = ctx.getString(VAKIT_ADLARI[durum.siradaki])
        setTextViewText(R.id.baslik, ctx.getString(if (sayacli) R.string.vaktine else R.string.widget_vakti, ad))
        // Sayacın sesli okunuşu saat hanesini bilmez, o yüzden okunmaz; vaktin adı ve saati okunur
        setContentDescription(R.id.baslik, ctx.getString(R.string.widget_vakti, ad))
        setViewVisibility(R.id.sayac, if (sayacli) View.VISIBLE else View.GONE)
        setViewVisibility(R.id.buyuk_saat, if (sayacli) View.GONE else View.VISIBLE)
        setTextViewText(R.id.buyuk_saat, Vakitler.saat(hedef))
        if (sayacli) {
            val saatHanesi = durum.kalanDk / 60
            val bicim = if (saatHanesi > 0) ctx.getString(R.string.widget_sa_dk, saatHanesi) else "%1$.2s " + ctx.getString(R.string.dk)
            val kalanMs = hedef.toInstant().toEpochMilli() - System.currentTimeMillis() - saatHanesi * 3_600_000L + YUVARLAMA_MS
            setChronometer(R.id.sayac, SystemClock.elapsedRealtime() + kalanMs, bicim, true)
            setChronometerCountDown(R.id.sayac, true)   // yazıyı yeni biçimle hemen yeniler; yoksa 1 sn "59:58" görünebilir
        } else {
            setChronometer(R.id.sayac, SystemClock.elapsedRealtime(), null, false)
        }
        // Kalan süre yazarken "Yarın" denmez: uzun ilçe adları sığsın
        setTextViewText(R.id.konum, if (!sayacli && durum.yarin) "${ctx.getString(R.string.yarin)} · ${konum.ad}" else konum.ad)
        dokununcaAc(ctx, this)
    }

    private fun seritGorunum(ctx: Context, konum: Konum, durum: AnlikDurum, hedef: ZonedDateTime, sayacli: Boolean) = ust(ctx, R.layout.widget_serit, konum, durum, hedef, sayacli).apply {
        if (sayacli) {
            setTextViewText(R.id.baslik, ctx.getString(R.string.widget_kalan_sure, ctx.getString(VAKIT_ADLARI[durum.siradaki])))
            setTextViewText(R.id.konum, "${Vakitler.saat(hedef)} · ${konum.ad}")
        }
    }

    private fun kucukGorunum(ctx: Context, konum: Konum, durum: AnlikDurum, hedef: ZonedDateTime, sayacli: Boolean) = ust(ctx, R.layout.widget_kucuk, konum, durum, hedef, sayacli).apply {
        vakitler(ctx, this, durum, R.layout.widget_satir_gecmis, R.layout.widget_satir_secili, R.layout.widget_satir_gelecek, false)
    }

    private fun ortaGorunum(ctx: Context, konum: Konum, durum: AnlikDurum, hedef: ZonedDateTime, sayacli: Boolean) = ust(ctx, R.layout.widget_orta, konum, durum, hedef, sayacli).apply {
        vakitler(ctx, this, durum, R.layout.widget_sutun_gecmis, R.layout.widget_sutun_secili, R.layout.widget_sutun_gelecek, true)
    }

    /** Günün altı vakti: 4×2'de simgeli sütunlar, 2×2'de simgesiz satırlar. */
    private fun vakitler(ctx: Context, g: RemoteViews, durum: AnlikDurum, gecmis: Int, secili: Int, gelecek: Int, ikonlu: Boolean) {
        g.removeAllViews(R.id.vakitler)
        durum.dakikalar.forEachIndexed { i, dk ->
            val yerlesim = when {
                i == durum.siradaki -> secili
                durum.yarin || i < durum.siradaki -> gecmis
                else -> gelecek
            }
            val ad = ctx.getString(VAKIT_ADLARI[i])
            val saat = Vakitler.saat(dk)
            g.addView(R.id.vakitler, RemoteViews(ctx.packageName, yerlesim).apply {
                setTextViewText(R.id.ad, ad)
                setTextViewText(R.id.saat, saat)
                if (ikonlu) setImageViewResource(R.id.ikon, VAKIT_IKONLARI[i])
                setContentDescription(R.id.sutun, if (i == durum.siradaki) ctx.getString(R.string.widget_siradaki, ad, saat) else "$ad $saat")
            })
        }
    }
}

/** Sistem widget eklenince, telefon açılınca ve uygulama güncellenince çağırır. */
abstract class VakitWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, yonetici: AppWidgetManager, kimlikler: IntArray) {
        Depo.hazirla(ctx)
        Widgetlar.yenile(ctx)
    }

    /** Son widget kaldırılınca tetik de kalkar. */
    override fun onDisabled(ctx: Context) = Widgetlar.yenile(ctx)
}

class KucukWidget : VakitWidget()
class OrtaWidget : VakitWidget()
class SeritWidget : VakitWidget()

class WidgetAlici : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Widgetlar.yenile(context)
}
