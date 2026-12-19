package com.example.pipeline

import android.graphics.BitmapFactory
import java.io.File
import java.io.FileInputStream

data class FileValidationResult(
    val isValid: Boolean,
    val fileSize: Long,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val errors: List<String>
)

class FileValidator {

    private val maxFileSizeBytes = 10L * 1024 * 1024 // 10 MB limit
    private val allowedExtensions = setOf("jpg", "jpeg", "png", "webp", "pdf")

    fun validateFile(file: File): FileValidationResult {
        val errors = mutableListOf<String>()

        if (!file.exists()) {
            return FileValidationResult(
                isValid = false,
                fileSize = 0,
                mimeType = "unknown",
                width = 0,
                height = 0,
                errors = listOf("File does not exist or cannot be accessed.")
            )
        }

        val size = file.length()
        if (size == 0L) {
            errors.add("File is empty (0 bytes).")
        } else if (size > maxFileSizeBytes) {
            errors.add("File size (${size / (1024 * 1024)}MB) exceeds maximum allowed limit of 10MB.")
        }

        val extension = file.extension.lowercase()
        if (!allowedExtensions.contains(extension)) {
            errors.add("File extension '.$extension' is unsupported. Allowed: JPEG, PNG, WEBP, PDF.")
        }

        // Verify magic bytes
        val detectedMime = checkMagicBytes(file)
        if (detectedMime == "unknown") {
            errors.add("File signature does not match valid image or document format.")
        }

        var width = 0
        var height = 0
        if (detectedMime.startsWith("image/")) {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, options)
            width = options.outWidth
            height = options.outHeight

            if (width <= 0 || height <= 0) {
                errors.add("Image file header is corrupted or unreadable.")
            } else if (width < 200 || height < 200) {
                errors.add("Image dimensions (${width}x${height}) are too small for document verification.")
            }
        }

        return FileValidationResult(
            isValid = errors.isEmpty(),
            fileSize = size,
            mimeType = detectedMime,
            width = width,
            height = height,
            errors = errors
        )
    }

    private fun checkMagicBytes(file: File): String {
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(12)
                val read = input.read(header)
                if (read < 4) return "unknown"

                // JPEG: FF D8 FF
                if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
                    return "image/jpeg"
                }

                // PNG: 89 50 4E 47 0D 0A 1A 0A
                if (header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
                    header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()) {
                    return "image/png"
                }

                // WEBP: RIFF ... WEBP
                if (header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
                    header[2] == 'F'.code.toByte() && header[3] == 'F'.code.toByte()) {
                    return "image/webp"
                }

                // PDF: %PDF
                if (header[0] == '%'.code.toByte() && header[1] == 'P'.code.toByte() &&
                    header[2] == 'D'.code.toByte() && header[3] == 'F'.code.toByte()) {
                    return "application/pdf"
                }

                "unknown"
            }
        } catch (e: Exception) {
            "unknown"
        }
    }
}
