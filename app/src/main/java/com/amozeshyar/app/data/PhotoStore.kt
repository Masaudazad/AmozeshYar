package com.amozeshyar.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.File
import java.io.FileOutputStream

object PhotoStore {
    fun import(context: Context, raw: String, namePrefix: String): String {
        val value = raw.trim()
        if (value.isBlank()) return ""
        if (value.startsWith("file://")) {
            val path = Uri.parse(value).path.orEmpty()
            return copyFile(File(path), context, namePrefix) ?: ""
        }
        if (!value.startsWith("data:") && !value.startsWith("content://") && !value.startsWith("http")) {
            val file = File(value)
            if (file.exists() && file.isFile) return copyFile(file, context, namePrefix) ?: ""
            if (file.isAbsolute) return ""
        }
        val bytes = when {
            value.startsWith("data:") -> decodeDataUrl(value)
            value.startsWith("content://") -> runCatching {
                context.contentResolver.openInputStream(Uri.parse(value))?.use { it.readBytes() }
            }.getOrNull()
            else -> runCatching { Base64.decode(value.substringAfter("base64,"), Base64.DEFAULT) }.getOrNull()
        } ?: return ""
        if (bytes.isEmpty()) return ""
        return save(context, bytes, namePrefix) ?: ""
    }

    fun saveBitmap(context: Context, bitmap: Bitmap, namePrefix: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val file = File(dir, "${safeName(namePrefix)}-${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            file.absolutePath
        }.getOrNull()
    }

    fun decodeFile(path: String): Bitmap? {
        if (path.isBlank()) return null
        return runCatching {
            if (File(path).exists()) BitmapFactory.decodeFile(path) else decodeBase64(path)
        }.getOrNull()
    }

    fun loadBitmap(context: Context, uri: Uri, maxSize: Int = 1800): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSize) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        }.getOrNull()
    }

    private fun copyFile(source: File, context: Context, namePrefix: String): String? {
        if (!source.exists() || !source.isFile) return null
        return runCatching {
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val file = File(dir, "${safeName(namePrefix)}-${System.currentTimeMillis()}${source.extension.takeIf { it.isNotBlank() }?.let { ".$it" } ?: ".jpg"}")
            source.copyTo(file, overwrite = true)
            file.absolutePath
        }.getOrNull()
    }

    private fun save(context: Context, bytes: ByteArray, namePrefix: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val file = File(dir, "${safeName(namePrefix)}-${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        }.getOrNull()
    }

    private fun decodeDataUrl(value: String): ByteArray? {
        return runCatching {
            val payload = value.substringAfter("base64,", value)
            Base64.decode(payload, Base64.DEFAULT)
        }.getOrNull()
    }

    private fun decodeBase64(value: String): Bitmap? {
        return runCatching {
            val payload = value.substringAfter("base64,", value)
            val bytes = Base64.decode(payload, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun safeName(value: String): String {
        return value.replace(Regex("[^A-Za-z0-9_-]+"), "-").trim('-').ifBlank { "photo" }
    }
}
