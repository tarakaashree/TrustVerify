package com.example

import com.example.data.repository.AuthRepository
import com.example.pipeline.VerhoeffValidator
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testVerhoeffAadhaarValidation() {
        val sampleValid = VerhoeffValidator.createSampleValidAadhaar("24185632901")
        val result = VerhoeffValidator.validateAadhaar(sampleValid)
        assertTrue(result.isValid)
        assertNotNull(result.maskedNumber)

        // Invalid checksum
        val invalidChecksum = "2418 5632 9019"
        val badResult = VerhoeffValidator.validateAadhaar(invalidChecksum)
        assertFalse(badResult.isValid)

        // Number starting with 0 or 1
        val startsWithZero = "0418 5632 9010"
        val startsWithZeroResult = VerhoeffValidator.validateAadhaar(startsWithZero)
        assertFalse(startsWithZeroResult.isValid)

        // Repetitive sequence
        val repetitive = "1111 1111 1111"
        val repResult = VerhoeffValidator.validateAadhaar(repetitive)
        assertFalse(repResult.isValid)
    }

    @Test
    fun testStrictEmailValidation() {
        // Valid emails
        assertTrue(AuthRepository.isValidEmail("user@example.com"))
        assertTrue(AuthRepository.isValidEmail("tarakaashree9@gmail.com"))
        assertTrue(AuthRepository.isValidEmail("john.doe@college.edu"))

        // Invalid emails (must be strictly rejected!)
        assertFalse(AuthRepository.isValidEmail("invalid"))
        assertFalse(AuthRepository.isValidEmail("invalid@"))
        assertFalse(AuthRepository.isValidEmail("@domain.com"))
        assertFalse(AuthRepository.isValidEmail("user@domain"))
        assertFalse(AuthRepository.isValidEmail("user@.com"))
        assertFalse(AuthRepository.isValidEmail("plainaddress"))
        assertFalse(AuthRepository.isValidEmail(""))
    }
}
