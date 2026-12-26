package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Copies user-selected images, videos, and documents into persistent app-internal
 * storage so Posts, Reels, Videos, and DH Assistant Library items survive app
 * restarts and updates without losing access to expired picker content:// URIs.
 * Also supports saving DH Assistant generated images and zero-permission MediaStore exports.
 */
object PersistentMediaHelper {

    private const val MEDIA_DIR = "dh_persistent_media"
    private const val ASSISTANT_LIB_DIR = "dh_assistant_library"
    const val MAX_INLINE_MEDIA_BYTES = 18L * 1024L * 1024L // 18 MB safe limit (<20 MB API cap)

    data class CopiedMedia(
        val fileUri: String,
        val displayName: String,
        val mimeType: String
    )

    fun copyIntoPersistentStorage(
        context: Context,
        sourceUri: Uri,
        isAssistantLibrary: Boolean = false
    ): CopiedMedia? {
        return runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(sourceUri).orEmpty()
            val displayName = queryDisplayName(context, sourceUri).ifBlank {
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "bin"
                "dh_file_${System.currentTimeMillis()}.$ext"
            }
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val folder = File(context.filesDir, if (isAssistantLibrary) ASSISTANT_LIB_DIR else MEDIA_DIR).apply {
                if (!exists()) mkdirs()
            }
            val targetFile = File(folder, "${System.currentTimeMillis()}_$safeName")
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            CopiedMedia(
                fileUri = Uri.fromFile(targetFile).toString(),
                displayName = displayName,
                mimeType = mimeType
            )
        }.getOrNull()
    }

    fun saveGeneratedBitmap(
        context: Context,
        bitmap: Bitmap,
        promptSeed: String
    ): CopiedMedia? {
        return runCatching {
            val folder = File(context.filesDir, ASSISTANT_LIB_DIR).apply {
                if (!exists()) mkdirs()
            }
            val cleanSeed = promptSeed
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(28)
                .ifBlank { "image" }
            val fileName = "dh_gen_${cleanSeed}_${System.currentTimeMillis()}.png"
            val targetFile = File(folder, fileName)
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            CopiedMedia(
                fileUri = Uri.fromFile(targetFile).toString(),
                displayName = fileName,
                mimeType = "image/png"
            )
        }.getOrNull()
    }

    sealed interface ReadMediaResult {
        data class Success(val bytes: ByteArray, val mimeType: String) : ReadMediaResult
        data object TooLarge : ReadMediaResult
        data object Missing : ReadMediaResult
    }

    fun readBytesFromUri(
        context: Context,
        uriString: String,
        fallbackMimeType: String = "application/octet-stream"
    ): ReadMediaResult {
        if (uriString.isBlank()) return ReadMediaResult.Missing
        return runCatching {
            val uri = Uri.parse(uriString)
            val resolvedMime = when (uri.scheme) {
                "file" -> {
                    val file = File(uri.path ?: return ReadMediaResult.Missing)
                    if (!file.exists()) return ReadMediaResult.Missing
                    if (file.length() > MAX_INLINE_MEDIA_BYTES) return ReadMediaResult.TooLarge
                    val ext = file.extension.lowercase()
                    val fromExt = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                    val bytes = FileInputStream(file).use { it.readBytes() }
                    return ReadMediaResult.Success(bytes, fromExt ?: fallbackMimeType.ifBlank { "application/octet-stream" })
                }
                else -> {
                    val mime = context.contentResolver.getType(uri)
                        ?: fallbackMimeType.ifBlank { "application/octet-stream" }
                    val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                        val buffer = ByteArray(8192)
                        val out = java.io.ByteArrayOutputStream()
                        var total = 0L
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_INLINE_MEDIA_BYTES) return ReadMediaResult.TooLarge
                            out.write(buffer, 0, read)
                        }
                        out.toByteArray()
                    } ?: return ReadMediaResult.Missing
                    mime to bytes
                }
            }
            ReadMediaResult.Success(resolvedMime.second, resolvedMime.first)
        }.getOrElse { ReadMediaResult.Missing }
    }

    /**
     * Saves a local file:// image into the device Pictures/DH01 gallery folder
     * using scoped MediaStore (API 29+, zero broad storage permissions required).
     */
    fun saveImageToGallery(context: Context, imageUriString: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val sourceUri = Uri.parse(imageUriString)
            val fileName = "DH01_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DH01")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val outUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            val copied = resolver.openOutputStream(outUri)?.use { out ->
                val inputStream = if (sourceUri.scheme == "file") {
                    FileInputStream(File(sourceUri.path ?: return false))
                } else {
                    resolver.openInputStream(sourceUri) ?: return false
                }
                inputStream.use { it.copyTo(out) }
                true
            } ?: false
            if (!copied) {
                resolver.delete(outUri, null, null)
                return false
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(outUri, values, null, null)
            true
        }.getOrDefault(false)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0).orEmpty() else ""
            }.orEmpty()
        }.getOrDefault("")
    }
}
