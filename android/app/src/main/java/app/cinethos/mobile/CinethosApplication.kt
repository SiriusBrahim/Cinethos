package app.cinethos.mobile

import android.app.Application
import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.ui.contract.AndroidBackupGateway
import app.cinethos.mobile.ui.contract.BackupGateway
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.TmdbCatalogGateway
import app.cinethos.mobile.ui.store.LocalStore
import app.cinethos.mobile.ui.store.RepositoryLocalStore
import app.cinethos.mobile.ui.store.SharedPreferencesThemeStore
import app.cinethos.mobile.ui.store.ThemeStore

class CinethosApplication : Application() {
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
    lateinit var tmdbApi: TmdbApi
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            CinethosDatabase::class.java,
            CinethosDatabase.DATABASE_NAME
        )
            .addMigrations(CinethosDatabase.MIGRATION_1_2, CinethosDatabase.MIGRATION_2_3)
            .build()
        localRepository = CinethosLocalRepository(
            database.cinethosDao(),
            getSharedPreferences(
                app.cinethos.mobile.data.repository.CinethosLocalRepository.PREFERENCES_NAME,
                Context.MODE_PRIVATE
            )
        )
        localStore = RepositoryLocalStore(localRepository)
        backupGateway = AndroidBackupGateway(applicationContext, database, localRepository = localRepository)
        themeStore = SharedPreferencesThemeStore(applicationContext)

        val tmdbConfig = TmdbConfig.fromBuildConfig()
        tmdbApi = TmdbApi(tmdbConfig)
        catalogGateway = TmdbCatalogGateway(
            repository = TmdbCatalogRepository(
                config = tmdbConfig,
                api = tmdbApi,
                dao = database.cinethosDao()
            ),
            // Write path + personalised feed read the same Room instance as the UI.
            localRepository = localRepository,
            dao = database.cinethosDao()
        )
    }
}
