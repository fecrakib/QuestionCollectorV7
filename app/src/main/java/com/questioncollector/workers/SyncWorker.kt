package com.questioncollector.workers

import android.content.Context
import androidx.work.*
import com.questioncollector.sheets.SheetsClient

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if (SheetsClient.settings(applicationContext).first.isEmpty() ||
            SheetsClient.syncAll(applicationContext) == null) Result.success() else Result.retry()

    companion object {
        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("sync", ExistingWorkPolicy.REPLACE, request)
        }
    }
}
