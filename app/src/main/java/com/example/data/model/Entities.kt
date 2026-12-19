package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val passwordHash: String,
    val fullName: String,
    val role: String = "USER", // "USER", "ADMIN"
    val isEmailVerified: Boolean = false,
    val verificationOtp: String? = null,
    val otpExpiresAt: Long? = null,
    val vaultPinHash: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "guest_sessions")
data class GuestSessionEntity(
    @PrimaryKey val id: String,
    val deviceIdentifier: String,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + (7L * 24 * 60 * 60 * 1000), // Exactly 7 days
    val isExpired: Boolean = false,
    val deletedAt: Long? = null
)

@Entity(tableName = "verification_sessions")
data class VerificationSessionEntity(
    @PrimaryKey val id: String,
    val userId: String?,
    val guestId: String?,
    val documentType: String,
    val status: String, // "PENDING", "PROCESSING", "COMPLETED", "FAILED"
    val resultStatus: String, // "VERIFIED", "STEP_UP_VERIFICATION", "NEEDS_REVIEW", "REJECTED"
    val trustScore: Int, // 0 - 100
    val riskLevel: String, // "LOW", "MEDIUM", "HIGH", "CRITICAL"
    val extractedName: String?,
    val extractedDocNumberMasked: String?,
    val extractedDob: String?,
    val extractedExpiry: String?,
    val summaryReasons: String,
    val geminiExplanation: String?,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String,
    val localFilePath: String,
    val documentType: String,
    val qualityScore: Float,
    val blurScore: Float,
    val glareScore: Float,
    val brightnessScore: Float,
    val isSampleDocument: Boolean = false,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_documents")
data class VaultDocumentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val slotType: String, // "AADHAAR_CARD", "DRIVERS_LICENSE", "NATIONAL_ID", "PASSPORT", "RESIDENCE_PERMIT"
    val fileName: String,
    val filePath: String,
    val verifiedAt: Long = System.currentTimeMillis(),
    val extractedDocNumberMasked: String?,
    val extractedHolderName: String?,
    val classificationConfidence: Float
)

@Entity(tableName = "verification_signals")
data class VerificationSignalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val signalKey: String,
    val category: String, // "QUALITY", "OCR", "LAYOUT", "TAMPER", "BIOMETRICS", "CONSISTENCY"
    val value: String,
    val score: Float,
    val confidence: Float,
    val isFlagged: Boolean,
    val details: String
)

@Entity(tableName = "audit_events")
data class AuditEventEntity(
    @PrimaryKey val id: String,
    val sessionId: String?,
    val actorId: String,
    val actorType: String, // "REGISTERED_USER", "GUEST", "SYSTEM_CLEANUP"
    val action: String, // "LOGIN", "UPLOAD", "PIPELINE_RUN", "GUEST_PURGED", "SESSION_EXPIRED"
    val details: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "cleanup_jobs")
data class CleanupJobEntity(
    @PrimaryKey val id: String,
    val executedAt: Long = System.currentTimeMillis(),
    val guestSessionsPurged: Int,
    val documentsDeleted: Int,
    val filesDeleted: Int,
    val status: String // "SUCCESS", "FAILED"
)
