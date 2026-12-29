package app.cinethos.mobile

import android.app.Application
import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.cloud.CloudGatewayFactory
import app.cinethos.mobile.data.cloud.CloudSyncCoordinator
import app.cinethos.mobile.data.cloud.CloudSyncScheduler
import app.cinethos.mobile.data.cloud.CloudSyncStateStore
import app.cinethos.mobile.data.cloud.LazyCloudSessionStore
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
import java.util.UUID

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
    lateinit var cloudCoordinator: CloudSyncCoordinator
        private set
    lateinit var cloudScheduler: CloudSyncScheduler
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

        cloudScheduler = CloudSyncScheduler(applicationContext)
        // Config is public and optional. Invalid/privileged config fails closed:
        // no gateway and no network request.
        val cloudGateway = runCatching { CloudGatewayFactory.createOrNull() }.getOrNull()
        cloudCoordinator = CloudSyncCoordinator(
            gatewayProvider = { cloudGateway },
            sessionStore = LazyCloudSessionStore(applicationContext),
            dao = database.cinethosDao(),
            stateStore = CloudSyncStateStore(applicationContext),
            deviceId = cloudDeviceId(),
            onSessionChanged = { signedIn ->
                if (signedIn) {
                    runCatching { cloudScheduler.schedulePeriodic() }
                    cloudScheduler.syncNow()
                } else {
                    runCatching { cloudScheduler.cancelAll() }
                }
            }
        )
        if (cloudGateway != null) {
            runCatching { cloudScheduler.schedulePeriodic() }
        }
    }

    private fun cloudDeviceId(): String {
        val preferences = getSharedPreferences("cinethos-local-settings", Context.MODE_PRIVATE)
        preferences.getString("cloud_device_id", null)?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{8,80}")) }
            ?.let { return it }
        val created = "android-" + UUID.randomUUID().toString().replace("-", "").take(24)
        preferences.edit().putString("cloud_device_id", created).commit()
        return created
    }
}
