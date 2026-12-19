package com.example

import com.example.data.repository.SessionData
import org.junit.Assert.*
import org.junit.Test

class UserSessionTest {

    @Test
    fun testSessionExpirationDetection() {
        val now = 1700000000000L
        val sevenDays = 7L * 24 * 60 * 60 * 1000

        val validSession = SessionData(
            userId = null,
            guestId = "guest_123",
            email = null,
            fullName = "Guest User",
            role = "GUEST",
            authProvider = "GUEST",
            accessToken = null,
            refreshToken = null,
            createdAt = now,
            expiresAt = now + sevenDays
        )

        assertFalse(now > validSession.expiresAt)

        val expiredSession = validSession.copy(
            expiresAt = now - 1000
        )
        assertTrue(now > expiredSession.expiresAt)
    }

    @Test
    fun testRegisteredUserSessionDuration() {
        val now = System.currentTimeMillis()
        val thirtyDays = 30L * 24 * 60 * 60 * 1000

        val userSession = SessionData(
            userId = "user_456",
            guestId = null,
            email = "alex@example.com",
            fullName = "Alex Chen",
            role = "USER",
            authProvider = "SUPABASE",
            accessToken = "eyJhbGciOiJIUzI1NiIsIn...",
            refreshToken = "refresh_token_xyz",
            createdAt = now,
            expiresAt = now + thirtyDays
        )

        assertEquals("user_456", userSession.userId)
        assertNull(userSession.guestId)
        assertEquals("SUPABASE", userSession.authProvider)
        assertEquals(30 * 24 * 60 * 60 * 1000L, userSession.expiresAt - userSession.createdAt)
    }
}
