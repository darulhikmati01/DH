package com.example.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.remote.SupabaseBackendClient
import com.example.data.remote.SyncConflictException
import java.util.concurrent.TimeUnit

/**
 * Reliable WorkManager background worker that replays approved low-risk offline operations
 * (attendance & Qur'an learning logs) using unique operationId idempotency keys.
 *
 * Financial transactions are NEVER queued or replayed by this worker.
 */
class DarulSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.getInstance(applicationContext).schoolDao()
        val supabase = SupabaseBackendClient()
        val pending = dao.getPendingSyncOperations()
        if (pending.isEmpty()) return Result.success()

        // If Supabase is not yet configured, keep queued operations safely in Room
        // with clear diagnostic status rather than fabricating a sync success.
        if (!supabase.isConfigured()) {
            pending.forEach { op ->
                dao.updateSyncOperation(
                    op.copy(
                        status = "PENDING",
                        errorMessage = "Awaiting Supabase configuration (SUPABASE_URL & SUPABASE_PUBLISHABLE_KEY)."
                    )
                )
            }
            return Result.success()
        }

        var hadTransientFailure = false
        for (op in pending) {
            val pushResult = supabase.pushQueuedOperation(
                tableName = op.tableName,
                payloadJson = op.payloadJson
            )
            pushResult.onSuccess {
                dao.updateSyncOperation(
                    op.copy(
                        status = "SYNCED",
                        errorMessage = "",
                        serverConflictNote = "",
                        syncedAt = System.currentTimeMillis()
                    )
                )
            }.onFailure { err ->
                if (err is SyncConflictException) {
                    // Never overwrite a newer server record silently — flag for authorized conflict resolution
                    dao.updateSyncOperation(
                        op.copy(
                            status = "CONFLICT",
                            serverConflictNote = err.message ?: "Server record newer than local offline entry.",
                            errorMessage = err.message.orEmpty()
                        )
                    )
                } else {
                    hadTransientFailure = true
                    dao.updateSyncOperation(
                        op.copy(
                            status = "FAILED",
                            errorMessage = err.message ?: "Sync failed — will retry when connected."
                        )
                    )
                }
            }
        }

        // Prune synced entries older than 7 days
        val sevenDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
        dao.pruneOldSyncedOperations(sevenDaysAgo)

        return if (hadTransientFailure) Result.retry() else Result.success()
    }

    companion object {
        private const val UNIQUE_SYNC_WORK = "darul_hikam01_offline_sync"

        fun enqueueImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<DarulSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(UNIQUE_SYNC_WORK, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
