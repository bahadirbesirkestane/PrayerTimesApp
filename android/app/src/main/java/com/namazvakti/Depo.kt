package com.namazvakti

import android.content.Context
import android.os.UserManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Ayarlar (SharedPreferences).
 *
 * Güncelleme kullanıcının ayarlarını bozmamalı (ADR-015): kayıt biçimi veya bir varsayılan değişirse
 * [AYAR_SURUMU] artırılır, [gecis] içine dönüşüm adımı ve GuncellemeTest'e örneği eklenir.
 */
object Depo {
    private const val PREFS = "namaz"
    const val AYAR_SURUMU = 2

    /**
     * Cihaz korumalı depolama: telefon gece kendiliğinden yeniden başlarsa, kilit açılmadan da okunabilsin ve
     * sabah bildirimi gelsin. Yalnızca seçilen ilçe ve bildirim ayarları durur; yine yalnızca bu uygulama okuyabilir.
     */
    private fun prefs(ctx: Context) = ctx.createDeviceProtectedStorageContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Eski sürümden kalan ayarları bugünkü biçime taşır. Her giriş noktasında (ekran, alıcılar) ilk iş çağrılır. */
    @Synchronized
    fun hazirla(ctx: Context) {
        if (prefs(ctx).getInt("surum", 0) == AYAR_SURUMU) return
        // 1.1'in kaydı kilitli depoda; kilit açılmadan taşınamaz, açılınca (uygulama veya BOOT_COMPLETED) yeniden denenir
        if (!ctx.getSystemService(UserManager::class.java).isUserUnlocked) return
        ctx.createDeviceProtectedStorageContext().moveSharedPreferencesFrom(ctx, PREFS)
        val p = prefs(ctx)
        val eski = p.all
        p.edit().apply {
            gecis(eski).forEach { (ad, deger) -> putString(ad, deger) }
            putInt("surum", AYAR_SURUMU)
            putLong("sonBildirim", System.currentTimeMillis())
        }.commit()
        File(ctx.filesDir, "tablolar").deleteRecursively()   // 1.1'in vakit tabloları artık kullanılmıyor
    }

    /** Eski kayıtlara göre yazılması gereken anahtarlar. Yeni kurulumda boştur. */
    fun gecis(eski: Map<String, *>): Map<String, String> {
        val yaz = mutableMapOf<String, String>()
        // 1.1 (sürüm numarası yok) → 2: ikindi kerahati bildirimi artık kapalı gelir. 1.1 kullanıcısında açıktı, açık kalsın.
        if ("surum" !in eski && "konumlar" in eski && "kerahat" !in eski)
            yaz["kerahat"] = """{"${Kerahat.IKINDI.name}":{"b":true}}"""
        return yaz
    }

    // ---- Konumlar ----

    fun konumlar(ctx: Context): List<Konum> = konumlariCoz(prefs(ctx).getString("konumlar", null))

    fun konumlariCoz(metin: String?): List<Konum> {
        val dizi = JSONArray(metin ?: "[]")
        return List(dizi.length()) { i ->
            val o = dizi.getJSONObject(i)
            Konum(o.getString("id"), o.getString("ad"), o.getDouble("enlem"), o.getDouble("boylam"),
                o.optString("bolge", "Europe/Istanbul"))
        }
    }

    private fun konumlariKaydet(ctx: Context, liste: List<Konum>) {
        val dizi = JSONArray()
        liste.forEach {
            dizi.put(JSONObject().put("id", it.id).put("ad", it.ad).put("enlem", it.enlem)
                .put("boylam", it.boylam).put("bolge", it.bolge))
        }
        prefs(ctx).edit().putString("konumlar", dizi.toString()).apply()
    }

    /** İlçeyi kaydeder ve etkin konum yapar; zaten kayıtlıysa yalnızca etkinleştirir. */
    fun konumEkle(ctx: Context, ilce: Ilce) {
        val liste = konumlar(ctx)
        if (liste.none { it.id == ilce.kimlik })
            konumlariKaydet(ctx, liste + Konum(ilce.kimlik, ilce.tamAd, ilce.enlem, ilce.boylam))
        aktifKonumId(ctx, ilce.kimlik)
    }

    fun konumSil(ctx: Context, id: String) {
        val kalan = konumlar(ctx).filter { it.id != id }
        if (kalan.isEmpty()) return
        konumlariKaydet(ctx, kalan)
        if (aktifKonumId(ctx) == id) aktifKonumId(ctx, kalan.first().id)
    }

    private fun aktifKonumId(ctx: Context): String? = prefs(ctx).getString("aktif", null)
    fun aktifKonumId(ctx: Context, id: String) = prefs(ctx).edit().putString("aktif", id).apply()

    /** Kullanıcı henüz konum seçmediyse null: vakit gösterilmez, bildirim kurulmaz. */
    fun aktifKonum(ctx: Context): Konum? {
        val liste = konumlar(ctx)
        return (liste.firstOrNull { it.id == aktifKonumId(ctx) } ?: liste.firstOrNull())?.copy(yontem = yontem(ctx))
    }

    // ---- Hesap ölçüsü ----

    /** Kayıt yoksa (eski sürümlerden gelenler dahil) Diyanet ölçüsü: güncelleme saatleri değiştirmez. */
    fun yontem(ctx: Context): Yontem = yontemCoz(prefs(ctx).getString("yontem", null))
    fun yontem(ctx: Context, y: Yontem) = prefs(ctx).edit().putString("yontem", y.name).apply()
    fun yontemCoz(metin: String?): Yontem = Yontem.entries.firstOrNull { it.name == metin } ?: Yontem.DIYANET

    // ---- Bildirim kuralları ----

    fun kurallar(ctx: Context): List<NamazKurali> = kurallariCoz(prefs(ctx).getString("kurallar", null))

    fun kurallariCoz(metin: String?): List<NamazKurali> {
        val kayitli = metin?.let { JSONObject(it) }
        return Namaz.entries.map { n ->
            val o = kayitli?.optJSONObject(n.name) ?: return@map NamazKurali(n)
            NamazKurali(
                n,
                o.optBoolean("go", true), o.optInt("god", 10),
                o.optBoolean("v", false),
                o.optBoolean("co", true), o.optInt("cod", 30),
            )
        }
    }

    fun kurallariKaydet(ctx: Context, liste: List<NamazKurali>) {
        val o = JSONObject()
        liste.forEach {
            o.put(it.namaz.name, JSONObject().put("go", it.girisOncesiAcik).put("god", it.girisOncesiDk)
                .put("v", it.vaktindeAcik).put("co", it.cikisOncesiAcik).put("cod", it.cikisOncesiDk))
        }
        prefs(ctx).edit().putString("kurallar", o.toString()).apply()
    }

    fun kerahatKurallari(ctx: Context): List<KerahatKurali> = kerahatlariCoz(prefs(ctx).getString("kerahat", null))

    fun kerahatlariCoz(metin: String?): List<KerahatKurali> {
        val kayitli = metin?.let { JSONObject(it) }
        return Kerahat.entries.map { k ->
            val o = kayitli?.optJSONObject(k.name) ?: return@map KerahatKurali(k)
            val v = KerahatKurali(k)
            KerahatKurali(
                k, o.optInt("s", v.sure),
                o.optBoolean("o", v.oncesiAcik), o.optInt("od", v.oncesiDk),
                o.optBoolean("b", v.baslarkenAcik), o.optBoolean("e", v.bitinceAcik),
            )
        }
    }

    fun kerahatKurallariniKaydet(ctx: Context, liste: List<KerahatKurali>) {
        val o = JSONObject()
        liste.forEach {
            o.put(it.kerahat.name, JSONObject().put("s", it.sure).put("o", it.oncesiAcik).put("od", it.oncesiDk)
                .put("b", it.baslarkenAcik).put("e", it.bitinceAcik))
        }
        prefs(ctx).edit().putString("kerahat", o.toString()).apply()
    }

    // ---- Zamanlayıcı durumu ----

    /** Bu ana kadarki uyarılar işlendi (gösterildi veya geçti). */
    fun islenenMs(ctx: Context) = prefs(ctx).getLong("sonBildirim", 0L)
    fun islenenMs(ctx: Context, ms: Long) = prefs(ctx).edit().putLong("sonBildirim", ms).apply()
}
