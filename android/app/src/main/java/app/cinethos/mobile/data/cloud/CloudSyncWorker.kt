package app.cinethos.mobile.data.cloud

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import app.cinethos.mobile.CinethosApplication
import java.util.concurrent.TimeUnit

/**
 * Background cloud sync. It only runs when the user is signed in and the app
 * has public Supabase config. Network is a hard constraint; WorkManager unique
 * names plus the coordinator mutex prevent overlapping rounds.
 */
class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? CinethosApplication ?: return Result.failure()
        val coordinator = app.cloudCoordinator
        if (!coordinator.isConfigured()) return Result.success()
        if (coordinator.currentSession() == null) return Result.success()
        val report = coordinator.sync()
        return when {
            report.skippedBusy -> Result.success()
            report.ok -> Result.success()
            report.retryable -> Result.retry()
            else -> Result.success()
        }
    }
}

/** WorkManager scheduling boundary; uses unique work and network constraint. */
class CloudSyncScheduler(private val context: Context) {
    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun syncNow() {
        val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun cancelAll() {
        val manager = WorkManager.getInstance(context)
        manager.cancelUniqueWork(PERIODIC_WORK_NAME)
        manager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
    }

    companion object {
        const val PERIODIC_WORK_NAME = "cinethos-cloud-sync-periodic"
        const val IMMEDIATE_WORK_NAME = "cinethos-cloud-sync-now"
        const val TAG = "cinethos-cloud-sync"
    }
}

/**
 * Session storage is initialized on first use so app start-up and local-only
 * Robolectric tests never touch Android Keystore.
 */
class LazyCloudSessionStore(context: Context) : CloudSessionStore {
    private val delegate by lazy { SecureCloudSessionStore(context.applicationContext) }
    override fun read(): CloudSession? = delegate.read()
    override fun write(session: CloudSession) = delegate.write(session)
    override fun clear() = delegate.clear()
}
