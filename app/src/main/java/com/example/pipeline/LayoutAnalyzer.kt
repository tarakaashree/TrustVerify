package com.example.pipeline

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

data class LayoutAnalysisResult(
    val layoutSimilarityScore: Float, // 0.0 to 1.0
    val isAspectStandard: Boolean,
    val photoZoneDetected: Boolean,
    val headerZoneDetected: Boolean,
    val barcodeZoneDetected: Boolean,
    val structuralDiscrepancies: List<String>,
    val requiresReview: Boolean
)

class LayoutAnalyzer {

    fun analyzeLayout(
        bitmap: Bitmap,
        expectedType: SupportedDocumentType
    ): LayoutAnalysisResult {
        val width = bitmap.width
        val height = bitmap.height
        val aspectRatio = if (height > 0) width.toFloat() / height.toFloat() else 1.0f

        val discrepancies = mutableListOf<String>()

        // 1. Aspect Ratio conformity
        val targetRatio = expectedType.standardAspectRatio
        val ratioDelta = abs(aspectRatio - targetRatio) / targetRatio
        val isAspectStandard = ratioDelta < 0.15f

        if (!isAspectStandard) {
            discrepancies.add("Aspect ratio (${"%.2f".format(aspectRatio)}) deviates from standard ${"%.2f".format(targetRatio)}:1 by ${"%.1f".format(ratioDelta * 100)}%")
        }

        // 2. Structural Zone Analysis (Photo box quadrant)
        // In standard ID-1 documents, the portrait photo is situated in the left or right 35% of the card
        var photoZoneDetected = false
        val leftQuadLuminanceVariance = calculateQuadrantVariance(bitmap, 0.05f, 0.35f, 0.20f, 0.80f)
        val centerTextLuminanceVariance = calculateQuadrantVariance(bitmap, 0.38f, 0.85f, 0.20f, 0.80f)

        // A portrait photo has smooth skin gradients interspersed with hair/eyes, yielding distinct variance compared to binary text lines
        if (leftQuadLuminanceVariance > 12.0) {
            photoZoneDetected = true
        } else {
            discrepancies.add("Primary portrait photo region showed lower than expected structural boundary contrast.")
        }

        // 3. Header Zone Analysis (Top 20%)
        val headerVariance = calculateQuadrantVariance(bitmap, 0.10f, 0.90f, 0.04f, 0.20f)
        val headerZoneDetected = headerVariance > 8.0
        if (!headerZoneDetected) {
            discrepancies.add("Official issuing authority header zone showed minimal typographic prominence.")
        }

        // 4. Barcode / MRZ Zone Analysis (Bottom 25%)
        val footerVariance = calculateQuadrantVariance(bitmap, 0.10f, 0.90f, 0.75f, 0.95f)
        val barcodeZoneDetected = footerVariance > 15.0

        // 5. Similarity Score calculation
        var similarity = 0.50f
        if (isAspectStandard) similarity += 0.20f
        if (photoZoneDetected) similarity += 0.15f
        if (headerZoneDetected) similarity += 0.10f
        if (barcodeZoneDetected) similarity += 0.05f

        // Accounting for camera tilt and scanning perspective
        similarity = similarity.coerceIn(0.20f, 0.96f)

        // Spec Requirement: Font/layout mismatch alone must NEVER cause rejection.
        // It triggers requiresReview = true instead of rejection.
        val requiresReview = similarity < 0.55f

        return LayoutAnalysisResult(
            layoutSimilarityScore = similarity,
            isAspectStandard = isAspectStandard,
            photoZoneDetected = photoZoneDetected,
            headerZoneDetected = headerZoneDetected,
            barcodeZoneDetected = barcodeZoneDetected,
            structuralDiscrepancies = discrepancies,
            requiresReview = requiresReview
        )
    }

    private fun calculateQuadrantVariance(
        bitmap: Bitmap,
        xMinPct: Float,
        xMaxPct: Float,
        yMinPct: Float,
        yMaxPct: Float
    ): Double {
        val width = bitmap.width
        val height = bitmap.height

        val startX = (width * xMinPct).toInt().coerceIn(0, width - 1)
        val endX = (width * xMaxPct).toInt().coerceIn(startX + 1, width)
        val startY = (height * yMinPct).toInt().coerceIn(0, height - 1)
        val endY = (height * yMaxPct).toInt().coerceIn(startY + 1, height)

        val stepX = maxOf(1, (endX - startX) / 40)
        val stepY = maxOf(1, (endY - startY) / 40)

        var sum = 0.0
        var sumSq = 0.0
        var count = 0

        for (y in startY until endY step stepY) {
            for (x in startX until endX step stepX) {
                val pixel = bitmap.getPixel(x, y)
                val lum = 0.299 * Color.red(pixel) + 0.587 * Color.green(pixel) + 0.114 * Color.blue(pixel)
                sum += lum
                sumSq += lum * lum
                count++
            }
        }

        if (count == 0) return 0.0
        val mean = sum / count
        return (sumSq / count) - (mean * mean)
    }
}
