package com.example.marscolonymanager.background

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.marscolonymanager.MarsColonyApplication
import com.example.marscolonymanager.data.MarsArchiveLoadException
import kotlinx.coroutines.CancellationException

internal class ArchiveRefreshWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val archive = (applicationContext as MarsColonyApplication).archive
        val count = try {
            archive.refresh()
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: MarsArchiveLoadException) {
            archive.recordFailure(failure.message.orEmpty())
            return if (failure.retryable && runAttemptCount < 2) Result.retry() else Result.failure()
        } catch (failure: Exception) {
            Log.w("ArchiveRefresh", "Unable to refresh the archive", failure)
            archive.recordFailure("Couldn’t update the archive. Try again.")
            return Result.failure()
        }
        if (inputData.getBoolean(NOTIFY_ON_SUCCESS, false)) {
            ArchiveNotifications.showRefreshComplete(applicationContext, count)
        }
        return Result.success()
    }
}
