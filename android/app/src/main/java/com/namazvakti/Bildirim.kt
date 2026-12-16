package com.namazvakti

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.app.NotificationCompat
import java.time.ZonedDateTime

/**
 * Normal sesli bildirim (bildirim paneli + kilit ekranı). Vakit ve kerahat ayrı kanaldadır; sesi kullanıcı telefonun
 * kanal ayarından seçer (ADR-023). Seçimi sistem saklar: uygulama güncellemesinde korunur, uygulama değiştiremez.
 */
object Bildirim {
    const val KANAL = "vakit_uyari"
    const val KERAHAT_KANALI = "kerahat_uyari"

    private fun yonetici(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)

    fun kanalOlustur(ctx: Context) {
        val y = yonetici(ctx)
        y.createNotificationChannel(NotificationChannel(KANAL, ctx.getString(R.string.kanal_ad), NotificationManager.IMPORTANCE_HIGH).apply {
            description = ctx.getString(R.string.kanal_aciklama)
            enableVibration(true)
        })
        // 1.2'den önce kerahat da vakit kanalındaydı; kullanıcı orada ses, titreşim veya önem seçtiyse kerahat onunla başlar (ADR-015)
        val vakit = y.getNotificationChannel(KANAL)
        // Var olan kanalın kendi önemi verilir; yoksa vakit kanalı kısılınca sistem kerahati de kısabilir
        val onem = (y.getNotificationChannel(KERAHAT_KANALI) ?: vakit)?.importance ?: NotificationManager.IMPORTANCE_HIGH
        y.createNotificationChannel(NotificationChannel(KERAHAT_KANALI, ctx.getString(R.string.kanal_kerahat_ad), onem).apply {
            description = ctx.getString(R.string.kanal_kerahat_aciklama)
            enableVibration(vakit?.shouldVibrate() ?: true)
            if (vakit != null && sesKopyalanir(vakit.sound?.toString())) setSound(vakit.sound, vakit.audioAttributes)
        })
    }

    /**
     * Sessizlik ve telefonun kendi sesleri kopyalanır. Kullanıcının eklediği dosyayı uygulama okuyamaz; Android 9–12'de
     * böyle bir ses kopyalanırsa bildirim gösterilirken hata verir.
     */
    fun sesKopyalanir(ses: String?) = ses == null || ses.startsWith("content://settings/system/") || ses.startsWith("content://media/internal/")

    /** Kanalda seçili sesin kullanıcıya gösterilecek adı */
    fun sesAdi(ctx: Context, kanal: String): String {
        val k = yonetici(ctx).getNotificationChannel(kanal)
        val ses = k?.sound
        return when {
            k?.importance == NotificationManager.IMPORTANCE_NONE -> ctx.getString(R.string.ses_kapali)
            k != null && (ses == null || k.importance < NotificationManager.IMPORTANCE_DEFAULT) -> ctx.getString(R.string.ses_yok)
            ses == null || ses == Settings.System.DEFAULT_NOTIFICATION_URI -> ctx.getString(R.string.ses_varsayilan)
            else -> sesBasligi(ctx, ses) ?: ctx.getString(R.string.ses_ozel)
        }
    }

    /** Telefonun kendi seslerinin adı okunur; kullanıcının dosyası için izin gerekir, izin istenmez. */
    private fun sesBasligi(ctx: Context, ses: Uri): String? = try {
        ctx.contentResolver.query(ses, arrayOf(MediaStore.MediaColumns.TITLE), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0)?.takeIf(String::isNotBlank) else null }
    } catch (_: RuntimeException) { null }

    fun izinVar(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Bildirimler gerçekten görünür mü: izin verilmiş, uygulamanın ve kanalın bildirimleri kapatılmamış. */
    fun acik(ctx: Context): Boolean = yonetici(ctx).areNotificationsEnabled() && kapaliKanal(ctx) == null

    /** Telefon ayarından kapatılmış kanal; kerahat kanalı yalnızca bir kerahat bildirimi açıksa sayılır. */
    fun kapaliKanal(ctx: Context): String? = listOfNotNull(KANAL, KERAHAT_KANALI.takeIf { Depo.kerahatKurallari(ctx).any { it.acik } })
        .firstOrNull { yonetici(ctx).getNotificationChannel(it)?.importance == NotificationManager.IMPORTANCE_NONE }

    /** Aynı dakikaya düşen farklı uyarılar birbirinin üzerine yazmasın. */
    fun kimlik(u: Uyari): Int {
        val kaynak = u.namaz?.ordinal ?: (Namaz.entries.size + u.kerahat!!.ordinal)
        return 10 + ((u.epochMs / 60_000 % 1_000_000).toInt() * 8 + kaynak) * 8 + u.tip.ordinal
    }

    fun goster(ctx: Context, u: Uyari, konum: Konum) {
        gonder(ctx, if (u.kerahat != null) KERAHAT_KANALI else KANAL, kimlik(u),
            ctx.metinler().baslik(u, ZonedDateTime.now(konum.zone)), ctx.metinler().govde(u, konum),
            zamanAsimiMs = maxOf(java.time.Duration.between(ZonedDateTime.now(konum.zone), u.hedef).toMillis(), 0) + 15 * 60_000)
    }

    private fun gonder(ctx: Context, kanal: String, id: Int, baslik: String, metin: String, zamanAsimiMs: Long) {
        if (!izinVar(ctx)) return
        kanalOlustur(ctx)
        val ac = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(ctx, kanal)
            .setSmallIcon(R.drawable.ic_bildirim)
            .setContentTitle(baslik)
            .setContentText(metin)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(ac)
        // Vakit geçtikten sonra eski bildirim panelde kalmasın
        if (zamanAsimiMs > 0) b.setTimeoutAfter(zamanAsimiMs)
        yonetici(ctx).notify(id, b.build())
    }
}
