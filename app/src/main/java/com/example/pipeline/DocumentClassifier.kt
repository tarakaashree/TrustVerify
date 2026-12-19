package com.example.pipeline

import android.graphics.Bitmap

enum class SupportedDocumentType(val label: String, val standardAspectRatio: Float) {
    AADHAAR_CARD("Aadhaar Card", 1.586f),
    DRIVERS_LICENSE("Driving Licence", 1.586f),
    PAN_CARD("PAN Card", 1.586f),
    PASSPORT("Passport Booklet", 1.42f),
    // Backward compatibility aliases if any references exist
    NATIONAL_ID("National Identity Card", 1.586f),
    RESIDENCE_PERMIT("Permanent Residence Permit", 1.586f),
    STUDENT_ID("Student / University ID", 1.586f),
    NON_DOCUMENT_IMAGE("Non-Document / Random Picture", 1.0f),
    UNKNOWN("Unsupported / Unknown Document", 1.0f)
}

data class ClassificationResult(
    val detectedType: SupportedDocumentType,
    val confidence: Float,
    val detectedVersion: String,
    val matchedMarkers: List<String>,
    val isSupported: Boolean,
    val summaryNotes: String
)

class DocumentClassifier {

    fun classify(
        bitmap: Bitmap,
        rawExtractedText: String = ""
    ): ClassificationResult {
        val width = bitmap.width.toFloat()
        val height = bitmap.height.toFloat()
        val aspectRatio = if (height > 0) width / height else 1.0f

        val upperText = rawExtractedText.uppercase()
        val matchedMarkers = mutableListOf<String>()

        var aadhaarScore = 0f
        var driverLicenseScore = 0f
        var panCardScore = 0f
        var passportScore = 0f

        // 1. Aadhaar Card Detection (UIDAI / Government of India / 12 digits + Verhoeff)
        val digitMatches = Regex("\\b\\d{4}\\s?\\d{4}\\s?\\d{4}\\b").findAll(rawExtractedText).map { it.value.filter { c -> c.isDigit() } }.toList()
        var hasValidVerhoeffAadhaar = false
        for (digits in digitMatches) {
            if (digits.length == 12 && VerhoeffValidator.validateVerhoeff(digits)) {
                hasValidVerhoeffAadhaar = true
                break
            }
        }

        if (upperText.contains("AADHAAR") || upperText.contains("UIDAI") || upperText.contains("UNIQUE IDENTIFICATION") ||
            (upperText.contains("GOVERNMENT OF INDIA") && !upperText.contains("INCOME TAX") && !upperText.contains("PASSPORT")) ||
            upperText.contains("MERA AADHAAR") || upperText.contains("BHARAT SARKAR") || upperText.contains("ENROLMENT NO") ||
            digitMatches.isNotEmpty()
        ) {
            aadhaarScore += 0.70f
            matchedMarkers.add("UIDAI / Government of India Aadhaar identity markers detected")
            if (hasValidVerhoeffAadhaar) {
                aadhaarScore += 0.25f
                matchedMarkers.add("12-digit Aadhaar UID verified with mathematical Verhoeff checksum")
            } else if (digitMatches.isNotEmpty()) {
                aadhaarScore += 0.10f
                matchedMarkers.add("12-digit sequence recognized")
            }
        }

        // 2. Driving Licence Detection
        if (upperText.contains("DRIVER") || upperText.contains("DRIVING") || upperText.contains("LICENCE") ||
            upperText.contains("LICENSE") || upperText.contains("MOTOR VEHICLE") || upperText.contains("DL NO") ||
            upperText.contains("CLASS D") || upperText.contains("TRANSPORT") || upperText.contains("SARATHI")
        ) {
            driverLicenseScore += 0.70f
            matchedMarkers.add("Driving licensing authority markers found")
        }

        // 3. PAN Card Detection (Income Tax Department / Permanent Account Number / [A-Z]{5}[0-9]{4}[A-Z])
        val panRegex = Regex("\\b[A-Z]{5}[0-9]{4}[A-Z]\\b")
        val hasPanNumber = panRegex.containsMatchIn(upperText)
        if (upperText.contains("INCOME TAX") || upperText.contains("PERMANENT ACCOUNT") ||
            upperText.contains("PAN CARD") || upperText.contains("GOVT. OF INDIA") && upperText.contains("TAX") ||
            upperText.contains("AYAKAR") || upperText.contains("UTIITSL") || upperText.contains("NSDL") || hasPanNumber
        ) {
            panCardScore += 0.75f
            matchedMarkers.add("Income Tax Department / Permanent Account Number (PAN) markers detected")
            if (hasPanNumber) {
                panCardScore += 0.20f
                matchedMarkers.add("10-character alphanumeric PAN format [AAAAA9999A] verified")
            }
        }

        // 4. Passport Detection
        if (upperText.contains("PASSPORT") || upperText.contains("P<") || upperText.contains("TRAVEL DOCUMENT") ||
            upperText.contains("MINISTRY OF EXTERNAL AFFAIRS") || upperText.contains("REPUBLIC OF INDIA PASSPORT") ||
            upperText.contains("INDIAN PASSPORT")
        ) {
            passportScore += 0.80f
            matchedMarkers.add("Passport MRZ or booklet text detected")
        }

        // Geometric aspect ratio scoring
        val isId1Ratio = aspectRatio in 1.40f..1.75f || (1f / aspectRatio) in 1.40f..1.75f
        if (isId1Ratio) {
            aadhaarScore += 0.15f
            driverLicenseScore += 0.20f
            panCardScore += 0.20f
            matchedMarkers.add("ISO/IEC 7810 ID-1 standard form factor (~1.58:1)")
        }

        val scores = listOf(
            SupportedDocumentType.AADHAAR_CARD to aadhaarScore,
            SupportedDocumentType.DRIVERS_LICENSE to driverLicenseScore,
            SupportedDocumentType.PAN_CARD to panCardScore,
            SupportedDocumentType.PASSPORT to passportScore
        )

        val bestMatch = scores.maxByOrNull { it.second }

        return if (bestMatch != null && bestMatch.second >= 0.40f) {
            ClassificationResult(
                detectedType = bestMatch.first,
                confidence = bestMatch.second.coerceIn(0.50f, 0.98f),
                detectedVersion = "Standard Authenticated Format",
                matchedMarkers = matchedMarkers,
                isSupported = true,
                summaryNotes = "Document classified as ${bestMatch.first.label} based on visual geometry and recognized issuing markers."
            )
        } else if (rawExtractedText.isBlank() || matchedMarkers.isEmpty()) {
            ClassificationResult(
                detectedType = SupportedDocumentType.NON_DOCUMENT_IMAGE,
                confidence = 0.90f,
                detectedVersion = "Non-Document Image",
                matchedMarkers = listOf("No textual identity credentials detected", "Image lacks official identification structure"),
                isSupported = false,
                summaryNotes = "Image appears to be an arbitrary picture (photo/artwork/object) rather than an official identity credential."
            )
        } else {
            ClassificationResult(
                detectedType = SupportedDocumentType.UNKNOWN,
                confidence = 0.30f,
                detectedVersion = "Unspecified / Non-standard layout",
                matchedMarkers = matchedMarkers.ifEmpty { listOf("No recognized credential authority markers matched") },
                isSupported = false,
                summaryNotes = "Unrecognized document format or non-standard credential. Document is not automatically declared fraudulent, but requires human operator review."
            )
        }
    }
}
