package app.cinethos.mobile.ui.state

import app.cinethos.mobile.ui.model.MediaUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/** Kullanıcı eyleminin UI'da hemen gösterilen karşılığı. */
sealed interface LibraryEdit {
    data class Status(val status: String) : LibraryEdit
    data class Special(val status: String?) : LibraryEdit
    data object Removed : LibraryEdit
}

/**
 * Faz 2/G — iyimser (optimistic) kütüphane düzenlemeleri.
 *
 * Sözleşme:
 *  1. Eylem seçilir seçilmez UI [LibraryEdit] katmanını görür; yazma işlemi
 *     arka planda sürer.
 *  2. Yazma başarısız olursa katman kaldırılır: UI son Room/Flow durumuna
 *     **geri döner** (veritabanı zaten değişmedi).
 *  3. Aynı içerik için hızlı art arda eylemlerde her anahtarın kendi [Mutex]'i
 *     vardır; yazmalar sırayla uygulanır ve eski bir isteğin sonucu yeni
 *     katmanı **silemez** (token karşılaştırması).
 *  4. Başarılı yazmada katman yalnızca hâlâ en yeni eylemse kaldırılır;
 *     Room Flow'unun yayınladığı gerçek değer devralır.
 */
class OptimisticLibraryEdits(
    private val scope: CoroutineScope
) {
    private data class Pending(val edit: LibraryEdit, val token: Long)

    private val tokens = AtomicLong(0)
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val latestToken = ConcurrentHashMap<String, Long>()
    private val _pending = MutableStateFlow<Map<String, Pending>>(emptyMap())
    private val _edits = MutableStateFlow<Map<String, LibraryEdit>>(emptyMap())

    /** UI'ın okuduğu katman: medya anahtarı → gösterilecek geçici durum. */
    val edits: StateFlow<Map<String, LibraryEdit>> = _edits.asStateFlow()

    /**
     * [edit] katmanını hemen uygular ve [write] işlemini anahtar bazlı kilitle
     * çalıştırır. Hata durumunda katman geri alınır ve [onFailure] çağrılır.
     */
    fun submit(
        key: String,
        edit: LibraryEdit,
        onFailure: (Throwable) -> Unit = {},
        onSuccess: () -> Unit = {},
        write: suspend () -> Unit
    ) {
        scope.launch { execute(key, edit, onFailure, onSuccess, write) }
    }

    /**
     * [submit]'in askıya alınabilir gövdesi. Testler doğrudan çağırır; böylece
     * katman, sıra ve geri alma davranışı gerçek zamanlayıcı olmadan doğrulanır.
     */
    suspend fun execute(
        key: String,
        edit: LibraryEdit,
        onFailure: (Throwable) -> Unit = {},
        onSuccess: () -> Unit = {},
        write: suspend () -> Unit
    ) {
        val token = tokens.incrementAndGet()
        latestToken[key] = token
        _pending.update { it + (key to Pending(edit, token)) }
        _edits.update { it + (key to edit) }
        val isLatest = { latestToken[key] == token }
        try {
            lockFor(key).withLock { write() }
        } catch (cancelled: CancellationException) {
            if (isLatest()) {
                latestToken.remove(key)
                _pending.update { it - key }
                _edits.update { it - key }
            }
            throw cancelled
        } catch (error: Exception) {
            if (isLatest()) {
                latestToken.remove(key)
                _pending.update { it - key }
                _edits.update { it - key }
                onFailure(error)
            }
            return
        }

        // A callback failure must not be reported as a failed persistence write:
        // the Room transaction has already committed at this point.
        if (isLatest()) {
            latestToken.remove(key)
            _pending.update { it - key }
            _edits.update { it - key }
            onSuccess()
        }
    }

    /** Profil değişiminde veya testte tüm katmanları temizler. */
    fun clear() {
        latestToken.clear()
        _pending.value = emptyMap()
        _edits.value = emptyMap()
    }

    val pendingCount: Int get() = _edits.value.size

    private fun lockFor(key: String): Mutex = locks.getOrPut(key) { Mutex() }
}

/** [MediaUi] üzerine geçici katmanı uygular. Durum değişikliği tercihleri silmez. */
fun MediaUi.withLibraryEdit(edit: LibraryEdit?): MediaUi = when (edit) {
    null -> this
    is LibraryEdit.Status -> copy(watchStatus = edit.status)
    is LibraryEdit.Special -> copy(specialStatus = edit.status)
    LibraryEdit.Removed -> this
}


/** Profile-scoped key for transient UI edits; persistent media identity is unchanged. */
fun libraryEditKey(profileId: String, mediaKey: String): String =
    profileId.trim() + "::" + mediaKey
