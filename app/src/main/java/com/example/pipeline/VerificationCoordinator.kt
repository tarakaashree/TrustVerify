package com.example.pipeline

import android.content.Context
import android.graphics.Bitmap
import com.example.data.local.AppDatabase
import com.example.data.model.AuditEventEntity
import com.example.data.model.DocumentEntity
import com.example.data.model.VerificationSessionEntity
import com.example.data.model.VerificationSignalEntity
import com.example.data.repository.DocumentStorageManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class PipelineStage(val title: String, val stepNumber: Int) {
    INITIALIZING("Initializing Verification Session", 0),
    FILE_VALIDATION("Validating File Structure & Headers", 1),
    QUALITY_ANALYSIS("Computer Vision Quality & Blur Inspection", 2),
    CLASSIFICATION("Document Classification & Issuing Authority", 3),
    OCR_EXTRACTION("Machine OCR & Field Extraction", 4),
    LAYOUT_ANALYSIS("ISO Template Structural Geometry", 5),
    TAMPER_FORENSICS("Forensic ELA & Compression Analysis", 6),
    BIOMETRICS_CHECK("Facial Biometrics & Liveness Verification", 7),
    CONSISTENCY_CHECK("Cross-Field Consistency Verification", 8),
    RISK_ENGINE("Deterministic Risk Engine Evaluation", 9),
    AI_ORCHESTRATION("Agentic AI Constrained Orchestration", 10),
    COMPLETED("Pipeline Evaluation Finalized", 11)
}

data class PipelineProgress(
    val currentStage: PipelineStage,
    val progressFraction: Float, // 0.0 to 1.0
    val statusMessage: String,
    val isRunning: Boolean,
    val error: String? = null
)

data class FullVerificationResult(
    val sessionId: String,
    val outcome: VerificationOutcome,
    val trustScore: Int,
    val riskLevel: RiskLevel,
    val documentType: SupportedDocumentType,
    val fileValidation: FileValidationResult,
    val quality: QualityAnalysisResult,
    val classification: ClassificationResult,
    val ocr: OcrExtractionResult,
    val layout: LayoutAnalysisResult,
    val tamper: TamperAnalysisResult,
    val biometrics: BiometricResult,
    val consistency: FieldConsistencyResult,
    val deterministicEval: DeterministicEvaluation,
    val agenticExplanation: AgenticExplanation,
    val documentBitmap: Bitmap,
    val selfieBitmap: Bitmap?,
    val isSample: Boolean
)

class VerificationCoordinator(
    private val context: Context,
    private val database: AppDatabase,
    private val storageManager: DocumentStorageManager
) {

    private val fileValidator = FileValidator()
    private val qualityAnalyzer = QualityAnalyzer()
    private val documentClassifier = DocumentClassifier()
    private val ocrEngine = OcrEngine()
    private val layoutAnalyzer = LayoutAnalyzer()
    private val tamperAnalyzer = TamperAnalyzer()
    private val faceBiometrics = FaceBiometrics()
    private val consistencyChecker = FieldConsistencyChecker()
    private val riskEngine = DeterministicRiskEngine()
    private val geminiOrchestrator = GeminiOrchestrator()

    private val _progress = MutableStateFlow(
        PipelineProgress(
            currentStage = PipelineStage.INITIALIZING,
            progressFraction = 0f,
            statusMessage = "Ready to start",
            isRunning = false
        )
    )
    val progress: StateFlow<PipelineProgress> = _progress.asStateFlow()

    suspend fun executeVerification(
        file: File,
        bitmap: Bitmap,
        selfieBitmap: Bitmap? = null,
        userFullName: String? = null,
        userDobYear: String? = null,
        userId: String? = null,
        guestId: String? = null,
        isSampleDoc: Boolean = false,
        isKnownAltered: Boolean = false,
        preloadedText: List<String> = emptyList()
    ): FullVerificationResult = withContext(Dispatchers.IO) {
        val sessionId = UUID.randomUUID().toString()

        try {
            updateProgress(PipelineStage.FILE_VALIDATION, 0.10f, "Verifying file integrity and MIME signature...")
            val fileValidation = fileValidator.validateFile(file)

            updateProgress(PipelineStage.QUALITY_ANALYSIS, 0.20f, "Analyzing blur, specular glare, and lighting...")
            val qualityResult = qualityAnalyzer.analyzeBitmap(bitmap)

            // OCR must run before classification. Previously classification received only
            // sample text, so every real upload appeared to be a non-document image.
            updateProgress(PipelineStage.OCR_EXTRACTION, 0.35f, "Running on-device OCR field extraction...")
            val detectedRealText = extractRealOcrText(bitmap)
            val ocrTextLines = when {
                detectedRealText.isNotEmpty() -> detectedRealText
                preloadedText.isNotEmpty() -> preloadedText
                else -> emptyList()
            }

            updateProgress(PipelineStage.CLASSIFICATION, 0.30f, "Classifying credential template and issuer markers...")
            val joinedText = ocrTextLines.joinToString(" ")
            val classificationResult = documentClassifier.classify(bitmap, joinedText)

            updateProgress(PipelineStage.OCR_EXTRACTION, 0.40f, "Running on-device OCR field extraction...")
            val ocrResult = ocrEngine.processOcrText(ocrTextLines, classificationResult.detectedType)

            updateProgress(PipelineStage.LAYOUT_ANALYSIS, 0.50f, "Comparing ISO/IEC ID-1 layout geometry...")
            val layoutResult = layoutAnalyzer.analyzeLayout(bitmap, classificationResult.detectedType)

            updateProgress(PipelineStage.TAMPER_FORENSICS, 0.60f, "Executing error level analysis (ELA) and edge gradient checks...")
            val tamperResult = tamperAnalyzer.analyzeTampering(bitmap, isKnownAltered)

            updateProgress(PipelineStage.BIOMETRICS_CHECK, 0.70f, "Verifying facial biometrics and liveness challenge...")
            val biometricResult = faceBiometrics.verifyFaceAndLiveness(bitmap, selfieBitmap, livenessActionConfirmed = selfieBitmap != null)

            updateProgress(PipelineStage.CONSISTENCY_CHECK, 0.80f, "Checking cross-field consistency and expiration date...")
            val consistencyResult = consistencyChecker.checkConsistency(ocrResult, userFullName, userDobYear)

            updateProgress(PipelineStage.RISK_ENGINE, 0.90f, "Evaluating deterministic risk engine rules...")
            val deterministicEval = riskEngine.evaluate(
                fileValidation = fileValidation,
                quality = qualityResult,
                classification = classificationResult,
                ocr = ocrResult,
                layout = layoutResult,
                tamper = tamperResult,
                biometrics = biometricResult,
                consistency = consistencyResult
            )

            updateProgress(PipelineStage.AI_ORCHESTRATION, 0.95f, "Generating agentic evidence explanation...")
            val maskedFieldMap = mutableMapOf<String, String>()
            ocrResult.fullName?.let { maskedFieldMap[it.fieldName] = it.maskedValue }
            ocrResult.documentNumber?.let { maskedFieldMap[it.fieldName] = it.maskedValue }
            ocrResult.expiryDate?.let { maskedFieldMap[it.fieldName] = it.maskedValue }

            val agenticExplanation = geminiOrchestrator.explainEvaluation(
                evaluation = deterministicEval,
                docType = classificationResult.detectedType.label,
                maskedFields = maskedFieldMap
            )

            // Demo/sample documents are useful for the walkthrough but must not
            // become part of a user's real verification ledger.
            if (!isSampleDoc) {
                saveSessionToDatabase(
                    sessionId = sessionId,
                    userId = userId,
                    guestId = guestId,
                    file = file,
                    docType = classificationResult.detectedType.label,
                    eval = deterministicEval,
                    ocr = ocrResult,
                    quality = qualityResult,
                    tamper = tamperResult,
                    explanation = agenticExplanation.explanationText,
                    isSample = false
                )
            }

            updateProgress(PipelineStage.COMPLETED, 1.0f, "Verification evaluation complete.")

            FullVerificationResult(
                sessionId = sessionId,
                outcome = deterministicEval.outcome,
                trustScore = deterministicEval.trustScore,
                riskLevel = deterministicEval.riskLevel,
                documentType = classificationResult.detectedType,
                fileValidation = fileValidation,
                quality = qualityResult,
                classification = classificationResult,
                ocr = ocrResult,
                layout = layoutResult,
                tamper = tamperResult,
                biometrics = biometricResult,
                consistency = consistencyResult,
                deterministicEval = deterministicEval,
                agenticExplanation = agenticExplanation,
                documentBitmap = bitmap,
                selfieBitmap = selfieBitmap,
                isSample = isSampleDoc
            )
        } catch (e: Exception) {
            _progress.value = PipelineProgress(
                currentStage = PipelineStage.INITIALIZING,
                progressFraction = 0f,
                statusMessage = "Pipeline failed: ${e.message}",
                isRunning = false,
                error = e.message
            )
            throw e
        }
    }

    private fun updateProgress(stage: PipelineStage, fraction: Float, message: String) {
        _progress.value = PipelineProgress(
            currentStage = stage,
            progressFraction = fraction,
            statusMessage = message,
            isRunning = stage != PipelineStage.COMPLETED
        )
    }

    private suspend fun saveSessionToDatabase(
        sessionId: String,
        userId: String?,
        guestId: String?,
        file: File,
        docType: String,
        eval: DeterministicEvaluation,
        ocr: OcrExtractionResult,
        quality: QualityAnalysisResult,
        tamper: TamperAnalysisResult,
        explanation: String,
        isSample: Boolean
    ) {
        // Verification session entity
        val sessionEntity = VerificationSessionEntity(
            id = sessionId,
            userId = userId,
            guestId = guestId,
            documentType = docType,
            status = "COMPLETED",
            resultStatus = eval.outcome.name,
            trustScore = eval.trustScore,
            riskLevel = eval.riskLevel.name,
            extractedName = ocr.fullName?.maskedValue,
            extractedDocNumberMasked = ocr.documentNumber?.maskedValue,
            extractedDob = ocr.dateOfBirth?.maskedValue,
            extractedExpiry = ocr.expiryDate?.maskedValue,
            summaryReasons = eval.evidenceReasons.joinToString("\n"),
            geminiExplanation = explanation,
            completedAt = System.currentTimeMillis()
        )
        database.verificationDao().insertSession(sessionEntity)

        // Document entity
        val docEntity = DocumentEntity(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            fileName = file.name,
            fileSize = file.length(),
            mimeType = "image/jpeg",
            localFilePath = file.absolutePath,
            documentType = docType,
            qualityScore = quality.overallQualityScore,
            blurScore = quality.blurScore,
            glareScore = quality.glareRatio,
            brightnessScore = quality.averageBrightness,
            isSampleDocument = isSample
        )
        database.documentDao().insertDocument(docEntity)

        // Verification Signals
        val signals = mutableListOf<VerificationSignalEntity>()
        signals.add(
            VerificationSignalEntity(
                sessionId = sessionId,
                signalKey = "IMAGE_QUALITY",
                category = "QUALITY",
                value = "Score: ${"%.2f".format(quality.overallQualityScore)}",
                score = quality.overallQualityScore,
                confidence = 0.95f,
                isFlagged = quality.needsRecapture,
                details = quality.feedbackReasons.joinToString("; ")
            )
        )
        signals.add(
            VerificationSignalEntity(
                sessionId = sessionId,
                signalKey = "TAMPER_SUSPICION",
                category = "TAMPER",
                value = "Suspicion: ${"%.2f".format(tamper.tamperSuspicionScore)}",
                score = tamper.tamperSuspicionScore,
                confidence = 0.90f,
                isFlagged = tamper.hasSevereTamperIndicator,
                details = tamper.indicatorsFound.joinToString("; ") { it.name }
            )
        )
        database.verificationSignalDao().insertSignals(signals)

        // Audit Event
        database.auditDao().insertAudit(
            AuditEventEntity(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                actorId = userId ?: guestId ?: "ANONYMOUS",
                actorType = if (userId != null) "REGISTERED_USER" else "GUEST",
                action = "VERIFICATION_COMPLETED",
                details = "Outcome: ${eval.outcome.name}, TrustScore: ${eval.trustScore}, Risk: ${eval.riskLevel.name}",
                timestamp = System.currentTimeMillis()
            )
        )
    }

    private suspend fun extractRealOcrText(bitmap: Bitmap): List<String> = suspendCancellableCoroutine { continuation ->
        try {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val lines = mutableListOf<String>()
                    for (block in visionText.textBlocks) {
                        for (line in block.lines) {
                            val text = line.text.trim()
                            if (text.isNotBlank()) {
                                lines.add(text)
                            }
                        }
                    }
                    if (continuation.isActive) continuation.resume(lines) {}
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(emptyList()) {}
                }
        } catch (e: Exception) {
            if (continuation.isActive) continuation.resume(emptyList()) {}
        }
    }
}
