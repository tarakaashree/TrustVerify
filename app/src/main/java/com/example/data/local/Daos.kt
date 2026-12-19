package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUser(id: String)
}

@Dao
interface GuestSessionDao {
    @Query("SELECT * FROM guest_sessions WHERE id = :id LIMIT 1")
    suspend fun getGuestSession(id: String): GuestSessionEntity?

    @Query("SELECT * FROM guest_sessions WHERE isExpired = 0 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestActiveGuest(): GuestSessionEntity?

    @Query("SELECT * FROM guest_sessions WHERE expiresAt <= :currentTime AND isExpired = 0")
    suspend fun getExpiredGuestSessions(currentTime: Long): List<GuestSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGuestSession(session: GuestSessionEntity)

    @Update
    suspend fun updateGuestSession(session: GuestSessionEntity)

    @Query("DELETE FROM guest_sessions WHERE id = :id")
    suspend fun deleteGuestSession(id: String)
}

@Dao
interface VerificationDao {
    @Query("SELECT * FROM verification_sessions WHERE userId = :userId AND NOT EXISTS (SELECT 1 FROM documents WHERE documents.sessionId = verification_sessions.id AND documents.isSampleDocument = 1) ORDER BY createdAt DESC")
    fun getSessionsForUser(userId: String): Flow<List<VerificationSessionEntity>>

    @Query("SELECT * FROM verification_sessions WHERE guestId = :guestId AND NOT EXISTS (SELECT 1 FROM documents WHERE documents.sessionId = verification_sessions.id AND documents.isSampleDocument = 1) ORDER BY createdAt DESC")
    fun getSessionsForGuest(guestId: String): Flow<List<VerificationSessionEntity>>

    @Query("SELECT * FROM verification_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: String): VerificationSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: VerificationSessionEntity)

    @Update
    suspend fun updateSession(session: VerificationSessionEntity)

    @Query("DELETE FROM verification_sessions WHERE guestId = :guestId")
    suspend fun deleteSessionsForGuest(guestId: String): Int

    @Query("SELECT COUNT(*) FROM verification_sessions")
    fun getTotalVerificationsCount(): Flow<Int>
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE sessionId = :sessionId AND isDeleted = 0")
    suspend fun getDocumentsForSession(sessionId: String): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE sessionId IN (SELECT id FROM verification_sessions WHERE guestId = :guestId)")
    suspend fun getDocumentsForGuest(guestId: String): List<DocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity)

    @Query("UPDATE documents SET isDeleted = 1 WHERE sessionId = :sessionId")
    suspend fun softDeleteDocumentsForSession(sessionId: String)

    @Query("DELETE FROM documents WHERE sessionId IN (SELECT id FROM verification_sessions WHERE guestId = :guestId)")
    suspend fun deleteDocumentsForGuest(guestId: String): Int
}

@Dao
interface VerificationSignalDao {
    @Query("SELECT * FROM verification_signals WHERE sessionId = :sessionId")
    suspend fun getSignalsForSession(sessionId: String): List<VerificationSignalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignals(signals: List<VerificationSignalEntity>)

    @Query("DELETE FROM verification_signals WHERE sessionId IN (SELECT id FROM verification_sessions WHERE guestId = :guestId)")
    suspend fun deleteSignalsForGuest(guestId: String): Int
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM audit_events ORDER BY timestamp DESC LIMIT 100")
    fun getRecentAuditEvents(): Flow<List<AuditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudit(event: AuditEventEntity)

    @Query("DELETE FROM audit_events WHERE actorId = :guestId AND actorType = 'GUEST'")
    suspend fun deleteAuditForGuest(guestId: String): Int
}

@Dao
interface CleanupDao {
    @Query("SELECT * FROM cleanup_jobs ORDER BY executedAt DESC LIMIT 20")
    fun getCleanupJobs(): Flow<List<CleanupJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCleanupJob(job: CleanupJobEntity)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_documents WHERE userId = :userId ORDER BY verifiedAt DESC")
    fun getVaultDocuments(userId: String): Flow<List<VaultDocumentEntity>>

    @Query("SELECT * FROM vault_documents WHERE userId = :userId AND slotType = :slotType LIMIT 1")
    suspend fun getVaultDocumentBySlot(userId: String, slotType: String): VaultDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultDocument(document: VaultDocumentEntity)

    @Query("DELETE FROM vault_documents WHERE id = :id")
    suspend fun deleteVaultDocument(id: String)

    @Query("DELETE FROM vault_documents WHERE userId = :userId AND slotType = :slotType")
    suspend fun deleteVaultDocumentBySlot(userId: String, slotType: String)

    @Query("DELETE FROM vault_documents WHERE userId = :userId")
    suspend fun deleteAllVaultDocumentsForUser(userId: String)
}
