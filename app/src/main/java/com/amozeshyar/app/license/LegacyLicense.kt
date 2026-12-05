package com.amozeshyar.app.license

data class LegacyActivation(
    val expiresAt: Long,
    val expiryDays: Double,
    val emergency: Boolean = false,
    val fromManager: Boolean = false
)

object LegacyLicense {
    private const val SECRET = "Mhfa_2024_DastyarMoallem_Secret"
    private const val EMERGENCY_CODE = "13291@Mhfa"
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    private val expiryDays = mapOf(
        "T6" to 0.25,
        "M1" to 30.0,
        "M3" to 90.0,
        "M6" to 180.0,
        "M9" to 270.0,
        "Y1" to 365.0,
        "LM" to 3650.0
    )

    fun hashToShort(input: String, length: Int = 6): String {
        var h1 = 0x811c9dc5L
        var h2 = 0x1000193L
        for (ch in input) {
            val c = ch.code
            val xored = h1.toInt() xor c
            h1 = (xored.toDouble() * 16777619.0).toLong() and 0xFFFFFFFFL
            val mid = h2.toDouble() + c.toDouble() * 131.0
            h2 = (mid * 2654435761.0).toLong() and 0xFFFFFFFFL
        }
        val combined = java.lang.Long.toString(h1, 36).uppercase() +
            java.lang.Long.toString(h2, 36).uppercase()
        return combined.padEnd(length, 'X').take(length)
    }

    fun signature(payload: String): String = hashToShort("$payload|$SECRET", 6)

    private fun daysText(days: Double): String =
        if (days % 1.0 == 0.0) days.toLong().toString() else days.toString()

    fun validate(
        code: String,
        deviceId: String,
        issuedAt: Long = 0L,
        now: Long = System.currentTimeMillis()
    ): Pair<LegacyActivation?, String> {
        val clean = code.trim().uppercase().replace(Regex("\\s+"), "")
        if (clean.isEmpty()) return null to "کد فعال‌سازی خالی است"
        if (clean == EMERGENCY_CODE.uppercase()) {
            val start = if (issuedAt > 0L) issuedAt else now
            return LegacyActivation(
                expiresAt = start + 3650L * DAY_MS,
                expiryDays = 3650.0,
                emergency = true
            ) to ""
        }
        val parts = clean.split('-')
        if (parts.size == 3 && parts[0] == "ML") {
            val expToken = parts[1]
            val sig = parts[2]
            val expiresAt = expToken.toLongOrNull(36)
                ?: return null to "تاریخ انقضای کد مدیر نامعتبر است"
            if (expiresAt < now - 3_600_000L) return null to "کد مدیر منقضی شده است"
            val expected = signature("${deviceId.uppercase()}|ML|$expToken")
            if (!expected.equals(sig, ignoreCase = true)) {
                return null to "کد مدیر برای این دستگاه استاد صادر نشده است"
            }
            val daysLeft = ((expiresAt - now).coerceAtLeast(DAY_MS) / DAY_MS.toDouble())
            return LegacyActivation(expiresAt, daysLeft, fromManager = true) to ""
        }
        if (parts.size == 3 && parts[0] == "MQ") {
            return null to "این کد افزایش سهمیه مدیر است؛ آن را در پنل مدیر وارد کنید"
        }
        if (parts.size != 2) return null to "فرمت کد فعال‌سازی اشتباه است"
        val expCode = parts[0]
        val sig = parts[1]
        val days = expiryDays[expCode] ?: return null to "کد مدت‌زمان نامعتبر است"
        val expected = signature("${deviceId.uppercase()}|${daysText(days)}")
        if (!expected.equals(sig, ignoreCase = true)) {
            return null to "کد برای این دستگاه صادر نشده است"
        }
        val start = if (issuedAt > 0L) issuedAt else now
        val expiresAt = start + (days * DAY_MS).toLong()
        return LegacyActivation(expiresAt, days) to ""
    }

    fun applyQuotaCode(code: String, deviceId: String): Pair<Int?, String> {
        val clean = code.trim().uppercase().replace(Regex("\\s+"), "")
        val parts = clean.split('-')
        if (parts.size != 3 || parts[0] != "MQ") {
            return null to "فرمت کد افزایش سهمیه اشتباه است (MQ-…)"
        }
        val n = parts[1].toIntOrNull()
        if (n == null || n < 1 || n > 500) return null to "تعداد سهمیه نامعتبر است"
        val expected = signature("${deviceId.uppercase()}|MQ|$n")
        if (!expected.equals(parts[2], ignoreCase = true)) {
            return null to "کد برای این دستگاه مدیر صادر نشده است"
        }
        return n to ""
    }

    fun managerTeacherCode(teacherDeviceId: String, expiresAt: Long): String {
        val token = java.lang.Long.toString(expiresAt, 36).uppercase()
        val sig = signature("${teacherDeviceId.uppercase()}|ML|$token")
        return "ML-$token-$sig"
    }
}
