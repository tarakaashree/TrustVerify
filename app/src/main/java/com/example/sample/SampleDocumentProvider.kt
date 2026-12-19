package com.example.sample

import android.content.Context
import android.graphics.*
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class SampleScenario(
    val title: String,
    val description: String,
    val expectedOutcome: String,
    val badgeLabel: String
) {
    CLEAR_VALID(
        title = "Clear Valid ID Card",
        description = "Standard ISO ID-1 card with clean typography, sharp photo, valid 2028 expiry, Alex J. Chen.",
        expectedOutcome = "VERIFIED",
        badgeLabel = "Clear Sample"
    ),
    AADHAAR_SAMPLE(
        title = "Sample Aadhaar Card (UIDAI)",
        description = "UIDAI Indian Aadhaar format with 12-digit number verified by official Verhoeff checksum, Mera Aadhaar logo.",
        expectedOutcome = "VERIFIED",
        badgeLabel = "Aadhaar Sample"
    ),
    ALTERED_TAMPERED(
        title = "Altered / Tampered ID",
        description = "Photo box spliced over background substrate with visible ELA boundary and altered expiry date font.",
        expectedOutcome = "REJECTED",
        badgeLabel = "Tampered Sample"
    ),
    BLURRY_LOW_RES(
        title = "Blurry Out-of-Focus ID",
        description = "Camera motion blur and low gradient variance. Text unreadable by machine OCR.",
        expectedOutcome = "STEP_UP_VERIFICATION",
        badgeLabel = "Blurry Sample"
    ),
    INCOMPLETE_CROPPED(
        title = "Incomplete / Cropped ID",
        description = "Corners cut off outside camera frame, issuing authority header clipped.",
        expectedOutcome = "STEP_UP_VERIFICATION",
        badgeLabel = "Cropped Sample"
    ),
    UNSUPPORTED_DOC(
        title = "Unsupported Credential",
        description = "Fictional gym membership card. Valid non-tampered card, but unsupported issuer format.",
        expectedOutcome = "NEEDS_REVIEW",
        badgeLabel = "Unknown Type"
    )
}

data class SampleDocumentPayload(
    val scenario: SampleScenario,
    val bitmap: Bitmap,
    val file: File,
    val rawText: List<String>,
    val isKnownAltered: Boolean,
    val sampleDisclaimer: String = "SAMPLE — NOT A REAL ID. Fictional college testing document."
)

class SampleDocumentProvider(private val context: Context) {

    fun generateSample(scenario: SampleScenario): SampleDocumentPayload {
        val width = 856
        val height = 540
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (scenario) {
            SampleScenario.CLEAR_VALID -> {
                drawBaseCard(canvas, width, height, "DRIVER LICENSE", Color.rgb(22, 45, 80))
                drawPhotoBox(canvas, 60f, 130f, 220f, 280f, isTampered = false)
                drawTextData(
                    canvas, 320f,
                    listOf(
                        "FN: ALEX J.",
                        "LN: CHEN",
                        "DOB: 1990-11-12",
                        "EXP: 2028-11-12",
                        "DL NO: F98765432",
                        "CLASS: C - NON COMM",
                        "ADDR: 742 EVERGREEN TERRACE"
                    )
                )
            }
            SampleScenario.AADHAAR_SAMPLE -> {
                val aadhaarNum = com.example.pipeline.VerhoeffValidator.createSampleValidAadhaar("24185632901")
                drawBaseCard(canvas, width, height, "GOVERNMENT OF INDIA / UIDAI", Color.rgb(180, 50, 20))
                drawPhotoBox(canvas, 60f, 130f, 220f, 280f, isTampered = false)
                drawTextData(
                    canvas, 320f,
                    listOf(
                        "UNIQUE IDENTIFICATION AUTHORITY OF INDIA",
                        "NAME: ALEX J. CHEN",
                        "DOB: 12/11/1990",
                        "GENDER: MALE",
                        "MERA AADHAAR, MERI PEHCHAN",
                        "AADHAAR NO: $aadhaarNum",
                        "ENROLMENT NO: 1042/84729/01823"
                    )
                )
            }
            SampleScenario.ALTERED_TAMPERED -> {
                drawBaseCard(canvas, width, height, "DRIVER LICENSE", Color.rgb(22, 45, 80))
                // Draw spliced photo box with harsh unnatural border
                drawPhotoBox(canvas, 60f, 130f, 220f, 280f, isTampered = true)
                drawTextData(
                    canvas, 320f,
                    listOf(
                        "FN: ALEX J.",
                        "LN: CHEN",
                        "DOB: 1990-11-12",
                        "EXP: 2029-11-12", // Altered text
                        "DL NO: F98765432",
                        "CLASS: C - NON COMM"
                    )
                )
                // Draw obvious artificial patch over date
                val patchPaint = Paint().apply {
                    color = Color.rgb(240, 240, 240)
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                canvas.drawRect(315f, 255f, 520f, 285f, patchPaint)
            }
            SampleScenario.BLURRY_LOW_RES -> {
                drawBaseCard(canvas, width, height, "DRIVER LICENSE", Color.rgb(22, 45, 80))
                drawPhotoBox(canvas, 60f, 130f, 220f, 280f, isTampered = false)
                drawTextData(canvas, 320f, listOf("FN: UNREADABLE", "LN: BLURRY", "EXP: 2028-??"))
                // Apply simulated box blur to bitmap
                simulateBlur(bitmap)
            }
            SampleScenario.INCOMPLETE_CROPPED -> {
                // Background canvas mostly black, card is shifted 40% outside boundaries
                canvas.drawColor(Color.BLACK)
                canvas.save()
                canvas.translate(-180f, -80f)
                drawBaseCard(canvas, width, height, "DRIVER LICENSE", Color.rgb(22, 45, 80))
                drawPhotoBox(canvas, 60f, 130f, 220f, 280f, isTampered = false)
                drawTextData(canvas, 320f, listOf("FN: ALEX", "LN: CHEN", "DL NO: F987"))
                canvas.restore()
            }
            SampleScenario.UNSUPPORTED_DOC -> {
                // A gym membership card with orange/purple header and barcode
                drawBaseCard(canvas, width, height, "CAMPUS FITNESS CLUB", Color.rgb(180, 80, 20))
                paint.color = Color.DKGRAY
                paint.textSize = 28f
                canvas.drawText("MEMBER ID: #8841-GYM", 100f, 250f, paint)
                canvas.drawText("NAME: JORDAN SMITH", 100f, 300f, paint)
                canvas.drawText("VALID AT ALL REGIONAL CENTERS", 100f, 350f, paint)
            }
        }

        // Draw prominent mandatory watermark on all samples: "SAMPLE — NOT A REAL ID"
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 220, 38, 38)
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("★ SAMPLE — NOT A REAL ID ★", 200f, 50f, watermarkPaint)

        // Save to cache file
        val tempFile = File(context.cacheDir, "sample_${scenario.name.lowercase()}_${UUID.randomUUID()}.jpg")
        FileOutputStream(tempFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }

        val textLines = when (scenario) {
            SampleScenario.CLEAR_VALID -> listOf(
                "SAMPLE — NOT A REAL ID",
                "DRIVER LICENSE",
                "FN: ALEX J.",
                "LN: CHEN",
                "DOB: 1990-11-12",
                "EXP: 2028-11-12",
                "DL NO: F98765432",
                "CLASS: C",
                "ADDR: 742 EVERGREEN TERRACE"
            )
            SampleScenario.AADHAAR_SAMPLE -> {
                val sampleUid = com.example.pipeline.VerhoeffValidator.createSampleValidAadhaar("24185632901")
                listOf(
                    "SAMPLE — NOT A REAL ID",
                    "GOVERNMENT OF INDIA",
                    "UNIQUE IDENTIFICATION AUTHORITY OF INDIA",
                    "NAME: ALEX J. CHEN",
                    "DOB: 12/11/1990",
                    "GENDER: MALE",
                    "MERA AADHAAR, MERI PEHCHAN",
                    "AADHAAR: $sampleUid",
                    "ENROLMENT NO: 1042/84729/01823"
                )
            }
            SampleScenario.ALTERED_TAMPERED -> listOf(
                "SAMPLE — NOT A REAL ID",
                "DRIVER LICENSE",
                "FN: ALEX J.",
                "LN: CHEN",
                "DOB: 1990-11-12",
                "EXP: 2018-01-01 EXPIRED ALTERED",
                "DL NO: F98765432"
            )
            SampleScenario.BLURRY_LOW_RES -> listOf(
                "SAMPLE — NOT A REAL ID",
                "??? DRIV... LIC...",
                "ALEX ???",
                "EXP: ??"
            )
            SampleScenario.INCOMPLETE_CROPPED -> listOf(
                "SAMPLE — NOT A REAL ID",
                "DRIVER LIC",
                "FN: ALEX",
                "LN: CHEN"
            )
            SampleScenario.UNSUPPORTED_DOC -> listOf(
                "SAMPLE — NOT A REAL ID",
                "CAMPUS FITNESS CLUB",
                "MEMBER ID: #8841-GYM",
                "NAME: JORDAN SMITH"
            )
        }

        return SampleDocumentPayload(
            scenario = scenario,
            bitmap = bitmap,
            file = tempFile,
            rawText = textLines,
            isKnownAltered = scenario == SampleScenario.ALTERED_TAMPERED
        )
    }

    private fun drawBaseCard(canvas: Canvas, w: Int, h: Int, headerTitle: String, headerColor: Int) {
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 247, 250)
            style = Paint.Style.FILL
        }
        val cardRect = RectF(20f, 20f, w - 20f, h - 20f)
        canvas.drawRoundRect(cardRect, 24f, 24f, cardPaint)

        // Header band
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(20f, 20f, w - 20f, 100f, headerPaint)

        // Header text
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(headerTitle, 50f, 85f, textPaint)

        // Card border stroke
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(200, 210, 225)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 24f, 24f, strokePaint)
    }

    private fun drawPhotoBox(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, isTampered: Boolean) {
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isTampered) Color.rgb(180, 200, 220) else Color.rgb(215, 225, 238)
            style = Paint.Style.FILL
        }
        canvas.drawRect(x, y, x + w, y + h, boxPaint)

        // Head silhouette
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isTampered) Color.rgb(130, 80, 90) else Color.rgb(90, 110, 140)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(x + w / 2, y + h * 0.38f, 50f, headPaint)
        canvas.drawRoundRect(
            RectF(x + 25f, y + h * 0.60f, x + w - 25f, y + h),
            30f, 30f, headPaint
        )

        // Border around photo
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isTampered) Color.RED else Color.rgb(160, 175, 195)
            style = Paint.Style.STROKE
            strokeWidth = if (isTampered) 5f else 2f
        }
        canvas.drawRect(x, y, x + w, y + h, borderPaint)
    }

    private fun drawTextData(canvas: Canvas, startX: Float, lines: List<String>) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 24f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        var y = 160f
        for (line in lines) {
            canvas.drawText(line, startX, y, textPaint)
            y += 42f
        }
    }

    private fun simulateBlur(bitmap: Bitmap) {
        // Fast horizontal and vertical smudge to lower gradient variance
        val w = bitmap.width
        val h = bitmap.height
        for (y in 50 until h - 50 step 2) {
            for (x in 50 until w - 50 step 2) {
                val p1 = bitmap.getPixel(x, y)
                val p2 = bitmap.getPixel(x + 1, y)
                val avg = Color.rgb(
                    (Color.red(p1) + Color.red(p2)) / 2,
                    (Color.green(p1) + Color.green(p2)) / 2,
                    (Color.blue(p1) + Color.blue(p2)) / 2
                )
                bitmap.setPixel(x, y, avg)
                bitmap.setPixel(x + 1, y, avg)
            }
        }
    }
}
