package com.awarespan.guardian.service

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
import androidx.work.WorkerParameters
import com.awarespan.guardian.data.local.dao.IncidentDao
import com.awarespan.guardian.data.mapper.IncidentMapper
import com.awarespan.guardian.data.remote.api.SipApiService
import com.awarespan.guardian.domain.repository.AuthRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.LinkedHashSet
import java.util.concurrent.TimeUnit

/**
 * Cursor-based background incident recovery. Each page is persisted before its
 * cursor is committed, so a crash can replay a page but cannot skip it. Room's
 * incident primary key and the notification ID ledger make replay idempotent.
 */
class IncidentSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SyncEntryPoint {
        fun api(): SipApiService
        fun incidentDao(): IncidentDao
        fun incidentMapper(): IncidentMapper
        fun authRepository(): AuthRepository
        fun diagnosticLogger(): com.awarespan.guardian.data.logging.DiagnosticLogger
    }

    override suspend fun doWork(): Result = syncMutex.withLock {
        withContext(Dispatchers.IO) {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            SyncEntryPoint::class.java
        )
        val logger = entryPoint.diagnosticLogger()
        if (entryPoint.authRepository().currentUser() == null) {
            return@withContext Result.success()
        }

        val startedAt = System.currentTimeMillis()
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var cursor = prefs.getString(KEY_CURSOR, null)
        var initialized = prefs.getBoolean(KEY_INITIALIZED, false)
        val notifiedIds = LinkedHashSet(
            prefs.getStringSet(KEY_NOTIFIED_IDS, emptySet()) ?: emptySet()
        )
        var syncedCount = 0
        var pageCount = 0
        var morePagesRemain = false

        try {
            while (pageCount < MAX_PAGES_PER_RUN) {
                val response = entryPoint.api()
                    .getIncidentSyncPage(cursor, PAGE_SIZE)
                    .execute()
                if (!response.isSuccessful) {
                    throw IOException("Incident sync failed with HTTP ${response.code()}")
                }
                val page = response.body()
                    ?: throw IOException("Incident sync returned an empty response body")
                val items = IncidentSyncPolicy.uniqueById(page.items ?: emptyList())

                // Persist first. If the process dies before cursor commit, this page is safely replayed.
                if (items.isNotEmpty()) {
                    entryPoint.incidentDao().upsertAll(entryPoint.incidentMapper().toEntities(items))
                }

                if (initialized) {
                    for (item in items) {
                        if (IncidentSyncPolicy.shouldNotify(item, notifiedIds)) {
                            val threatType = item.threat?.type ?: item.threatType ?: "UNKNOWN"
                            val description = item.threat?.description ?: item.threatDescription ?: ""
                            NotificationService.notifyNewIncident(
                                applicationContext, item.id, threatType, description
                            )
                            notifiedIds.add(item.id)
                        }
                    }
                } else {
                    // First bootstrap is a silent baseline, not a replay of historical alerts.
                    items.mapNotNullTo(notifiedIds) { it.id }
                }
                while (notifiedIds.size > MAX_NOTIFIED_IDS) {
                    val iterator = notifiedIds.iterator()
                    if (iterator.hasNext()) { iterator.next(); iterator.remove() } else break
                }

                val nextCursor = page.nextCursor
                if (nextCursor.isNullOrBlank()) {
                    throw IOException("Incident sync omitted its continuation cursor")
                }
                if (page.hasMore && nextCursor == cursor) {
                    throw IOException("Incident sync cursor did not advance while more pages remain")
                }

                val nextInitialized = initialized || !page.hasMore
                if (!prefs.edit().putStringSet(KEY_NOTIFIED_IDS, LinkedHashSet(notifiedIds)).commit()) {
                    throw IOException("Could not persist incident notification deduplication state")
                }
                if (!prefs.edit()
                        .putString(KEY_CURSOR, nextCursor)
                        .putBoolean(KEY_INITIALIZED, nextInitialized)
                        .commit()) {
                    throw IOException("Could not persist incident sync cursor")
                }

                cursor = nextCursor
                initialized = nextInitialized
                syncedCount += items.size
                pageCount++
                morePagesRemain = page.hasMore
                if (!morePagesRemain) break
            }

            logger.logSyncEvent(
                "IncidentSyncWorker", syncedCount, System.currentTimeMillis() - startedAt
            )
            if (morePagesRemain) {
                logger.info("Sync", "Incident catch-up reached the per-run page limit; continuing from saved cursor on retry")
                Result.retry()
            } else {
                Result.success()
            }
        } catch (error: Exception) {
            logger.warn("Sync", "Cursor-based incident recovery failed; saved pages will be retried", error)
            Result.retry()
        }
        }
    }

    companion object {
        private val syncMutex = Mutex()
        private const val UNIQUE_WORK_NAME = "AwarespanIncidentSync"
        private const val UNIQUE_IMMEDIATE_WORK_NAME = "AwarespanIncidentSyncImmediate"
        private const val INITIAL_BACKOFF_SECONDS = 15L
        private const val PREFS_NAME = "awarespan_sync"
        private const val KEY_CURSOR = "incident_sync_cursor_v1"
        private const val KEY_INITIALIZED = "incident_sync_initialized_v1"
        private const val KEY_NOTIFIED_IDS = "incident_sync_notified_ids_v1"
        private const val PAGE_SIZE = 100
        private const val MAX_PAGES_PER_RUN = 10
        private const val MAX_NOTIFIED_IDS = 5000

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<IncidentSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            requestImmediate(context)
        }

        /** Catch up promptly whenever the authenticated app is opened or resumed. */
        fun requestImmediate(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<IncidentSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    INITIAL_BACKOFF_SECONDS,
                    TimeUnit.SECONDS
                )
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_IMMEDIATE_WORK_NAME)
        }
    }
}
