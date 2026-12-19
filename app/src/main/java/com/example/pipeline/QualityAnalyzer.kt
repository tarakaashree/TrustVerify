package com.example.pipeline

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class QualityAnalysisResult(
    val overallQualityScore: Float, // 0.0 to 1.0
    val blurScore: Float, // Higher means sharper; < 0.40 is blurry
    val isBlurry: Boolean,
    val glareRatio: Float, // Percentage of specular highlights; > 0.05 is glare
    val hasGlare: Boolean,
    val averageBrightness: Float, // 0 to 255; < 65 too dark, > 215 washed out
    val isDark: Boolean,
    val isOverexposed: Boolean,
    val resolutionScore: Float, // 0.0 to 1.0
    val isLowResolution: Boolean,
    val isCropped: Boolean,
    val needsRecapture: Boolean,
    val feedbackReasons: List<String>
)

class QualityAnalyzer {

    fun analyzeBitmap(bitmap: Bitmap): QualityAnalysisResult {
        val width = bitmap.width
        val height = bitmap.height

        val feedback = mutableListOf<String>()

        // 1. Resolution Check
        val minDim = min(width, height)
        val resolutionScore = when {
            minDim >= 1000 -> 1.0f
            minDim >= 600 -> 0.85f
            minDim >= 400 -> 0.60f
            else -> 0.30f
        }
        val isLowRes = minDim < 400
        if (isLowRes) {
            feedback.add("Resolution is too low (${width}x${height}). Text may not be machine-readable.")
        }

        // Downsample for fast, high-performance pixel CV processing if large
        val sampleStepX = max(1, width / 200)
        val sampleStepY = max(1, height / 200)

        var totalPixels = 0
        var totalLuminance = 0.0
        var glarePixels = 0

        // For blur / gradient variance
        var sumLaplacian = 0.0
        var sumLaplacianSq = 0.0
        var gradientSamples = 0

        val sampledLuminance = Array(height / sampleStepY) { IntArray(width / sampleStepX) }
        var rowIdx = 0

        for (y in 0 until height step sampleStepY) {
            var colIdx = 0
            for (x in 0 until width step sampleStepX) {
                if (rowIdx < sampledLuminance.size && colIdx < sampledLuminance[0].size) {
                    val pixel = bitmap.getPixel(x, y)
                    val r = Color.red(pixel)
                    val g = Color.green(pixel)
                    val b = Color.blue(pixel)

                    // ITU-R BT.601 luminance
                    val lum = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
                    sampledLuminance[rowIdx][colIdx] = lum

                    totalLuminance += lum
                    totalPixels++

                    // Glare detection: specular reflection is bright and low saturation
                    if (lum > 240 && abs(r - g) < 20 && abs(g - b) < 20) {
                        glarePixels++
                    }
                }
                colIdx++
            }
            rowIdx++
        }

        // 2. Darkness & Brightness
        val avgBrightness = if (totalPixels > 0) (totalLuminance / totalPixels).toFloat() else 128f
        val isDark = avgBrightness < 65f
        val isOverexposed = avgBrightness > 220f
        if (isDark) {
            feedback.add("Image is too dark (brightness index ${avgBrightness.toInt()}/255). Ensure adequate lighting.")
        } else if (isOverexposed) {
            feedback.add("Image is overexposed / washed out. Avoid direct harsh lamp or flashlight reflections.")
        }

        // 3. Glare Ratio
        val glareRatio = if (totalPixels > 0) glarePixels.toFloat() / totalPixels else 0f
        val hasGlare = glareRatio > 0.045f
        if (hasGlare) {
            feedback.add("Specular glare detected on ${"%.1f".format(glareRatio * 100)}% of document area.")
        }

        // 4. Blur / Sharpness calculation using discrete Laplacian operator
        val sampledRows = sampledLuminance.size
        val sampledCols = if (sampledRows > 0) sampledLuminance[0].size else 0

        for (r in 1 until sampledRows - 1) {
            for (c in 1 until sampledCols - 1) {
                val center = sampledLuminance[r][c]
                val top = sampledLuminance[r - 1][c]
                val bottom = sampledLuminance[r + 1][c]
                val left = sampledLuminance[r][c - 1]
                val right = sampledLuminance[r][c + 1]

                // Laplacian response
                val laplacian = abs(4 * center - top - bottom - left - right)
                sumLaplacian += laplacian
                sumLaplacianSq += laplacian * laplacian
                gradientSamples++
            }
        }

        val variance = if (gradientSamples > 0) {
            val mean = sumLaplacian / gradientSamples
            (sumLaplacianSq / gradientSamples) - (mean * mean)
        } else 0.0

        // Normalize blur score: 0 to 1 (variance < 15 is blurry, > 50 is sharp)
        val rawBlurScore = (variance / 80.0).toFloat().coerceIn(0.0f, 1.0f)
        val isBlurry = rawBlurScore < 0.28f
        if (isBlurry) {
            feedback.add("Document appears blurry or out of focus. Hold the camera steady and tap to focus.")
        }

        // 5. Border Cropping Check
        var edgeContrastCount = 0
        var totalEdgeSamples = 0

        for (c in 0 until sampledCols) {
            // Top and bottom edges
            if (sampledRows > 2) {
                if (abs(sampledLuminance[0][c] - sampledLuminance[1][c]) > 35) edgeContrastCount++
                if (abs(sampledLuminance[sampledRows - 1][c] - sampledLuminance[sampledRows - 2][c]) > 35) edgeContrastCount++
                totalEdgeSamples += 2
            }
        }
        for (r in 0 until sampledRows) {
            // Left and right edges
            if (sampledCols > 2) {
                if (abs(sampledLuminance[r][0] - sampledLuminance[r][1]) > 35) edgeContrastCount++
                if (abs(sampledLuminance[r][sampledCols - 1] - sampledLuminance[r][sampledCols - 2]) > 35) edgeContrastCount++
                totalEdgeSamples += 2
            }
        }

        val edgeBleedRatio = if (totalEdgeSamples > 0) edgeContrastCount.toFloat() / totalEdgeSamples else 0f
        val isCropped = edgeBleedRatio > 0.40f
        if (isCropped) {
            feedback.add("Document edges appear clipped or cropped outside the frame. Frame the full card with margins.")
        }

        // 6. Overall Quality Score
        val blurWeight = 0.35f
        val glareWeight = 0.25f
        val lightingWeight = 0.20f
        val resWeight = 0.20f

        val lightingScore = when {
            avgBrightness in 80f..180f -> 1.0f
            avgBrightness in 65f..215f -> 0.7f
            else -> 0.3f
        }

        val glareScore = (1.0f - (glareRatio * 15f)).coerceIn(0.0f, 1.0f)

        val overallScore = (
            rawBlurScore * blurWeight +
            glareScore * glareWeight +
            lightingScore * lightingWeight +
            resolutionScore * resWeight
        ).coerceIn(0.0f, 1.0f)

        val needsRecapture = isBlurry || (isDark && isLowRes) || (hasGlare && isBlurry) || isCropped

        return QualityAnalysisResult(
            overallQualityScore = overallScore,
            blurScore = rawBlurScore,
            isBlurry = isBlurry,
            glareRatio = glareRatio,
            hasGlare = hasGlare,
            averageBrightness = avgBrightness,
            isDark = isDark,
            isOverexposed = isOverexposed,
            resolutionScore = resolutionScore,
            isLowResolution = isLowRes,
            isCropped = isCropped,
            needsRecapture = needsRecapture,
            feedbackReasons = feedback
        )
    }
}
