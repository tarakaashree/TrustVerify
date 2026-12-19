package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.SecureRandom
import java.util.UUID

class DocumentStorageManager(private val context: Context) {

    private val vaultDir: File by lazy {
        File(context.filesDir, "secure_vault/documents").apply {
            if (!exists()) mkdirs()
        }
    }

    private val selfieDir: File by lazy {
        File(context.filesDir, "secure_vault/selfies").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun saveUploadedFile(uri: Uri, originalName: String?): StoredFileResult = withContext(Dispatchers.IO) {
        val extension = originalName?.substringAfterLast('.', "jpg") ?: "jpg"
        val fileName = "doc_${UUID.randomUUID()}.$extension"
        val targetFile = File(vaultDir, fileName)

        var totalBytes = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    output.write(buffer, 0, bytesRead)
                    totalBytes += bytesRead
                }
            }
        } ?: throw IllegalStateException("Cannot open input stream for URI: $uri")

        StoredFileResult(
            fileId = UUID.randomUUID().toString(),
            fileName = originalName ?: fileName,
            filePath = targetFile.absolutePath,
            fileSize = totalBytes,
            mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
        )
    }

    suspend fun saveBitmap(bitmap: Bitmap, isSelfie: Boolean = false): StoredFileResult = withContext(Dispatchers.IO) {
        val prefix = if (isSelfie) "selfie" else "doc"
        val dir = if (isSelfie) selfieDir else vaultDir
        val fileName = "${prefix}_${UUID.randomUUID()}.jpg"
        val targetFile = File(dir, fileName)

        FileOutputStream(targetFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }

        StoredFileResult(
            fileId = UUID.randomUUID().toString(),
            fileName = fileName,
            filePath = targetFile.absolutePath,
            fileSize = targetFile.length(),
            mimeType = "image/jpeg"
        )
    }

    suspend fun copyAssetOrResource(resourceId: Int, name: String): StoredFileResult = withContext(Dispatchers.IO) {
        val fileName = "sample_${UUID.randomUUID()}_$name.jpg"
        val targetFile = File(vaultDir, fileName)

        context.resources.openRawResource(resourceId).use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        }

        StoredFileResult(
            fileId = UUID.randomUUID().toString(),
            fileName = name,
            filePath = targetFile.absolutePath,
            fileSize = targetFile.length(),
            mimeType = "image/jpeg"
        )
    }

    suspend fun loadBitmap(filePath: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = File(filePath)
            if (!file.exists()) return@withContext null
            BitmapFactory.decodeFile(filePath)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Privacy-first secure shredding:
     * Overwrites file content with random bytes before unlinking.
     */
    suspend fun shredFile(filePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = File(filePath)
            if (!file.exists()) return@withContext true
            val length = file.length()
            if (length > 0) {
                val random = SecureRandom()
                val randomData = ByteArray(4096)
                FileOutputStream(file).use { out ->
                    var written = 0L
                    while (written < length) {
                        random.nextBytes(randomData)
                        val toWrite = minOf(randomData.size.toLong(), length - written).toInt()
                        out.write(randomData, 0, toWrite)
                        written += toWrite
                    }
                }
            }
            file.delete()
        } catch (e: Exception) {
            false
        }
    }
}

data class StoredFileResult(
    val fileId: String,
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val mimeType: String
)
