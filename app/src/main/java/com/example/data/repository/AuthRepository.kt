package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.model.AuditEventEntity
import com.example.data.model.GuestSessionEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.UUID

data class AuthUser(
    val id: String,
    val email: String,
    val fullName: String,
    val role: String = "USER",
    val provider: String = "LOCAL", // "LOCAL", "SUPABASE", "FIREBASE"
    val token: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class PendingOtp(
    val email: String,
    val fullName: String?,
    val passwordHash: String?,
    val expiresAt: Long,
    val isNewUser: Boolean,
    val remainingAttempts: Int = 3,
    val sentAt: Long = System.currentTimeMillis()
)

sealed class AuthState {
    object Unauthenticated : AuthState()
    data class AuthenticatedUser(val user: UserEntity, val sessionData: SessionData? = null) : AuthState()
    data class GuestUser(val guestSession: GuestSessionEntity) : AuthState()
}

class AuthRepository(
    private val database: AppDatabase,
    private val sessionManager: UserSessionManager
) {

    private val supabaseClient = SupabaseAuthClient(sessionManager)

    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _pendingOtp = MutableStateFlow<PendingOtp?>(null)
    val pendingOtp: StateFlow<PendingOtp?> = _pendingOtp.asStateFlow()

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun isValidEmail(email: String): Boolean {
            val trimmed = email.trim()
            return trimmed.isNotBlank() && EMAIL_REGEX.matches(trimmed)
        }
    }

    /**
     * Restores active user or guest session from persistent storage on startup.
     */
    suspend fun checkInitialSession(): AuthState = withContext(Dispatchers.IO) {
        val savedSession = sessionManager.getSession()

        if (savedSession != null) {
            if (savedSession.userId != null) {
                // Restore registered user session
                var user = database.userDao().getUserById(savedSession.userId)
                if (user == null && savedSession.email != null) {
                    user = database.userDao().getUserByEmail(savedSession.email)
                }

                if (user != null) {
                    val state = AuthState.AuthenticatedUser(user, savedSession)
                    _authState.value = state
                    return@withContext state
                } else if (savedSession.email != null) {
                    // Recreate local user entity from cloud token session
                    val newUser = UserEntity(
                        id = savedSession.userId,
                        email = savedSession.email,
                        passwordHash = "",
                        fullName = savedSession.fullName ?: "Verified User",
                        role = savedSession.role ?: "USER",
                        createdAt = savedSession.createdAt
                    )
                    database.userDao().insertUser(newUser)
                    val state = AuthState.AuthenticatedUser(newUser, savedSession)
                    _authState.value = state
                    return@withContext state
                }
            } else if (savedSession.guestId != null) {
                // Restore active guest session
                val guest = database.guestSessionDao().getGuestSession(savedSession.guestId)
                if (guest != null && guest.expiresAt > System.currentTimeMillis()) {
                    val state = AuthState.GuestUser(guest)
                    _authState.value = state
                    return@withContext state
                }
            }
        }

        // Secondary check: look for active guest in DB
        val latestGuest = database.guestSessionDao().getLatestActiveGuest()
        if (latestGuest != null && latestGuest.expiresAt > System.currentTimeMillis()) {
            val state = AuthState.GuestUser(latestGuest)
            _authState.value = state
            return@withContext state
        }

        _authState.value = AuthState.Unauthenticated
        AuthState.Unauthenticated
    }

    suspend fun initiateRegistration(email: String, password: String, fullName: String): Result<PendingOtp> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim().lowercase()
        if (!isValidEmail(trimmedEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid email format: Please enter a valid registered official email address (e.g., name@domain.com)"))
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }

        val existing = database.userDao().getUserByEmail(trimmedEmail)
        if (existing != null) {
            return@withContext Result.failure(IllegalStateException("An account with this email is already registered. Please log in."))
        }

        // Supabase creates the account and sends its confirmation code. Do not
        // create any local verification code: only Supabase may verify email ownership.
        val signup = supabaseClient.signUp(trimmedEmail, password, fullName.trim().ifEmpty { "User" })
        if (!signup.success) {
            return@withContext Result.failure(IllegalStateException(signup.errorMessage ?: "Could not request an email verification code."))
        }

        val expiresAt = System.currentTimeMillis() + (5L * 60 * 1000) // 5 minutes
        val pending = PendingOtp(
            email = trimmedEmail,
            fullName = fullName.trim().ifEmpty { "User" },
            passwordHash = hashPassword(password),
            expiresAt = expiresAt,
            isNewUser = true,
            remainingAttempts = 3
        )
        _pendingOtp.value = pending
        logAudit(trimmedEmail, "REGISTERED_USER", "OTP_DISPATCH", "Verification code requested from Supabase Auth")
        Result.success(pending)
    }

    suspend fun registerEmail(email: String, password: String, fullName: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val normalized = email.trim().lowercase()
        if (!isValidEmail(normalized)) return@withContext Result.failure(IllegalArgumentException("Please enter a valid email address."))
        if (password.length < 6) return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        if (database.userDao().getUserByEmail(normalized) != null) return@withContext Result.failure(IllegalStateException("An account with this email is already registered. Please log in."))
        val user = UserEntity(UUID.randomUUID().toString(), normalized, hashPassword(password), fullName.trim().ifBlank { "User" }, isEmailVerified = false)
        database.userDao().insertUser(user)
        val session = SessionData(user.id, null, user.email, user.fullName, user.role, "LOCAL", null, null, System.currentTimeMillis(), System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000)
        sessionManager.saveSession(session)
        _authState.value = AuthState.AuthenticatedUser(user, session)
        Result.success(user)
    }

    suspend fun loginWithRegisteredEmail(email: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val normalized = email.trim().lowercase()
        if (!isValidEmail(normalized)) return@withContext Result.failure(IllegalArgumentException("Please enter a valid email address."))
        var user = database.userDao().getUserByEmail(normalized)
            ?: return@withContext Result.failure(IllegalArgumentException("The following email id does not exist: $normalized"))
        if (password.length < 6) return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        // Accounts created by the earlier passwordless release have no stored
        // password. On this already-trusted device, upgrade that record on the
        // account owner's first password login instead of locking them out.
        if (user.passwordHash.isBlank()) {
            user = user.copy(passwordHash = hashPassword(password))
            database.userDao().updateUser(user)
        } else if (user.passwordHash != hashPassword(password)) {
            return@withContext Result.failure(IllegalArgumentException("Incorrect password."))
        }
        val session = SessionData(user.id, null, user.email, user.fullName, user.role, "LOCAL", null, null, System.currentTimeMillis(), System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000)
        sessionManager.saveSession(session)
        _authState.value = AuthState.AuthenticatedUser(user, session)
        Result.success(user)
    }

    suspend fun requestLoginOtp(email: String): Result<PendingOtp> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim().lowercase()
        if (!isValidEmail(trimmedEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid email format: Please enter a valid registered official email address (e.g., name@domain.com)"))
        }
        val user = database.userDao().getUserByEmail(trimmedEmail)
            ?: return@withContext Result.failure(IllegalArgumentException("No account registered for $trimmedEmail. Please create an account."))

        val delivery = supabaseClient.sendEmailOtp(trimmedEmail)
        if (delivery.isFailure) return@withContext Result.failure(delivery.exceptionOrNull()!!)
        val expiresAt = System.currentTimeMillis() + (5L * 60 * 1000)
        val pending = PendingOtp(
            email = trimmedEmail,
            fullName = user.fullName,
            passwordHash = null,
            expiresAt = expiresAt,
            isNewUser = false,
            remainingAttempts = 3
        )
        _pendingOtp.value = pending
        logAudit(user.id, "REGISTERED_USER", "LOGIN_OTP_DISPATCH", "Login OTP dispatched to $trimmedEmail")
        Result.success(pending)
    }

    suspend fun verifyOtp(enteredCode: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val pending = _pendingOtp.value
            ?: return@withContext Result.failure(IllegalStateException("No pending verification session. Please request a new code."))

        if (System.currentTimeMillis() > pending.expiresAt) {
            _pendingOtp.value = null
            return@withContext Result.failure(IllegalArgumentException("Verification code expired (5-minute limit). Please request a new OTP."))
        }

        val cloudVerification = supabaseClient.verifyEmailOtp(pending.email, enteredCode.trim())
        if (!cloudVerification.success || cloudVerification.userId.isNullOrBlank()) {
            return@withContext Result.failure(IllegalArgumentException(cloudVerification.errorMessage ?: "Invalid or expired verification code."))
        }

        // Only a code verified by Supabase can create or log in a local user.
        if (pending.isNewUser) {
            val userId = cloudVerification.userId

            val user = UserEntity(
                id = userId,
                email = pending.email,
                passwordHash = pending.passwordHash ?: "",
                fullName = pending.fullName ?: "User",
                role = "USER",
                isEmailVerified = true,
                createdAt = System.currentTimeMillis()
            )

            database.userDao().insertUser(user)

            val sessionData = SessionData(
                userId = user.id,
                guestId = null,
                email = user.email,
                fullName = user.fullName,
                role = user.role,
                authProvider = "SUPABASE",
                accessToken = cloudVerification.accessToken,
                refreshToken = cloudVerification.refreshToken,
                createdAt = System.currentTimeMillis(),
                expiresAt = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000)
            )
            sessionManager.saveSession(sessionData)

            logAudit(user.id, "REGISTERED_USER", "EMAIL_VERIFIED_SIGNUP", "Account officially verified via email OTP for ${user.email}")
            _pendingOtp.value = null
            _authState.value = AuthState.AuthenticatedUser(user, sessionData)
            Result.success(user)
        } else {
            val user = database.userDao().getUserByEmail(pending.email)
                ?: UserEntity(
                    id = cloudVerification.userId,
                    email = pending.email,
                    passwordHash = "",
                    fullName = pending.fullName ?: "Verified User",
                    isEmailVerified = true
                ).also { database.userDao().insertUser(it) }
            val sessionData = SessionData(
                userId = user.id,
                guestId = null,
                email = user.email,
                fullName = user.fullName,
                role = user.role,
                authProvider = "SUPABASE",
                accessToken = cloudVerification.accessToken,
                refreshToken = cloudVerification.refreshToken,
                createdAt = System.currentTimeMillis(),
                expiresAt = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000)
            )
            sessionManager.saveSession(sessionData)
            logAudit(user.id, "REGISTERED_USER", "OTP_LOGIN", "Successful email OTP login for ${user.email}")
            _pendingOtp.value = null
            _authState.value = AuthState.AuthenticatedUser(user, sessionData)
            Result.success(user)
        }
    }

    suspend fun resendOtp(): Result<PendingOtp> = withContext(Dispatchers.IO) {
        val current = _pendingOtp.value
            ?: return@withContext Result.failure(IllegalStateException("No active verification session to resend"))
        if (current.isNewUser) {
            val resend = supabaseClient.resendSignupOtp(current.email)
            if (resend.isFailure) return@withContext Result.failure(resend.exceptionOrNull()!!)
        } else {
            val resend = supabaseClient.sendEmailOtp(current.email)
            if (resend.isFailure) return@withContext Result.failure(resend.exceptionOrNull()!!)
        }
        val newExpiresAt = System.currentTimeMillis() + (5L * 60 * 1000)
        val updated = current.copy(
            expiresAt = newExpiresAt,
            remainingAttempts = 3,
            sentAt = System.currentTimeMillis()
        )
        _pendingOtp.value = updated
        logAudit(current.email, "REGISTERED_USER", "OTP_RESEND", "New official verification code dispatched to ${current.email}")
        Result.success(updated)
    }

    fun cancelOtp() {
        _pendingOtp.value = null
    }

    suspend fun login(email: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim().lowercase()
        if (!isValidEmail(trimmedEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid email format: Please enter a valid registered official email address (e.g., name@domain.com)"))
        }
        if (password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter your password"))
        }

        // 1. Check Supabase Cloud if configured
        val supabaseResp = supabaseClient.signIn(trimmedEmail, password)

        var user = database.userDao().getUserByEmail(trimmedEmail)

        if (supabaseResp.success && supabaseResp.userId != null) {
            if (user == null) {
                user = UserEntity(
                    id = supabaseResp.userId,
                    email = trimmedEmail,
                    passwordHash = hashPassword(password),
                    fullName = "Cloud User",
                    role = "USER",
                    isEmailVerified = true,
                    createdAt = System.currentTimeMillis()
                )
                database.userDao().insertUser(user)
            }
        } else {
            // Local fallback verification
            if (user == null) {
                return@withContext Result.failure(IllegalArgumentException("The following email id does not exist: $trimmedEmail"))
            }

            val expectedHash = hashPassword(password)
            if (user.passwordHash.isBlank()) {
                // One-time local migration for records made before password
                // authentication was added. Future logins use this hash.
                user = user.copy(passwordHash = expectedHash)
                database.userDao().updateUser(user)
            } else if (user.passwordHash != expectedHash) {
                logAudit(user.id, "REGISTERED_USER", "LOGIN_FAILED", "Failed login attempt for $trimmedEmail")
                return@withContext Result.failure(IllegalArgumentException("Incorrect password for $trimmedEmail"))
            }
        }

        val sessionData = SessionData(
            userId = user.id,
            guestId = null,
            email = user.email,
            fullName = user.fullName,
            role = user.role,
            authProvider = if (supabaseResp.success) "SUPABASE" else "LOCAL",
            accessToken = supabaseResp.accessToken,
            refreshToken = supabaseResp.refreshToken,
            createdAt = System.currentTimeMillis(),
            expiresAt = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000)
        )
        sessionManager.saveSession(sessionData)

        logAudit(user.id, "REGISTERED_USER", "LOGIN", "Successful persistent login for $trimmedEmail")
        _authState.value = AuthState.AuthenticatedUser(user, sessionData)
        Result.success(user)
    }

    // Vault PIN helpers
    fun hasVaultPin(): Boolean = sessionManager.hasVaultPin()
    fun saveVaultPin(pin: String) = sessionManager.saveVaultPin(pin)
    fun verifyVaultPin(pin: String): Boolean = sessionManager.verifyVaultPin(pin)
    fun clearVaultPin() = sessionManager.clearVaultPin()

    suspend fun continueAsGuest(): GuestSessionEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val expires = now + (7L * 24 * 60 * 60 * 1000) // Exactly 7 days
        val guest = GuestSessionEntity(
            id = UUID.randomUUID().toString(),
            deviceIdentifier = UUID.randomUUID().toString(),
            createdAt = now,
            expiresAt = expires,
            isExpired = false
        )
        database.guestSessionDao().insertGuestSession(guest)

        // Persist guest session
        sessionManager.saveSession(
            SessionData(
                userId = null,
                guestId = guest.id,
                email = null,
                fullName = "Guest User",
                role = "GUEST",
                authProvider = "GUEST",
                accessToken = null,
                refreshToken = null,
                createdAt = now,
                expiresAt = expires
            )
        )

        logAudit(guest.id, "GUEST", "GUEST_SESSION_START", "Guest session initialized with 7-day retention expiry.")
        _authState.value = AuthState.GuestUser(guest)
        guest
    }

    suspend fun resetPassword(email: String, newPassword: String? = null): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim().lowercase()
        val user = database.userDao().getUserByEmail(trimmedEmail)

        // Supabase recovery email attempt
        supabaseClient.recoverPassword(trimmedEmail)

        if (newPassword != null) {
            if (user == null) {
                return@withContext Result.failure(IllegalArgumentException("No account found with this email"))
            }
            if (newPassword.length < 6) {
                return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
            }

            val updated = user.copy(passwordHash = hashPassword(newPassword))
            database.userDao().updateUser(updated)
            logAudit(user.id, "REGISTERED_USER", "PASSWORD_RESET", "Password reset for $trimmedEmail")
        }

        Result.success(Unit)
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        when (val current = _authState.value) {
            is AuthState.AuthenticatedUser -> {
                logAudit(current.user.id, "REGISTERED_USER", "LOGOUT", "User logged out")
            }
            is AuthState.GuestUser -> {
                logAudit(current.guestSession.id, "GUEST", "GUEST_LEAVE", "Guest left active session")
            }
            AuthState.Unauthenticated -> {}
        }
        sessionManager.clearSession()
        _authState.value = AuthState.Unauthenticated
    }

    suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        val current = _authState.value
        if (current !is AuthState.AuthenticatedUser) {
            return@withContext Result.failure(IllegalStateException("No authenticated user to delete"))
        }

        val userId = current.user.id
        val email = current.user.email

        // 1. Audit log the deletion before wiping
        logAudit(userId, "REGISTERED_USER", "ACCOUNT_DELETED", "Account and all stored data permanently deleted for $email")

        // 2. Delete all vault documents & shred files
        try {
            database.vaultDao().deleteAllVaultDocumentsForUser(userId)
            database.documentDao().deleteDocumentsForGuest(userId)
        } catch (e: Exception) {
            // best-effort cleanup
        }

        // 3. Remove user record from DB
        database.userDao().deleteUser(userId)

        // 4. Wipe vault pin and session
        sessionManager.clearVaultPin()
        sessionManager.clearSession()
        _authState.value = AuthState.Unauthenticated

        Result.success(Unit)
    }

    fun saveSupabaseConfig(url: String, anonKey: String) {
        sessionManager.saveSupabaseConfig(url, anonKey)
    }

    fun getSupabaseUrl(): String = sessionManager.getSupabaseUrl()
    fun getSupabaseAnonKey(): String = sessionManager.getSupabaseAnonKey()

    private suspend fun logAudit(actorId: String, actorType: String, action: String, details: String) {
        database.auditDao().insertAudit(
            AuditEventEntity(
                id = UUID.randomUUID().toString(),
                sessionId = null,
                actorId = actorId,
                actorType = actorType,
                action = action,
                details = details,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    private fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
