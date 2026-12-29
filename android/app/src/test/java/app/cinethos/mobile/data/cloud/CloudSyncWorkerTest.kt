package app.cinethos.mobile.data.cloud

import android.content.Context
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CloudSyncWorkerTest {
    private lateinit var context: Context

    @Before fun setUp() {
        context = RuntimeEnvironment.getApplication()
        val config = Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    }

    @Test fun workerReturnsSuccessWhenCloudIsNotConfigured() = runBlocking {
        val worker = TestListenableWorkerBuilder<CloudSyncWorker>(context).build()
        val result = worker.doWork()
        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test fun periodicAndImmediateWorkAreUniqueAndNetworkConstrained() {
        val scheduler = CloudSyncScheduler(context)
        scheduler.schedulePeriodic()
        scheduler.schedulePeriodic()
        val manager = WorkManager.getInstance(context)
        val periodic = manager.getWorkInfosForUniqueWork(CloudSyncScheduler.PERIODIC_WORK_NAME).get()
        assertEquals(1, periodic.size)
        assertEquals(NetworkType.CONNECTED, periodic.single().constraints.requiredNetworkType)

        scheduler.syncNow()
        scheduler.syncNow()
        val immediate = manager.getWorkInfosForUniqueWork(CloudSyncScheduler.IMMEDIATE_WORK_NAME).get()
        assertEquals(1, immediate.size)
        assertEquals(NetworkType.CONNECTED, immediate.single().constraints.requiredNetworkType)

        scheduler.cancelAll()
        val afterCancel = manager.getWorkInfosForUniqueWork(CloudSyncScheduler.PERIODIC_WORK_NAME).get()
        assertEquals(1, afterCancel.size)
    }
}
