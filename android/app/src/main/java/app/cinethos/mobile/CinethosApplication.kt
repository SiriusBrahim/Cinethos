package app.cinethos.mobile

import android.app.Application
import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.ui.contract.AndroidBackupGateway
import app.cinethos.mobile.ui.contract.BackupGateway
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.UnconfiguredCatalogGateway
import app.cinethos.mobile.ui.store.LocalStore
import app.cinethos.mobile.ui.store.RepositoryLocalStore
import app.cinethos.mobile.ui.store.SharedPreferencesThemeStore
import app.cinethos.mobile.ui.store.ThemeStore

class CinethosApplication : Application() {
    lateinit var localRepository: CinethosLocalRepository
        private set
    lateinit var localStore: LocalStore
        private set
    lateinit var backupGateway: BackupGateway
        private set
    lateinit var themeStore: ThemeStore
        private set

    /** N-05 replaces this with the configured TMDB gateway; UI stays unchanged. */
    val catalogGateway: CatalogGateway = UnconfiguredCatalogGateway

    override fun onCreate() {
        super.onCreate()
        val database = Room.databaseBuilder(
            applicationContext,
            CinethosDatabase::class.java,
            CinethosDatabase.DATABASE_NAME
        ).build()
        localRepository = CinethosLocalRepository(
            database.cinethosDao(),
            getSharedPreferences("cinethos-local-settings", MODE_PRIVATE)
        )
        localStore = RepositoryLocalStore(localRepository)
        backupGateway = AndroidBackupGateway(
            applicationContext,
            CinethosBackupRepository(database)
        )
        themeStore = SharedPreferencesThemeStore(applicationContext)
    }
}
