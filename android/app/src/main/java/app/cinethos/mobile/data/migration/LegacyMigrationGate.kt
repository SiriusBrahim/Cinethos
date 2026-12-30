package app.cinethos.mobile.data.migration

import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.atomic.AtomicReference

/**
 * Round 16 — açılış sırası kapısı.
 *
 * Eski WebView verisi varken göç `Application.onCreate` içinde arka planda
 * başlar. Aynı anda Compose, profil listesi boş görünce varsayılan "Profilim"
 * profilini oluşturabilir. Bu profil oluşursa `hasNativeData()` geriye true
 * döner ve gerçek eski veri hiç içe aktarılmaz (kalıcı veri kaybı riski).
 *
 * `CinethosLocalRepository.ensureDefaultProfile()` bu kapıyı bekler. Böylece
 * varsayılan profil yalnız göç bittikten sonra ve yalnız veritabanı hâlâ
 * boşsa oluşturulur. Göç yoksa kapı anında açıktır.
 */
object LegacyMigrationGate {
    private val pending = AtomicReference<CompletableDeferred<Unit>?>(null)

    /** Göç başlamadan hemen önce çağrılır; sonraki `await()` bekler. */
    fun begin() {
        pending.set(CompletableDeferred())
    }

    /** Göç bittiğinde (başarı, atlama veya hata) çağrılır. */
    fun finish() {
        pending.getAndSet(null)?.complete(Unit)
    }

    /** Göç sürüyorsa bitmesini bekler; sürmüyorsa hemen döner. */
    suspend fun await() {
        pending.get()?.await()
    }
}
