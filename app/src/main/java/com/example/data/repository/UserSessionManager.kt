package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig

data class SessionData(
    val userId: String?,
    val guestId: String?,
    val email: String?,
    val fullName: String?,
    val role: String?,
    val authProvider: String, // "LOCAL", "SUPABASE", "FIREBASE", "GUEST"
    val accessToken: String?,
    val refreshToken: String?,
    val createdAt: Long,
    val expiresAt: Long
)

class UserSessionManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(
        "trustverify_secure_session",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_USER_ID = "session_user_id"
        private const val KEY_GUEST_ID = "session_guest_id"
        private const val KEY_EMAIL = "session_email"
        private const val KEY_FULL_NAME = "session_full_name"
        private const val KEY_ROLE = "session_role"
        private const val KEY_PROVIDER = "session_provider"
        private const val KEY_ACCESS_TOKEN = "session_access_token"
        private const val KEY_REFRESH_TOKEN = "session_refresh_token"
        private const val KEY_CREATED_AT = "session_created_at"
        private const val KEY_EXPIRES_AT = "session_expires_at"

        // Supabase Cloud Configuration
        private const val KEY_SUPABASE_URL = "supabase_endpoint_url"
        private const val KEY_SUPABASE_ANON_KEY = "supabase_anon_key"
    }

    fun saveSession(session: SessionData) {
        prefs.edit().apply {
            putString(KEY_USER_ID, session.userId)
            putString(KEY_GUEST_ID, session.guestId)
            putString(KEY_EMAIL, session.email)
            putString(KEY_FULL_NAME, session.fullName)
            putString(KEY_ROLE, session.role)
            putString(KEY_PROVIDER, session.authProvider)
            putString(KEY_ACCESS_TOKEN, session.accessToken)
            putString(KEY_REFRESH_TOKEN, session.refreshToken)
            putLong(KEY_CREATED_AT, session.createdAt)
            putLong(KEY_EXPIRES_AT, session.expiresAt)
            apply()
        }
    }

    fun getSession(): SessionData? {
        val userId = prefs.getString(KEY_USER_ID, null)
        val guestId = prefs.getString(KEY_GUEST_ID, null)

        if (userId == null && guestId == null) {
            return null
        }

        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        // If expired guest session
        if (guestId != null && expiresAt > 0 && expiresAt <= System.currentTimeMillis()) {
            clearSession()
            return null
        }

        return SessionData(
            userId = userId,
            guestId = guestId,
            email = prefs.getString(KEY_EMAIL, null),
            fullName = prefs.getString(KEY_FULL_NAME, null),
            role = prefs.getString(KEY_ROLE, "USER"),
            authProvider = prefs.getString(KEY_PROVIDER, if (guestId != null) "GUEST" else "LOCAL") ?: "LOCAL",
            accessToken = prefs.getString(KEY_ACCESS_TOKEN, null),
            refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null),
            createdAt = prefs.getLong(KEY_CREATED_AT, System.currentTimeMillis()),
            expiresAt = expiresAt
        )
    }

    fun clearSession() {
        prefs.edit().apply {
            remove(KEY_USER_ID)
            remove(KEY_GUEST_ID)
            remove(KEY_EMAIL)
            remove(KEY_FULL_NAME)
            remove(KEY_ROLE)
            remove(KEY_PROVIDER)
            remove(KEY_ACCESS_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_CREATED_AT)
            remove(KEY_EXPIRES_AT)
            apply()
        }
    }

    fun saveSupabaseConfig(url: String, anonKey: String) {
        prefs.edit().apply {
            putString(KEY_SUPABASE_URL, url)
            putString(KEY_SUPABASE_ANON_KEY, anonKey)
            apply()
        }
    }

    fun getSupabaseUrl(): String {
        // A user-provided configuration takes precedence; otherwise use the
        // build-time values supplied from .env by the Secrets Gradle plugin.
        return prefs.getString(KEY_SUPABASE_URL, BuildConfig.SUPABASE_URL)
            ?.ifBlank { BuildConfig.SUPABASE_URL }
            ?: BuildConfig.SUPABASE_URL
    }

    fun getSupabaseAnonKey(): String {
        return prefs.getString(KEY_SUPABASE_ANON_KEY, BuildConfig.SUPABASE_ANON_KEY)
            ?.ifBlank { BuildConfig.SUPABASE_ANON_KEY }
            ?: BuildConfig.SUPABASE_ANON_KEY
    }

    // Vault Security PIN Storage
    fun hasVaultPin(): Boolean {
        return !prefs.getString("user_vault_pin_hash", null).isNullOrBlank()
    }

    fun saveVaultPin(pin: String) {
        val hash = hashPin(pin)
        prefs.edit().putString("user_vault_pin_hash", hash).apply()
    }

    fun verifyVaultPin(enteredPin: String): Boolean {
        val storedHash = prefs.getString("user_vault_pin_hash", null) ?: return false
        return hashPin(enteredPin) == storedHash
    }

    fun clearVaultPin() {
        prefs.edit().remove("user_vault_pin_hash").apply()
    }

    private fun hashPin(pin: String): String {
        val input = "trustverify_vault_salt_$pin"
        val bytes = java.security.MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
