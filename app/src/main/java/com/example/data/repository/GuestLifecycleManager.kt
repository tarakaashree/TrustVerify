package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.model.AuditEventEntity
import com.example.data.model.CleanupJobEntity
import com.example.data.model.GuestSessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class GuestLifecycleManager(
    private val database: AppDatabase,
    private val storageManager: DocumentStorageManager
) {

    /**
     * Purges a specific guest session and all associated documents, selfies, and signals.
     */
    suspend fun purgeGuestSession(guestId: String): GuestPurgeResult = withContext(Dispatchers.IO) {
        val guest = database.guestSessionDao().getGuestSession(guestId)
            ?: return@withContext GuestPurgeResult(success = false, message = "Guest session not found")

        // 1. Find all documents belonging to this guest
        val documents = database.documentDao().getDocumentsForGuest(guestId)
        var filesDeletedCount = 0

        // 2. Securely shred each file from disk
        for (doc in documents) {
            val deleted = storageManager.shredFile(doc.localFilePath)
            if (deleted) filesDeletedCount++
        }

        // 3. Delete database records
        val docsDeleted = database.documentDao().deleteDocumentsForGuest(guestId)
        val signalsDeleted = database.verificationSignalDao().deleteSignalsForGuest(guestId)
        val sessionsDeleted = database.verificationDao().deleteSessionsForGuest(guestId)
        database.auditDao().deleteAuditForGuest(guestId)
        database.guestSessionDao().deleteGuestSession(guestId)

        // 4. Record privacy cleanup job audit record (anonymized)
        val cleanupJob = CleanupJobEntity(
            id = UUID.randomUUID().toString(),
            executedAt = System.currentTimeMillis(),
            guestSessionsPurged = 1,
            documentsDeleted = docsDeleted,
            filesDeleted = filesDeletedCount,
            status = "SUCCESS"
        )
        database.cleanupDao().insertCleanupJob(cleanupJob)

        database.auditDao().insertAudit(
            AuditEventEntity(
                id = UUID.randomUUID().toString(),
                sessionId = null,
                actorId = "SYSTEM",
                actorType = "SYSTEM_CLEANUP",
                action = "GUEST_PURGED_MANUAL",
                details = "Purged guest $guestId: $docsDeleted doc records, $filesDeletedCount files shredded, $sessionsDeleted sessions removed.",
                timestamp = System.currentTimeMillis()
            )
        )

        GuestPurgeResult(
            success = true,
            message = "Guest data securely wiped: $filesDeletedCount files shredded, $docsDeleted records purged."
        )
    }

    /**
     * Checks and automatically purges all guest sessions older than 7 days.
     */
    suspend fun purgeExpiredGuestSessions(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val expiredGuests = database.guestSessionDao().getExpiredGuestSessions(now)
        var totalPurged = 0

        for (guest in expiredGuests) {
            purgeGuestSession(guest.id)
            totalPurged++
        }

        totalPurged
    }

    /**
     * Calculates time remaining for a guest session (in milliseconds).
     */
    fun calculateRemainingMillis(session: GuestSessionEntity): Long {
        val remaining = session.expiresAt - System.currentTimeMillis()
        return if (remaining > 0) remaining else 0L
    }

    /**
     * Formats remaining time into human readable string (e.g. "6 days, 22 hours remaining").
     */
    fun formatRemainingTime(remainingMillis: Long): String {
        if (remainingMillis <= 0) return "Expired"
        val seconds = remainingMillis / 1000
        val days = seconds / (24 * 3600)
        val hours = (seconds % (24 * 3600)) / 3600
        val minutes = (seconds % 3600) / 60
        return when {
            days > 0 -> "$days days, $hours hrs remaining"
            hours > 0 -> "$hours hours, $minutes mins remaining"
            else -> "$minutes minutes remaining"
        }
    }
}

data class GuestPurgeResult(
    val success: Boolean,
    val message: String
)
