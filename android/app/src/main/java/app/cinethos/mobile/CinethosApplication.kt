package app.cinethos.mobile

import android.app.Application
import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.CinethosLocalRepository

class CinethosApplication : Application() {
    /** Single Room instance shared by the local UI repository and the N-05 layers. */
    lateinit var database: CinethosDatabase
        private set

    lateinit var localRepository: CinethosLocalRepository
        private set

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(this, CinethosDatabase::class.java, CinethosDatabase.DATABASE_NAME)
            .addMigrations(CinethosDatabase.MIGRATION_1_2)
            .build()
        localRepository = CinethosLocalRepository(
            database.cinethosDao(),
            getSharedPreferences("cinethos-local-settings", Context.MODE_PRIVATE)
        )
        container = AppContainer(this, database, localRepository)
    }
}
