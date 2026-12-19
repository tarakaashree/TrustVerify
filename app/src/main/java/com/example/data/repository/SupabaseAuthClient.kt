package com.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseAuthResponse(
    val success: Boolean,
    val userId: String?,
    val email: String?,
    val accessToken: String?,
    val refreshToken: String?,
    val errorMessage: String? = null
)

class SupabaseAuthClient(
    private val sessionManager: UserSessionManager
) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun signUp(email: String, password: String, fullName: String): SupabaseAuthResponse = withContext(Dispatchers.IO) {
        val baseUrl = sessionManager.getSupabaseUrl().trimEnd('/')
        val anonKey = sessionManager.getSupabaseAnonKey()

        // If no remote Supabase URL is specified, skip network call gracefully
        if (anonKey.isBlank() || baseUrl.contains("xyzcompany.supabase.co")) {
            return@withContext SupabaseAuthResponse(
                success = false,
                userId = null,
                email = email,
                accessToken = null,
                refreshToken = null,
                errorMessage = "SUPABASE_OFFLINE"
            )
        }

        try {
            val endpoint = "$baseUrl/auth/v1/signup"
            val payload = JSONObject().apply {
                put("email", email)
                put("password", password)
                put("data", JSONObject().put("full_name", fullName))
            }

            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                val errorMsg = try {
                    JSONObject(body).optString("error_description", JSONObject(body).optString("msg", "Sign up failed"))
                } catch (e: Exception) {
                    "Supabase Auth error (${response.code})"
                }
                return@withContext SupabaseAuthResponse(false, null, email, null, null, errorMsg)
            }

            val json = JSONObject(body)
            val userObj = json.optJSONObject("user")
            val userId = userObj?.optString("id") ?: json.optString("id")
            val token = if (json.has("access_token")) json.getString("access_token") else null
            val refreshToken = if (json.has("refresh_token")) json.getString("refresh_token") else null

            SupabaseAuthResponse(
                success = true,
                userId = userId,
                email = email,
                accessToken = token,
                refreshToken = refreshToken
            )
        } catch (e: Exception) {
            SupabaseAuthResponse(false, null, email, null, null, e.message ?: "Network error")
        }
    }

    suspend fun signIn(email: String, password: String): SupabaseAuthResponse = withContext(Dispatchers.IO) {
        val baseUrl = sessionManager.getSupabaseUrl().trimEnd('/')
        val anonKey = sessionManager.getSupabaseAnonKey()

        if (anonKey.isBlank() || baseUrl.contains("xyzcompany.supabase.co")) {
            return@withContext SupabaseAuthResponse(
                success = false,
                userId = null,
                email = email,
                accessToken = null,
                refreshToken = null,
                errorMessage = "SUPABASE_OFFLINE"
            )
        }

        try {
            val endpoint = "$baseUrl/auth/v1/token?grant_type=password"
            val payload = JSONObject().apply {
                put("email", email)
                put("password", password)
            }

            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                val errorMsg = try {
                    JSONObject(body).optString("error_description", JSONObject(body).optString("msg", "Invalid login credentials"))
                } catch (e: Exception) {
                    "Supabase Login error (${response.code})"
                }
                return@withContext SupabaseAuthResponse(false, null, email, null, null, errorMsg)
            }

            val json = JSONObject(body)
            val userObj = json.optJSONObject("user")
            val userId = userObj?.optString("id") ?: json.optString("id")
            val token = if (json.has("access_token")) json.getString("access_token") else null
            val refreshToken = if (json.has("refresh_token")) json.getString("refresh_token") else null

            SupabaseAuthResponse(
                success = true,
                userId = userId,
                email = email,
                accessToken = token,
                refreshToken = refreshToken
            )
        } catch (e: Exception) {
            SupabaseAuthResponse(false, null, email, null, null, e.message ?: "Network error")
        }
    }

    suspend fun sendEmailOtp(email: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val baseUrl = sessionManager.getSupabaseUrl().trimEnd('/')
        val anonKey = sessionManager.getSupabaseAnonKey()

        if (anonKey.isBlank() || baseUrl.contains("xyzcompany.supabase.co")) {
            return@withContext Result.success(false) // Local simulator mode
        }

        try {
            val endpoint = "$baseUrl/auth/v1/otp"
            val payload = JSONObject().apply {
                put("email", email)
                put("create_user", true)
            }
            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                val body = response.body?.string() ?: ""
                val msg = try { JSONObject(body).optString("msg", "Failed to send email OTP") } catch (e: Exception) { "Failed" }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resendSignupOtp(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = sessionManager.getSupabaseUrl().trimEnd('/')
        val anonKey = sessionManager.getSupabaseAnonKey()
        if (anonKey.isBlank() || baseUrl.contains("xyzcompany.supabase.co")) {
            return@withContext Result.failure(IllegalStateException("Email authentication is not configured."))
        }

        try {
            val payload = JSONObject().apply {
                put("type", "signup")
                put("email", email)
            }
            val request = Request.Builder()
                .url("$baseUrl/auth/v1/resend")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) Result.success(Unit)
                else {
                    val body = response.body?.string() ?: ""
                    val message = try { JSONObject(body).optString("msg", "Could not resend verification code") }
                    catch (_: Exception) { "Could not resend verification code" }
                    Result.failure(IllegalStateException(message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyEmailOtp(email: String, token: String): SupabaseAuthResponse = withContext(Dispatchers.IO) {
        val baseUrl = sessionManager.getSupabaseUrl().trimEnd('/')
        val anonKey = sessionManager.getSupabaseAnonKey()

        if (anonKey.isBlank() || baseUrl.contains("xyzcompany.supabase.co")) {
            return@withContext SupabaseAuthResponse(false, null, email, null, null, "SUPABASE_OFFLINE")
        }

        try {
            val endpoint = "$baseUrl/auth/v1/verify"
            val payload = JSONObject().apply {
                put("type", "email")
                put("email", email)
                put("token", token)
            }
            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                val errorMsg = try { JSONObject(body).optString("error_description", "Invalid verification token") } catch (e: Exception) { "Invalid code" }
                return@withContext SupabaseAuthResponse(false, null, email, null, null, errorMsg)
            }

            val json = JSONObject(body)
            val userObj = json.optJSONObject("user")
            val userId = userObj?.optString("id") ?: json.optString("id")
            val accessToken = if (json.has("access_token")) json.getString("access_token") else null
            val refreshToken = if (json.has("refresh_token")) json.getString("refresh_token") else null

            SupabaseAuthResponse(true, userId, email, accessToken, refreshToken)
        } catch (e: Exception) {
            SupabaseAuthResponse(false, null, email, null, null, e.message ?: "Network error")
        }
    }

    suspend fun recoverPassword(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = sessionManager.getSupabaseUrl().trimEnd('/')
        val anonKey = sessionManager.getSupabaseAnonKey()

        if (anonKey.isBlank() || baseUrl.contains("xyzcompany.supabase.co")) {
            return@withContext Result.success(Unit) // Offline fallback success
        }

        try {
            val endpoint = "$baseUrl/auth/v1/recover"
            val payload = JSONObject().apply { put("email", email) }
            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Supabase recovery failed (${response.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
