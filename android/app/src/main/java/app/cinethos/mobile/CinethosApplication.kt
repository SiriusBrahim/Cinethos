package app.cinethos.mobile

import android.app.Application
import android.content.Context
import app.cinethos.mobile.core.image.ImageCachePolicy
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.migration.LegacyMigrationCoordinator
import app.cinethos.mobile.data.migration.LegacyMigrationGate
import app.cinethos.mobile.data.migration.LegacyWebStorageReadResult
import app.cinethos.mobile.data.migration.LegacyWebStorageReader
import app.cinethos.mobile.data.migration.LegacyWebViewDataLocator
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.ui.contract.AndroidBackupGateway
import app.cinethos.mobile.ui.contract.BackupGateway
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.TmdbCatalogGateway
import app.cinethos.mobile.ui.store.LocalStore
import app.cinethos.mobile.ui.store.SharedPreferencesSurfacedStore
import app.cinethos.mobile.ui.store.RepositoryLocalStore
import app.cinethos.mobile.ui.store.SharedPreferencesThemeStore
import app.cinethos.mobile.ui.store.ThemeStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

class CinethosApplication : Application(), ImageLoaderFactory {
    /** Single Room instance shared by the local UI repository and the N-04/N-05 layers. */
    lateinit var database: CinethosDatabase
        private set

    lateinit var localRepository: CinethosLocalRepository
        private set
    lateinit var localStore: LocalStore
        private set
    lateinit var backupGateway: BackupGateway
        private set
    lateinit var themeStore: ThemeStore
        private set
    lateinit var catalogGateway: CatalogGateway
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = CinethosDatabase.build(applicationContext)
        localRepository = CinethosLocalRepository(
            database.cinethosDao(),
            getSharedPreferences(
                app.cinethos.mobile.data.repository.CinethosLocalRepository.PREFERENCES_NAME,
                Context.MODE_PRIVATE
            )
        )
        localStore = RepositoryLocalStore(localRepository)
        backupGateway = AndroidBackupGateway(applicationContext, database)
        themeStore = SharedPreferencesThemeStore(applicationContext)

        val tmdbConfig = TmdbConfig.fromBuildConfig()
        catalogGateway = TmdbCatalogGateway(
            repository = TmdbCatalogRepository(
                config = tmdbConfig,
                api = TmdbApi(tmdbConfig),
                dao = database.cinethosDao()
            ),
            // Write path + personalised feed read the same Room instance as the UI.
            localRepository = localRepository,
            dao = database.cinethosDao(),
            surfacedStore = SharedPreferencesSurfacedStore(applicationContext)
        )

        // A1: eski WebView kullanıcısı ilk kez native sürümü açtığında
        // localStorage verisi boş veritabanına MERGE ile taşınır.
        if (LegacyWebViewDataLocator.exists(applicationContext)) {
            // Round 16: göç bitmeden UI varsayılan profil oluşturmasın.
            LegacyMigrationGate.begin()
            appScope.launch {
                try {
                    LegacyMigrationCoordinator(
                        dao = database.cinethosDao(),
                        backupRepository = CinethosBackupRepository(database),
                        filesDir = filesDir,
                        readLocalStorage = {
                            withTimeoutOrNull(LEGACY_READ_TIMEOUT_MS) {
                                LegacyWebStorageReader(applicationContext).read()
                            } ?: LegacyWebStorageReadResult.Timeout
                        }
                    ).run()
                } finally {
                    LegacyMigrationGate.finish()
                }
            }
        }
    }

    /**
     * Görsel önbelleği: sınırlı bellek + disk LRU'su. Aynı poster/arka plan
     * tekrar indirilmez; bozuk görsel uygulamayı düşürmez.
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizeBytes(ImageCachePolicy.memoryCacheBytes().toInt())
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve(ImageCachePolicy.DISK_CACHE_DIR))
                .maxSizeBytes(ImageCachePolicy.DISK_CACHE_BYTES)
                .build()
        }
        .crossfade(true)
        .respectCacheHeaders(true)
        .build()

    private companion object {
        /** WebView açılmazsa göç akışı açılışta asılı kalmasın. */
        const val LEGACY_READ_TIMEOUT_MS = 10_000L
    }
}
