package com.example.marscolonymanager.background

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.map

internal enum class ArchiveRefreshProgress { Idle, Queued, Running }

internal class ArchiveRefreshScheduler(context: Context) {
    private val manager = WorkManager.getInstance(context)

    val progress = manager.getWorkInfosForUniqueWorkFlow(WORK_NAME).map { jobs ->
        when (jobs.firstOrNull { !it.state.isFinished }?.state) {
            WorkInfo.State.RUNNING -> ArchiveRefreshProgress.Running
            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> ArchiveRefreshProgress.Queued
            else -> ArchiveRefreshProgress.Idle
        }
    }

    suspend fun enqueue(notifyOnSuccess: Boolean) {
        val request = OneTimeWorkRequestBuilder<ArchiveRefreshWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .setInputData(workDataOf(NOTIFY_ON_SUCCESS to notifyOnSuccess))
            .build()
        manager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request).await()
    }

    private companion object {
        const val WORK_NAME = "mars_archive_refresh"
    }
}

internal const val NOTIFY_ON_SUCCESS = "notify_on_success"
