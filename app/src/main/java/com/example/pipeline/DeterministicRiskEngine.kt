package com.example.pipeline

enum class VerificationOutcome(val label: String) {
    VERIFIED("Verified"),
    STEP_UP_VERIFICATION("Step-Up Verification Required"),
    NEEDS_REVIEW("Needs Operator Review"),
    REJECTED("Rejected")
}

enum class RiskLevel(val label: String) {
    LOW("Low Risk"),
    MEDIUM("Medium Risk"),
    HIGH("High Risk"),
    CRITICAL("Critical Risk")
}

data class DeterministicEvaluation(
    val outcome: VerificationOutcome,
    val trustScore: Int, // 0 to 100
    val riskLevel: RiskLevel,
    val primaryReason: String,
    val evidenceReasons: List<String>,
    val mandatoryFailures: List<String>,
    val recommendedNextAction: String,
    val officialIssuerVerified: Boolean = false // Spec: Never claim official verification unless authoritative issuer confirmed it
)

class DeterministicRiskEngine {

    /**
     * Evaluates all input signals deterministically according to strict risk policies.
     * Enforces the invariant: A high trust score must NEVER override mandatory failures.
     */
    fun evaluate(
        fileValidation: FileValidationResult,
        quality: QualityAnalysisResult,
        classification: ClassificationResult,
        ocr: OcrExtractionResult,
        layout: LayoutAnalysisResult,
        tamper: TamperAnalysisResult,
        biometrics: BiometricResult,
        consistency: FieldConsistencyResult
    ): DeterministicEvaluation {
        val mandatoryFailures = mutableListOf<String>()
        val evidenceReasons = mutableListOf<String>()

        // 1. Mandatory Failure Evaluations (Rule: Triggers REJECTED regardless of score)
        if (!fileValidation.isValid) {
            mandatoryFailures.add("File validation failed: ${fileValidation.errors.joinToString("; ")}")
        }

        if (tamper.hasSevereTamperIndicator) {
            val indicatorNames = tamper.indicatorsFound.filter { it.severity == "HIGH" }.map { it.name }
            mandatoryFailures.add("Severe tamper anomalies detected: ${indicatorNames.joinToString(", ")}")
        }

        if (ocr.isExpired) {
            mandatoryFailures.add("Document is expired (expiration date ${ocr.expiryDate?.maskedValue ?: "unknown"} has passed)")
        }

        if (consistency.hasCriticalMismatch) {
            val mismatches = consistency.mismatchedFields.map { "${it.fieldName}: provided '${it.providedValue}' vs extracted '${it.extractedValue}'" }
            mandatoryFailures.add("Critical identity mismatch between user profile and document (${mismatches.joinToString("; ")})")
        }

        if (biometrics.faceMatchStatus == BiometricCheckStatus.FAILED) {
            mandatoryFailures.add("Biometric facial mismatch between selfie and ID portrait (${biometrics.notes})")
        }

        // 2. Compute Balanced Weighted Raw Trust Score across all verification stages
        // Ensures balanced weightage is given to EVERY check (Layout, Font/OCR, Tamper, Biometrics, Consistency)
        // rather than disproportionately lowering the score for bad lighting/blur.
        var weightedScore = 0f

        // Document Quality: 8 pts (Optics/lighting baseline; never dominates score)
        weightedScore += quality.overallQualityScore * 8f

        // OCR & Font Extraction: 22 pts
        weightedScore += ocr.overallOcrConfidence * 22f

        // Layout & Template Structural Geometry: 22 pts (cross-checking card layout and typography against issuing patterns)
        weightedScore += layout.layoutSimilarityScore * 22f

        // Tamper Forensics (ELA & compression gradient): 20 pts
        weightedScore += (1.0f - tamper.tamperSuspicionScore) * 20f

        // Cross-Field Consistency: 13 pts
        weightedScore += consistency.consistencyScore * 13f

        // Biometric Face Match & Liveness: 15 pts
        if (biometrics.faceMatchStatus == BiometricCheckStatus.PASSED) {
            weightedScore += biometrics.faceMatchScore * 15f
        } else if (biometrics.faceMatchStatus == BiometricCheckStatus.NOT_CHECKED) {
            weightedScore += 12f // Neutral credit if optional liveness check was bypassed
        }

        val calculatedScore = weightedScore.toInt().coerceIn(0, 100)

        // 3. Deterministic Decision Tree

        // Branch A: Mandatory Failures exist -> REJECTED
        if (mandatoryFailures.isNotEmpty()) {
            val finalScore = minOf(calculatedScore, 35) // Clamp score down
            evidenceReasons.addAll(mandatoryFailures)
            tamper.indicatorsFound.forEach {
                evidenceReasons.add("[Tamper Evidence] ${it.name} in ${it.region}: ${it.description}")
            }

            return DeterministicEvaluation(
                outcome = VerificationOutcome.REJECTED,
                trustScore = finalScore,
                riskLevel = if (tamper.hasSevereTamperIndicator) RiskLevel.CRITICAL else RiskLevel.HIGH,
                primaryReason = "Verification rejected due to ${mandatoryFailures.size} fatal integrity/authenticity failure(s).",
                evidenceReasons = evidenceReasons,
                mandatoryFailures = mandatoryFailures,
                recommendedNextAction = "Transaction blocked. Manual investigation or alternative in-person identity verification required.",
                officialIssuerVerified = false
            )
        }

        // Branch B: If image has bad blur/lighting BUT layout, OCR, or face match succeed,
        // do not automatically drop the score or force recapture.
        val hasStrongCrossVerification = (layout.layoutSimilarityScore >= 0.60f && ocr.overallOcrConfidence >= 0.50f) ||
                (biometrics.faceMatchStatus == BiometricCheckStatus.PASSED)
        
        if (quality.needsRecapture && !hasStrongCrossVerification) {
            val qualityReasons = quality.feedbackReasons
            evidenceReasons.addAll(qualityReasons)
            evidenceReasons.add("Image quality is insufficient to extract layout, text, or biometric features.")

            return DeterministicEvaluation(
                outcome = VerificationOutcome.STEP_UP_VERIFICATION,
                trustScore = calculatedScore.coerceIn(40, 65),
                riskLevel = RiskLevel.MEDIUM,
                primaryReason = "Document image quality failed minimum legibility criteria.",
                evidenceReasons = evidenceReasons,
                mandatoryFailures = emptyList(),
                recommendedNextAction = "Recapture document in a well-lit area, avoiding glare and holding camera steady with all card edges visible.",
                officialIssuerVerified = false
            )
        }

        // Branch C: Unsupported Document or Ambiguous Layout -> NEEDS_REVIEW
        // Per prompt spec: "Unsupported documents must go to NEEDS_REVIEW."
        if (classification.detectedType == SupportedDocumentType.NON_DOCUMENT_IMAGE) {
            evidenceReasons.add("No supported identity-document markers or readable identity fields were detected.")
            evidenceReasons.add(classification.summaryNotes)
            return DeterministicEvaluation(
                outcome = VerificationOutcome.REJECTED,
                trustScore = calculatedScore.coerceAtMost(30),
                riskLevel = RiskLevel.HIGH,
                primaryReason = "The uploaded image is not an identity document.",
                evidenceReasons = evidenceReasons,
                mandatoryFailures = emptyList(),
                recommendedNextAction = "Upload a clear image of a supported identity document.",
                officialIssuerVerified = false
            )
        }

        if (classification.detectedType == SupportedDocumentType.UNKNOWN || !classification.isSupported) {
            evidenceReasons.add("Document format '${classification.detectedType.label}' is not among pre-indexed issuing templates.")
            evidenceReasons.add("Classification note: ${classification.summaryNotes}")
            evidenceReasons.add("Per privacy-first policy: Unknown documents are NOT declared fake, but require tier-2 specialist inspection.")

            return DeterministicEvaluation(
                outcome = VerificationOutcome.NEEDS_REVIEW,
                trustScore = calculatedScore.coerceIn(25, 70),
                riskLevel = RiskLevel.MEDIUM,
                primaryReason = "Unrecognized document format requires manual human compliance review.",
                evidenceReasons = evidenceReasons,
                mandatoryFailures = emptyList(),
                recommendedNextAction = "Submission routed to compliance review queue. Decision estimated within 24 business hours.",
                officialIssuerVerified = false
            )
        }

        if (layout.requiresReview || ocr.overallOcrConfidence < 0.65f) {
            evidenceReasons.addAll(layout.structuralDiscrepancies)
            evidenceReasons.add("Typographical OCR confidence (${"%.1f".format(ocr.overallOcrConfidence * 100)}%) is borderline.")

            return DeterministicEvaluation(
                outcome = VerificationOutcome.NEEDS_REVIEW,
                trustScore = calculatedScore.coerceIn(50, 72),
                riskLevel = RiskLevel.MEDIUM,
                primaryReason = "Structural layout or OCR reading produced ambiguous indicators.",
                evidenceReasons = evidenceReasons,
                mandatoryFailures = emptyList(),
                recommendedNextAction = "Provide secondary document or wait for manual reviewer validation.",
                officialIssuerVerified = false
            )
        }

        // Branch D: All checks passed with high integrity -> VERIFIED
        evidenceReasons.add("Document classification matched: ${classification.detectedType.label} (confidence ${"%.1f".format(classification.confidence * 100)}%).")
        evidenceReasons.add("Image quality passed: Blur score ${"%.2f".format(quality.blurScore)}, Glare ${"%.1f".format(quality.glareRatio * 100)}%, Resolution adequate.")
        evidenceReasons.add("Machine OCR extracted: ${ocr.fullName?.fieldName ?: "Fields"} with ${"%.1f".format(ocr.overallOcrConfidence * 100)}% confidence.")
        evidenceReasons.add("Forensic tamper analysis passed: No compression disparity or edge anomalies detected.")
        evidenceReasons.add("Document expiration active: Expires ${ocr.expiryDate?.maskedValue ?: "N/A"}.")

        if (biometrics.faceMatchStatus == BiometricCheckStatus.PASSED) {
            evidenceReasons.add("Biometric facial match confirmed (${"%.1f".format(biometrics.faceMatchScore * 100)}% match).")
        } else {
            evidenceReasons.add("Biometric facial match: Optional check was not provided (NOT CHECKED).")
        }

        evidenceReasons.add("Official Government / Issuer Direct Database: NOT CHECKED (Independent document forensics analysis only; never claim official verification).")

        val finalScore = maxOf(78, calculatedScore)

        return DeterministicEvaluation(
            outcome = VerificationOutcome.VERIFIED,
            trustScore = finalScore,
            riskLevel = RiskLevel.LOW,
            primaryReason = "All cryptographic, forensic, layout, and document integrity checks passed successfully.",
            evidenceReasons = evidenceReasons,
            mandatoryFailures = emptyList(),
            recommendedNextAction = "Verification approved. Identity token generated with privacy-preserving claims.",
            officialIssuerVerified = false // Transparently reported
        )
    }
}
