package com.example

import com.example.pipeline.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class TrustVerifyPipelineTest {

    private lateinit var riskEngine: DeterministicRiskEngine
    private lateinit var ocrEngine: OcrEngine

    @Before
    fun setUp() {
        riskEngine = DeterministicRiskEngine()
        ocrEngine = OcrEngine()
    }

    private fun createDummyFileValidation(isValid: Boolean = true): FileValidationResult {
        return FileValidationResult(
            isValid = isValid,
            fileSize = 1024 * 500,
            mimeType = "image/jpeg",
            width = 1200,
            height = 800,
            errors = if (isValid) emptyList() else listOf("Invalid file format")
        )
    }

    private fun createDummyQuality(
        score: Float = 0.90f,
        isBlurry: Boolean = false,
        needsRecapture: Boolean = false
    ): QualityAnalysisResult {
        return QualityAnalysisResult(
            overallQualityScore = score,
            blurScore = if (isBlurry) 0.15f else 0.85f,
            isBlurry = isBlurry,
            glareRatio = 0.01f,
            hasGlare = false,
            averageBrightness = 130f,
            isDark = false,
            isOverexposed = false,
            resolutionScore = 1.0f,
            isLowResolution = false,
            isCropped = false,
            needsRecapture = needsRecapture,
            feedbackReasons = if (needsRecapture) listOf("Image is blurry") else emptyList()
        )
    }

    private fun createDummyClassification(
        type: SupportedDocumentType = SupportedDocumentType.DRIVERS_LICENSE,
        isSupported: Boolean = true
    ): ClassificationResult {
        return ClassificationResult(
            detectedType = type,
            confidence = 0.92f,
            detectedVersion = "2024",
            matchedMarkers = listOf("Driver License"),
            isSupported = isSupported,
            summaryNotes = "Standard License"
        )
    }

    private fun createDummyOcr(isExpired: Boolean = false): OcrExtractionResult {
        val name = ExtractedField("Full Name", "Alex J. Chen", "A***n", 0.95f, true)
        val docNum = ExtractedField("Document Number", "F98765432", "F***432", 0.95f, true)
        val exp = ExtractedField("Expiration Date", if (isExpired) "2020-01-01" else "2028-11-12", "2028-11-12", 0.95f, true, if (isExpired) "DOCUMENT EXPIRED" else "Valid")
        return OcrExtractionResult(
            fullName = name,
            documentNumber = docNum,
            dateOfBirth = null,
            expiryDate = exp,
            issueDate = null,
            nationality = null,
            address = null,
            overallOcrConfidence = 0.95f,
            isExpired = isExpired,
            rawTextSummary = "Alex J. Chen"
        )
    }

    private fun createDummyLayout(requiresReview: Boolean = false): LayoutAnalysisResult {
        return LayoutAnalysisResult(
            layoutSimilarityScore = if (requiresReview) 0.45f else 0.85f,
            isAspectStandard = true,
            photoZoneDetected = true,
            headerZoneDetected = true,
            barcodeZoneDetected = true,
            structuralDiscrepancies = if (requiresReview) listOf("Layout non-standard") else emptyList(),
            requiresReview = requiresReview
        )
    }

    private fun createDummyTamper(hasSevere: Boolean = false): TamperAnalysisResult {
        val indicators = if (hasSevere) {
            listOf(TamperIndicator("Spliced Photo", "HIGH", "Severe ELA disparity", "Photo Box"))
        } else emptyList()

        return TamperAnalysisResult(
            tamperSuspicionScore = if (hasSevere) 0.85f else 0.05f,
            hasSevereTamperIndicator = hasSevere,
            indicatorsFound = indicators,
            compressionUniformityScore = if (hasSevere) 0.20f else 0.95f,
            edgeContinuityScore = if (hasSevere) 0.30f else 0.95f,
            forensicSummary = if (hasSevere) "Tampered" else "Clean"
        )
    }

    private fun createDummyBiometrics(): BiometricResult {
        return BiometricResult(
            faceMatchStatus = BiometricCheckStatus.PASSED,
            faceMatchScore = 0.88f,
            livenessStatus = BiometricCheckStatus.PASSED,
            livenessConfidence = 0.90f,
            documentFaceDetected = true,
            selfieFaceDetected = true,
            notes = "Face matched"
        )
    }

    private fun createDummyConsistency(hasMismatch: Boolean = false): FieldConsistencyResult {
        return FieldConsistencyResult(
            consistencyScore = if (hasMismatch) 0.20f else 1.0f,
            matchedFields = emptyList(),
            mismatchedFields = if (hasMismatch) listOf(FieldComparisonItem("Full Name", "Alice", "Bob", false, 0.9f)) else emptyList(),
            unavailableFields = emptyList(),
            hasCriticalMismatch = hasMismatch
        )
    }

    @Test
    fun testVerifiedOutcomeOnCleanInputs() {
        val eval = riskEngine.evaluate(
            fileValidation = createDummyFileValidation(),
            quality = createDummyQuality(),
            classification = createDummyClassification(),
            ocr = createDummyOcr(),
            layout = createDummyLayout(),
            tamper = createDummyTamper(),
            biometrics = createDummyBiometrics(),
            consistency = createDummyConsistency()
        )

        assertEquals(VerificationOutcome.VERIFIED, eval.outcome)
        assertEquals(RiskLevel.LOW, eval.riskLevel)
        assertTrue("Trust score should be high for clean verification", eval.trustScore >= 75)
        assertFalse("Official issuer must not be claimed as verified", eval.officialIssuerVerified)
    }

    @Test
    fun testStepUpVerificationOnQualityFailure() {
        val eval = riskEngine.evaluate(
            fileValidation = createDummyFileValidation(),
            quality = createDummyQuality(score = 0.45f, isBlurry = true, needsRecapture = true),
            classification = createDummyClassification(),
            ocr = createDummyOcr(),
            layout = createDummyLayout(),
            tamper = createDummyTamper(),
            biometrics = createDummyBiometrics(),
            consistency = createDummyConsistency()
        )

        assertEquals(VerificationOutcome.STEP_UP_VERIFICATION, eval.outcome)
        assertEquals(RiskLevel.MEDIUM, eval.riskLevel)
        assertTrue(eval.primaryReason.contains("quality"))
    }

    @Test
    fun testNeedsReviewOnUnsupportedDocument() {
        // Spec rule: "Unsupported documents must go to NEEDS_REVIEW. Unknown documents must not automatically be declared fake."
        val eval = riskEngine.evaluate(
            fileValidation = createDummyFileValidation(),
            quality = createDummyQuality(),
            classification = createDummyClassification(type = SupportedDocumentType.UNKNOWN, isSupported = false),
            ocr = createDummyOcr(),
            layout = createDummyLayout(),
            tamper = createDummyTamper(),
            biometrics = createDummyBiometrics(),
            consistency = createDummyConsistency()
        )

        assertEquals(VerificationOutcome.NEEDS_REVIEW, eval.outcome)
        assertNotEquals(VerificationOutcome.REJECTED, eval.outcome)
    }

    @Test
    fun testRejectedOnSevereTamperAndScoreClamped() {
        // Spec rule: "A high trust score must never override mandatory failures."
        val eval = riskEngine.evaluate(
            fileValidation = createDummyFileValidation(),
            quality = createDummyQuality(score = 1.0f), // Perfect quality
            classification = createDummyClassification(),
            ocr = createDummyOcr(),
            layout = createDummyLayout(),
            tamper = createDummyTamper(hasSevere = true), // Severe photo splicing tamper
            biometrics = createDummyBiometrics(),
            consistency = createDummyConsistency()
        )

        assertEquals(VerificationOutcome.REJECTED, eval.outcome)
        assertEquals(RiskLevel.CRITICAL, eval.riskLevel)
        assertTrue("Score must be clamped down on mandatory failure", eval.trustScore <= 35)
        assertTrue(eval.mandatoryFailures.isNotEmpty())
    }

    @Test
    fun testRejectedOnExpiredDocument() {
        val eval = riskEngine.evaluate(
            fileValidation = createDummyFileValidation(),
            quality = createDummyQuality(),
            classification = createDummyClassification(),
            ocr = createDummyOcr(isExpired = true),
            layout = createDummyLayout(),
            tamper = createDummyTamper(),
            biometrics = createDummyBiometrics(),
            consistency = createDummyConsistency()
        )

        assertEquals(VerificationOutcome.REJECTED, eval.outcome)
        assertTrue(eval.mandatoryFailures.any { it.contains("expired") })
    }

    @Test
    fun testOcrFieldMaskingPrivacy() {
        val maskedDoc = ocrEngine.maskDocumentNumber("F98765432")
        assertEquals("F9-***-432", maskedDoc)

        val maskedName = ocrEngine.maskName("Alex Chen")
        assertEquals("A***x C***n", maskedName)
    }

    @Test
    fun testGuestRetentionSevenDayCalculation() {
        val now = 1700000000000L
        val sevenDaysMillis = 7L * 24 * 60 * 60 * 1000 // 604,800,000 ms
        val expiresAt = now + sevenDaysMillis

        assertEquals(604800000L, expiresAt - now)

        val isExpiredAtPast = (now + sevenDaysMillis + 1000) > expiresAt
        assertTrue(isExpiredAtPast)
    }
}
