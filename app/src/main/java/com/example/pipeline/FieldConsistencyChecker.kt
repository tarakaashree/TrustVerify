package com.example.pipeline

data class FieldComparisonItem(
    val fieldName: String,
    val providedValue: String,
    val extractedValue: String,
    val isMatch: Boolean,
    val confidence: Float,
    val discrepancyNote: String? = null
)

data class FieldConsistencyResult(
    val consistencyScore: Float, // 0.0 to 1.0
    val matchedFields: List<FieldComparisonItem>,
    val mismatchedFields: List<FieldComparisonItem>,
    val unavailableFields: List<String>,
    val hasCriticalMismatch: Boolean
)

class FieldConsistencyChecker {

    fun checkConsistency(
        extractedOcr: OcrExtractionResult,
        providedFullName: String? = null,
        providedDobYear: String? = null
    ): FieldConsistencyResult {
        val matches = mutableListOf<FieldComparisonItem>()
        val mismatches = mutableListOf<FieldComparisonItem>()
        val unavailable = mutableListOf<String>()

        // 1. Full Name check
        if (!providedFullName.isNullOrBlank()) {
            val extracted = extractedOcr.fullName?.rawValue
            if (extracted != null) {
                val isNameMatch = compareNamesFuzzy(providedFullName, extracted)
                val item = FieldComparisonItem(
                    fieldName = "Full Name",
                    providedValue = providedFullName,
                    extractedValue = extractedOcr.fullName.maskedValue,
                    isMatch = isNameMatch,
                    confidence = 0.92f,
                    discrepancyNote = if (!isNameMatch) "Name on document does not match user account" else null
                )
                if (isNameMatch) matches.add(item) else mismatches.add(item)
            } else {
                unavailable.add("Full Name (not extracted from document)")
            }
        } else {
            unavailable.add("User-provided Name (not supplied)")
        }

        // 2. Date of Birth / Year check
        if (!providedDobYear.isNullOrBlank()) {
            val extractedDob = extractedOcr.dateOfBirth?.rawValue
            if (extractedDob != null) {
                val isYearMatch = extractedDob.contains(providedDobYear)
                val item = FieldComparisonItem(
                    fieldName = "Birth Year",
                    providedValue = providedDobYear,
                    extractedValue = extractedDob,
                    isMatch = isYearMatch,
                    confidence = 0.88f,
                    discrepancyNote = if (!isYearMatch) "Extracted birth year differs from provided year" else null
                )
                if (isYearMatch) matches.add(item) else mismatches.add(item)
            } else {
                unavailable.add("Date of Birth (not extracted from document)")
            }
        }

        // 3. Document Expiry Status
        if (extractedOcr.expiryDate != null) {
            val isNotExpired = !extractedOcr.isExpired
            val item = FieldComparisonItem(
                fieldName = "Document Expiry Validity",
                providedValue = "Must be active",
                extractedValue = extractedOcr.expiryDate.maskedValue,
                isMatch = isNotExpired,
                confidence = 0.95f,
                discrepancyNote = if (!isNotExpired) "Document expired before verification date" else null
            )
            if (isNotExpired) matches.add(item) else mismatches.add(item)
        } else {
            unavailable.add("Document Expiration Date (not detected)")
        }

        val totalEvaluated = matches.size + mismatches.size
        val score = if (totalEvaluated > 0) {
            (matches.size.toFloat() / totalEvaluated.toFloat())
        } else 0.85f // Neutral if no user inputs to cross-check

        val hasCriticalMismatch = mismatches.any { it.fieldName == "Full Name" || it.fieldName == "Document Expiry Validity" }

        return FieldConsistencyResult(
            consistencyScore = score,
            matchedFields = matches,
            mismatchedFields = mismatches,
            unavailableFields = unavailable,
            hasCriticalMismatch = hasCriticalMismatch
        )
    }

    private fun compareNamesFuzzy(name1: String, name2: String): Boolean {
        val n1 = name1.trim().lowercase().replace(Regex("[^a-z0-9 ]"), "")
        val n2 = name2.trim().lowercase().replace(Regex("[^a-z0-9 ]"), "")

        if (n1 == n2) return true

        val tokens1 = n1.split(" ").filter { it.isNotBlank() }
        val tokens2 = n2.split(" ").filter { it.isNotBlank() }

        // If at least last name and first initial match
        val intersection = tokens1.intersect(tokens2.toSet())
        return intersection.size >= minOf(tokens1.size, tokens2.size) || (tokens1.lastOrNull() == tokens2.lastOrNull())
    }
}
