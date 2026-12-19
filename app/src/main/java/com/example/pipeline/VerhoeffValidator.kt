package com.example.pipeline

/**
 * Official Verhoeff Algorithm Implementation.
 * Used by UIDAI (Unique Identification Authority of India) for validating 12-digit Aadhaar numbers.
 * The Verhoeff algorithm uses dihedral group D5 multiplication and permutation tables
 * to detect all single-digit errors and all adjacent transposition errors.
 */
object VerhoeffValidator {

    // The multiplication table for the dihedral group D5
    private val d = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9),
        intArrayOf(1, 2, 3, 4, 0, 6, 7, 8, 9, 5),
        intArrayOf(2, 3, 4, 0, 1, 7, 8, 9, 5, 6),
        intArrayOf(3, 4, 0, 1, 2, 8, 9, 5, 6, 7),
        intArrayOf(4, 0, 1, 2, 3, 9, 5, 6, 7, 8),
        intArrayOf(5, 9, 8, 7, 6, 0, 4, 3, 2, 1),
        intArrayOf(6, 5, 9, 8, 7, 1, 0, 4, 3, 2),
        intArrayOf(7, 6, 5, 9, 8, 2, 1, 0, 4, 3),
        intArrayOf(8, 7, 6, 5, 9, 3, 2, 1, 0, 4),
        intArrayOf(9, 8, 7, 6, 5, 4, 3, 2, 1, 0)
    )

    // The permutation table
    private val p = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9),
        intArrayOf(1, 5, 7, 6, 2, 8, 3, 0, 9, 4),
        intArrayOf(5, 8, 0, 3, 7, 9, 6, 1, 4, 2),
        intArrayOf(8, 9, 1, 6, 0, 4, 3, 5, 2, 7),
        intArrayOf(9, 4, 5, 3, 1, 2, 6, 8, 7, 0),
        intArrayOf(4, 2, 8, 6, 5, 7, 3, 9, 0, 1),
        intArrayOf(2, 7, 9, 3, 8, 0, 6, 4, 1, 5),
        intArrayOf(7, 0, 4, 6, 9, 1, 3, 2, 5, 8)
    )

    // The inverse table
    private val inv = intArrayOf(0, 4, 3, 2, 1, 5, 6, 7, 8, 9)

    /**
     * Validates whether a number string satisfies the Verhoeff checksum.
     */
    fun validateVerhoeff(num: String): Boolean {
        val cleanDigits = num.filter { it.isDigit() }
        if (cleanDigits.isEmpty()) return false

        var c = 0
        val len = cleanDigits.length
        for (i in 0 until len) {
            val digit = cleanDigits[len - 1 - i].digitToInt()
            val permuted = p[i % 8][digit]
            c = d[c][permuted]
        }
        return c == 0
    }

    /**
     * Calculates the Verhoeff check digit for an 11-digit base to produce a 12-digit number.
     */
    fun generateVerhoeffCheckDigit(baseNum: String): Int {
        val cleanDigits = baseNum.filter { it.isDigit() }
        var c = 0
        val len = cleanDigits.length
        for (i in 0 until len) {
            val digit = cleanDigits[len - 1 - i].digitToInt()
            val permuted = p[(i + 1) % 8][digit]
            c = d[c][permuted]
        }
        return inv[c]
    }

    /**
     * Comprehensive validation of an Aadhaar 12-digit number:
     * 1. Must contain exactly 12 digits.
     * 2. Cannot start with 0 or 1 (UIDAI rule).
     * 3. Cannot be all identical digits (e.g. 1111 1111 1111).
     * 4. Must pass Verhoeff checksum test.
     */
    fun validateAadhaar(aadhaarInput: String): AadhaarValidationResult {
        val digitsOnly = aadhaarInput.filter { it.isDigit() }

        if (digitsOnly.length != 12) {
            return AadhaarValidationResult(
                isValid = false,
                reason = "Aadhaar must contain exactly 12 digits (found ${digitsOnly.length})"
            )
        }

        val firstDigit = digitsOnly[0].digitToInt()
        if (firstDigit == 0 || firstDigit == 1) {
            return AadhaarValidationResult(
                isValid = false,
                reason = "Aadhaar numbers issued by UIDAI never start with 0 or 1"
            )
        }

        // Check for trivial repetitive dummy numbers like 999999999999
        if (digitsOnly.toSet().size <= 2) {
            return AadhaarValidationResult(
                isValid = false,
                reason = "Aadhaar number appears to be a trivial repeated sequence"
            )
        }

        val checksumValid = validateVerhoeff(digitsOnly)
        if (!checksumValid) {
            return AadhaarValidationResult(
                isValid = false,
                reason = "Verhoeff checksum failed. The 12-digit number is not a mathematically valid UIDAI Aadhaar number."
            )
        }

        val formatted = "${digitsOnly.substring(0, 4)} ${digitsOnly.substring(4, 8)} ${digitsOnly.substring(8, 12)}"
        val masked = "XXXX XXXX ${digitsOnly.substring(8, 12)}"

        return AadhaarValidationResult(
            isValid = true,
            formattedNumber = formatted,
            maskedNumber = masked,
            reason = "Valid 12-digit Aadhaar UID (Verhoeff checksum passed)"
        )
    }

    /**
     * Generates a sample valid Aadhaar number for testing purposes.
     */
    fun createSampleValidAadhaar(basePrefix: String = "24185632901"): String {
        val checkDigit = generateVerhoeffCheckDigit(basePrefix)
        val full = "$basePrefix$checkDigit"
        return "${full.substring(0, 4)} ${full.substring(4, 8)} ${full.substring(8, 12)}"
    }
}

data class AadhaarValidationResult(
    val isValid: Boolean,
    val formattedNumber: String? = null,
    val maskedNumber: String? = null,
    val reason: String
)
