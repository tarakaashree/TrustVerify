package com.example.pipeline

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AgenticExplanation(
    val explanationText: String,
    val nextActionGuidance: String,
    val isAiGenerated: Boolean,
    val modelUsed: String
)

class GeminiOrchestrator {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val modelEndpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    /**
     * Synthesizes an evidence-backed explanation using Gemini Flash as a constrained orchestration layer.
     * CRITICAL SECURITY INVARIANT: Gemini cannot override the deterministic risk engine verdict.
     */
    suspend fun explainEvaluation(
        evaluation: DeterministicEvaluation,
        docType: String,
        maskedFields: Map<String, String>
    ): AgenticExplanation = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY

        // Fallback if API key is not configured or offline
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext generateDeterministicExplanation(evaluation, docType)
        }

        try {
            // Build minimized structured payload (privacy-first: no raw PII)
            val prompt = """
                You are TrustVerify's constrained AI explanation agent.
                You MUST adhere strictly to these rules:
                1. You cannot alter, dispute, or override the risk engine's decision of: ${evaluation.outcome.name}.
                2. You cannot invent fake evidence or claim government/issuer verification occurred.
                3. Explain the outcome to the user based purely on the supplied forensic signals.
                4. Keep the explanation professional, reassuring, clear, and privacy-conscious.
                
                Structured Signals:
                - Final Decision: ${evaluation.outcome.label}
                - Trust Score: ${evaluation.trustScore}/100
                - Risk Level: ${evaluation.riskLevel.label}
                - Document Type: $docType
                - Masked Fields: $maskedFields
                - Primary Reason: ${evaluation.primaryReason}
                - Evidence Signals: ${evaluation.evidenceReasons.joinToString(" | ")}
                - Mandatory Failures: ${evaluation.mandatoryFailures.joinToString(" | ").ifEmpty { "None" }}
                - Recommended Next Action: ${evaluation.recommendedNextAction}
                
                Provide:
                1. A brief summary explanation of the outcome.
                2. Key evidence signals explained simply.
                3. Clear next step guidance for the user.
            """.trimIndent()

            val requestJson = JSONObject().apply {
                val contents = JSONArray().apply {
                    val contentObj = JSONObject().apply {
                        val parts = JSONArray().apply {
                            put(JSONObject().put("text", prompt))
                        }
                        put("parts", parts)
                    }
                    put(contentObj)
                }
                put("contents", contents)
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.2)
                    put("maxOutputTokens", 500)
                })
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestJson.toString().toRequestBody(mediaType)
            val url = "$modelEndpoint?key=$apiKey"

            val httpRequest = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = client.newCall(httpRequest).execute()
            if (!response.isSuccessful) {
                return@withContext generateDeterministicExplanation(evaluation, docType)
            }

            val responseBody = response.body?.string() ?: ""
            val jsonResp = JSONObject(responseBody)
            val candidates = jsonResp.optJSONArray("candidates")
            val text = candidates?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")

            if (text.isNullOrBlank()) {
                generateDeterministicExplanation(evaluation, docType)
            } else {
                AgenticExplanation(
                    explanationText = text.trim(),
                    nextActionGuidance = evaluation.recommendedNextAction,
                    isAiGenerated = true,
                    modelUsed = "gemini-3.5-flash"
                )
            }
        } catch (e: Exception) {
            // Safe fallback to rule-engine logic on any network or parsing error
            generateDeterministicExplanation(evaluation, docType)
        }
    }

    private fun generateDeterministicExplanation(
        evaluation: DeterministicEvaluation,
        docType: String
    ): AgenticExplanation {
        val text = buildString {
            when (evaluation.outcome) {
                VerificationOutcome.VERIFIED -> {
                    append("Your $docType has successfully satisfied all automated verification standards. ")
                    append("High-resolution pixel analysis confirmed genuine document layout, valid expiry dates, ")
                    append("and consistent compression without any detectable digital manipulation or tampering. ")
                    append("A Trust Score of ${evaluation.trustScore}/100 was awarded under our deterministic risk model.")
                }
                VerificationOutcome.STEP_UP_VERIFICATION -> {
                    append("We were unable to complete verification of your $docType due to image capture limitations. ")
                    append(evaluation.primaryReason).append(" ")
                    append("Please review the capture guidance below and provide a clearer photo.")
                }
                VerificationOutcome.NEEDS_REVIEW -> {
                    append("Your submission has been flagged for tier-2 specialist inspection. ")
                    append("The document format was classified with non-standard layout metrics. ")
                    append("In accordance with our privacy-first policy, unrecognized credentials are not assumed to be fraudulent, ")
                    append("but require manual operator confirmation.")
                }
                VerificationOutcome.REJECTED -> {
                    append("Verification of this document was unsuccessful. ")
                    append(evaluation.primaryReason).append(" ")
                    append("The automated forensics engine identified mandatory security discrepancies that cannot be bypassed.")
                }
            }
        }

        return AgenticExplanation(
            explanationText = text,
            nextActionGuidance = evaluation.recommendedNextAction,
            isAiGenerated = false,
            modelUsed = "Deterministic Engine (Rule Based)"
        )
    }
}
