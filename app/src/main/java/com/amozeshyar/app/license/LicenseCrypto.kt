package com.amozeshyar.app.license

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

data class LicenseData(
    val device: String,
    val role: String,
    val name: String,
    val issuedAt: Long,
    val expiresAt: Long,
    val id: String
)

object LicenseCrypto {
    private const val PREFIX = "AMZ1"
    private const val PUBLIC_KEY_B64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEFlAVIA44m9QigCZIJ01+TcLrjUKgfyxlOVT470KQT17Gmqy7E9rejieWUQEpc8nsxiawPJ6ic2UyaD87GM4Kvg=="

    private val gson = Gson()
    @Volatile
    private var cachedDeviceId: String? = null

    fun deviceId(context: Context): String {
        cachedDeviceId?.let { return it }
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        // فرمول قبلی حفظ شده تا شناسه دستگاه کاربران تغییر نکند.
        val raw = listOf(
            androidId,
            Build.MODEL.orEmpty(),
            Build.MANUFACTURER.orEmpty(),
            Build.DEVICE.orEmpty()
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        val id = digest.take(4).joinToString("") { "%02X".format(it.toInt() and 0xFF) }
        cachedDeviceId = id
        return id
    }

    fun formatDeviceId(id: String): String = id.trim().uppercase()

    fun verify(license: String, expectedDevice: String): Pair<LicenseData?, String> {
        val text = license.trim()
            .replace("\n", "")
            .replace("\r", "")
            .replace(" ", "")
        if (text.isEmpty()) return null to "کد فعال‌سازی خالی است"
        val parts = text.split('.')
        if (parts.size != 3 || parts[0] != PREFIX) {
            return null to "ساختار کد فعال‌سازی معتبر نیست"
        }
        val payloadB64 = parts[1]
        val sigB64 = parts[2]
        val payloadBytes = runCatching { decodeUrl(payloadB64) }.getOrNull()
            ?: return null to "کد فعال‌سازی معتبر نیست"
        val signatureBytes = runCatching { decodeUrl(sigB64) }.getOrNull()
            ?: return null to "امضای کد معتبر نیست"

        val signed = "$PREFIX.$payloadB64".toByteArray(Charsets.UTF_8)
        val keyBytes = Base64.decode(PUBLIC_KEY_B64, Base64.DEFAULT)
        val publicKey = runCatching {
            KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(keyBytes))
        }.getOrNull() ?: return null to "کلید عمومی برنامه معتبر نیست"

        val verified = runCatching {
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(signed)
            verifier.verify(signatureBytes)
        }.getOrDefault(false)
        if (!verified) return null to "امضای دیجیتال کد نامعتبر است"

        val json = runCatching {
            gson.fromJson(String(payloadBytes, Charsets.UTF_8), JsonObject::class.java)
        }.getOrNull() ?: return null to "محتوای کد خوانده نشد"

        val version = json.get("v")?.asInt ?: 0
        if (version != 1) return null to "نسخه کد پشتیبانی نمی‌شود"

        val device = json.get("d")?.asString.orEmpty()
        if (!constantTimeEquals(device, expectedDevice)) {
            return null to "این کد برای دستگاه دیگری صادر شده است"
        }

        val data = LicenseData(
            device = device,
            role = json.get("r")?.asString ?: "all",
            name = json.get("n")?.asString ?: "",
            issuedAt = json.get("i")?.asLong ?: 0L,
            expiresAt = json.get("x")?.asLong ?: 0L,
            id = json.get("k")?.asString ?: ""
        )
        return data to ""
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        val x = a.toByteArray(Charsets.UTF_8)
        val y = b.toByteArray(Charsets.UTF_8)
        if (x.size != y.size) return false
        var result = 0
        for (i in x.indices) {
            result = result or (x[i].toInt() xor y[i].toInt())
        }
        return result == 0
    }

    private fun decodeUrl(value: String): ByteArray {
        return Base64.decode(value, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
