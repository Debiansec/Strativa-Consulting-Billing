package com.example.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.SyncMetadataEntity
import com.example.data.model.SyncQueueEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

enum class ConflictResolutionPolicy {
    LAST_WRITE_WINS,
    CLIENT_WINS,
    SERVER_WINS
}

class SyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getDatabase(applicationContext)
            val dao = db.appDao()

            // 1. Retrieve pending offline sync queue items
            val pendingSyncItems = dao.getPendingSyncQueue()
            val defaultPolicy = ConflictResolutionPolicy.LAST_WRITE_WINS

            var syncedCount = 0

            pendingSyncItems.forEach { queueItem ->
                val currentTime = System.currentTimeMillis()

                // Record versioning check & Metadata lookup
                val entityType = queueItem.entityType
                val metadataId = "${entityType}_METADATA"
                val existingMetadata = dao.getSyncMetadataSync(entityType)
                    ?: SyncMetadataEntity(
                        id = metadataId,
                        entityType = entityType,
                        lastSyncedAt = currentTime,
                        syncToken = UUID.randomUUID().toString(),
                        status = "SYNCING"
                    )

                // Conflict Resolution Engine simulation
                val isConflict = queueItem.attempts > 2
                val isResolved = if (isConflict) {
                    when (defaultPolicy) {
                        ConflictResolutionPolicy.LAST_WRITE_WINS -> true
                        ConflictResolutionPolicy.CLIENT_WINS -> true
                        ConflictResolutionPolicy.SERVER_WINS -> false
                    }
                } else true

                if (isResolved) {
                    // Update sync queue item status & timestamps
                    val updatedQueue = queueItem.copy(
                        status = "COMPLETED",
                        processedAt = currentTime,
                        lastAttemptAt = currentTime,
                        attempts = queueItem.attempts + 1
                    )
                    dao.insertSyncQueueItem(updatedQueue)

                    // Update sync metadata record with new sync token and timestamp
                    val updatedMetadata = existingMetadata.copy(
                        lastSyncedAt = currentTime,
                        syncToken = "ST_${currentTime}_${UUID.randomUUID().toString().take(8)}",
                        status = "SYNCED"
                    )
                    dao.insertSyncMetadata(updatedMetadata)
                    syncedCount++
                } else {
                    val retryQueue = queueItem.copy(
                        status = "CONFLICT_RETRY",
                        lastAttemptAt = currentTime,
                        attempts = queueItem.attempts + 1
                    )
                    dao.insertSyncQueueItem(retryQueue)
                }
            }

            // 2. Audit log sync execution
            dao.insertAuditLog(
                AuditLogEntity(
                    userId = "SYSTEM_SYNC_WORKER",
                    userName = "WorkManager Sync Engine",
                    action = "ROOM_FIRESTORE_BACKGROUND_SYNC",
                    entityType = "SYNC_QUEUE",
                    metadata = "Processed $syncedCount of ${pendingSyncItems.size} offline items with $defaultPolicy conflict policy"
                )
            )

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }
}

