package app.cinethos.mobile

import android.app.Application
import app.cinethos.mobile.data.repository.CinethosLocalRepository

class CinethosApplication : Application() {
    lateinit var localRepository: CinethosLocalRepository
        private set

    override fun onCreate() {
        super.onCreate()
        localRepository = CinethosLocalRepository.create(this)
    }
}
