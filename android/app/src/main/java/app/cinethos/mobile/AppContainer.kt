package app.cinethos.mobile

import android.content.Context
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.backup.AndroidBackupFileGateway
import app.cinethos.mobile.data.backup.JsonBackupService
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.domain.usecase.LocalRecommendationUseCase

/**
 * Manual dependency container for the N-04/N-05 layers. The UI never touches
 * Room or HTTP directly; it sees repositories, services and use cases only.
 */
class AppContainer(
    context: Context,
    database: CinethosDatabase,
    private val localRepository: app.cinethos.mobile.data.repository.CinethosLocalRepository
) {
    private val appContext = context.applicationContext

    val dao: CinethosDao = database.cinethosDao()

    val tmdbConfig: TmdbConfig = TmdbConfig.fromBuildConfig()

    val backupService: JsonBackupService = JsonBackupService(
        database = database,
        dao = dao,
        files = AndroidBackupFileGateway(appContext)
    )

    val catalogRepository: TmdbCatalogRepository = TmdbCatalogRepository(
        config = tmdbConfig,
        api = TmdbApi(tmdbConfig),
        dao = dao
    )

    val recommendationUseCase: LocalRecommendationUseCase = LocalRecommendationUseCase(dao)

    val activeProfileId: String?
        get() = localRepository.activeProfileId()
}
