package com.namazvakti

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Bildirimlerin zamanında gelmesi için gereken iki izin ve eksikse düzeltme yolu. */
class IzinDurumu(
    val bildirim: Boolean, val kesinZaman: Boolean,
    val bildirimiAc: () -> Unit, val kesinZamaniAc: () -> Unit,
) {
    val tamam get() = bildirim && kesinZaman
}

@Composable
fun izinDurumu(donusSayaci: Int): IzinDurumu {
    val ctx = LocalContext.current
    val etkinlik = LocalActivity.current
    var sonuc by remember { mutableIntStateOf(0) }
    var sorulabilirdi by remember { mutableStateOf(false) }
    val iste = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
        if (verildi) Planlayici.isle(ctx)
        // Kalıcı reddedilmişse sistem pencere açmadan "hayır" döner; tek yol telefonun ayarlarıdır
        else if (!sorulabilirdi && !sorulabilir(etkinlik)) bildirimAyariniAc(ctx)
        sonuc++
    }
    return remember(donusSayaci, sonuc) {
        IzinDurumu(
            bildirim = Bildirim.acik(ctx),
            kesinZaman = Planlayici.kesinZamanlamaVar(ctx),
            bildirimiAc = {
                if (Build.VERSION.SDK_INT >= 33 && !Bildirim.izinVar(ctx)) {
                    sorulabilirdi = sorulabilir(etkinlik)
                    iste.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else bildirimAyariniAc(ctx)
            },
            kesinZamaniAc = { kesinZamanAyariniAc(ctx) },
        )
    }
}

private fun sorulabilir(etkinlik: Activity?) =
    Build.VERSION.SDK_INT >= 33 && etkinlik?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true

private fun Context.ac(niyet: Intent) = try { startActivity(niyet) } catch (_: ActivityNotFoundException) { uygulamaBilgileriniAc(this) }

private fun bildirimAyariniAc(ctx: Context) {
    val uygulamaAcik = ctx.getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled()
    val kapali = Bildirim.kapaliKanal(ctx)
    ctx.ac(
        (if (uygulamaAcik && kapali != null)
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID, kapali)
        else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    )
}

private fun kesinZamanAyariniAc(ctx: Context) {
    if (Build.VERSION.SDK_INT >= 31) ctx.ac(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
}

/** Bildirim türünün telefondaki ayarı; ses orada seçilir. */
fun sesAyariniAc(ctx: Context, kanal: String) = ctx.ac(
    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID, kanal).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
)

fun uygulamaBilgileriniAc(ctx: Context) {
    try {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
    } catch (_: ActivityNotFoundException) { }
}
