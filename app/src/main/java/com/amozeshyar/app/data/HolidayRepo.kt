package com.amozeshyar.app.data

import android.content.Context
import com.amozeshyar.app.util.Jalali
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object HolidayRepo {
    private const val PREF = "holiday_cache_v1"
    private const val KEY_PREFIX = "year_"
    private const val KEY_FETCH_PREFIX = "fetched_"
    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    data class HolidayInfo(val date: String, val name: String = "تعطیل رسمی")

    fun isFriday(isoDate: String): Boolean = Jalali.weekdayIndex(isoDate) == 6

    private fun jalaliParts(isoDate: String): IntArray? = Jalali.isoToJalali(isoDate)

    private fun jalaliKey(isoDate: String): Pair<Int, String>? {
        val j = jalaliParts(isoDate) ?: return null
        return j[0] to normalizeYmd(j[0], j[1], j[2])
    }

    fun cachedHoliday(context: Context, isoDate: String): HolidayInfo? {
        val (year, key) = jalaliKey(isoDate) ?: return null
        val map = loadYear(context, year.toString())
        val name = map[key]
        return if (name != null) HolidayInfo(isoDate, name) else null
    }

    fun holidayName(context: Context, isoDate: String): String? {
        if (isFriday(isoDate)) return "جمعه"
        return cachedHoliday(context, isoDate)?.name
    }

    fun isHolidayOrFriday(context: Context, isoDate: String): Boolean {
        return isFriday(isoDate) || cachedHoliday(context, isoDate) != null
    }

    suspend fun ensureYear(context: Context, isoDate: String) {
        val j = jalaliParts(isoDate) ?: return
        val year = j[0]
        val month = j[1]
        ensureYearNumber(context, year)
        // also ensure neighboring Persian years around boundaries
        if (month >= 11) ensureYearNumber(context, year + 1)
        if (month <= 2) ensureYearNumber(context, year - 1)
    }

    private suspend fun ensureYearNumber(context: Context, year: Int) {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_FETCH_PREFIX + year, 0L)
        val hasCache = prefs.contains(KEY_PREFIX + year)
        val now = System.currentTimeMillis()
        val stale = now - last > 30L * 24 * 60 * 60 * 1000L
        if (hasCache && !stale) return
        val fetched = fetchYear(year)
        if (fetched.isNotEmpty()) {
            val merged = loadYear(context, year.toString()).toMutableMap()
            merged.putAll(fetched)
            prefs.edit()
                .putString(KEY_PREFIX + year, gson.toJson(merged))
                .putLong(KEY_FETCH_PREFIX + year, now)
                .apply()
        } else if (!hasCache) {
            // store empty marker to avoid repeated hammering; will retry after stale window naturally not set
            prefs.edit().putString(KEY_PREFIX + year, gson.toJson(emptyMap<String, String>())).putLong(KEY_FETCH_PREFIX + year, now).apply()
        }
    }

    private fun loadYear(context: Context, year: String): Map<String, String> {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PREFIX + year, null) ?: return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(raw, type) ?: emptyMap()
        }.getOrDefault(emptyMap())
    }

    private suspend fun fetchYear(year: Int): Map<String, String> = withContext(Dispatchers.IO) {
        // Primary: holidayapi.ir
        fetchFromHolidayApi(year).ifEmpty { fetchFromPnldev(year) }
    }

    private fun fetchFromHolidayApi(year: Int): Map<String, String> {
        return runCatching {
            val req = Request.Builder()
                .url("https://holidayapi.ir/jalali/$year")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyMap()
                val body = resp.body?.string().orEmpty()
                parseHolidayApi(body)
            }
        }.getOrDefault(emptyMap())
    }

    private fun parseHolidayApi(body: String): Map<String, String> {
        // Supports array of objects with fields like: { "date":"1404/01/01", "is_holiday":true, "event":"..." }
        // or { "month":1,"day":1,"year":1404,"is_holiday":true,"events":[{"description":"...","is_holiday":true}]}
        val out = mutableMapOf<String, String>()
        runCatching {
            val arr = gson.fromJson(body, com.google.gson.JsonElement::class.java)
            if (arr != null && arr.isJsonArray) {
                arr.asJsonArray.forEach { el ->
                    if (!el.isJsonObject) return@forEach
                    val obj = el.asJsonObject
                    val isHoliday = obj.get("is_holiday")?.takeIf { !it.isJsonNull }?.asBoolean ?: false
                    if (!isHoliday) return@forEach
                    val iso = when {
                        obj.has("date") && !obj.get("date").isJsonNull -> normalizeDate(obj.get("date").asString)
                        obj.has("year") && obj.has("month") && obj.has("day") ->
                            normalizeYmd(obj.get("year").asInt, obj.get("month").asInt, obj.get("day").asInt)
                        else -> null
                    } ?: return@forEach
                    val name = when {
                        obj.has("event") && !obj.get("event").isJsonNull -> obj.get("event").asString
                        obj.has("events") && obj.get("events").isJsonArray -> {
                            obj.get("events").asJsonArray.mapNotNull { ev ->
                                runCatching {
                                    val eo = ev.asJsonObject
                                    val holiday = eo.get("is_holiday")?.asBoolean ?: true
                                    val d = eo.get("description")?.asString ?: eo.get("event")?.asString
                                    if (holiday) d else null
                                }.getOrNull()
                            }.filter { !it.isNullOrBlank() }.joinToString("، ")
                        }
                        else -> "تعطیل رسمی"
                    }.ifBlank { "تعطیل رسمی" }
                    out[iso] = name
                }
            } else if (arr != null && arr.isJsonObject) {
                // maybe wrapped
                val obj = arr.asJsonObject
                obj.entrySet().forEach { (_, v) ->
                    if (v.isJsonArray) {
                        out.putAll(parseHolidayApi(v.toString()))
                    }
                }
            }
        }
        return out
    }

    private fun fetchFromPnldev(year: Int): Map<String, String> {
        val out = mutableMapOf<String, String>()
        for (month in 1..12) {
            runCatching {
                val req = Request.Builder()
                    .url("https://pnldev.com/api/calender?year=$year&month=$month")
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching
                    val body = resp.body?.string().orEmpty()
                    val root = gson.fromJson(body, com.google.gson.JsonElement::class.java)
                    val arr = when {
                        root == null -> null
                        root.isJsonArray -> root.asJsonArray
                        root.isJsonObject && root.asJsonObject.has("result") && root.asJsonObject.get("result").isJsonArray -> root.asJsonObject.getAsJsonArray("result")
                        root.isJsonObject && root.asJsonObject.has("data") && root.asJsonObject.get("data").isJsonArray -> root.asJsonObject.getAsJsonArray("data")
                        else -> null
                    } ?: return@runCatching
                    arr.forEach { el ->
                        runCatching {
                            val obj = el.asJsonObject
                            val holiday = obj.get("holiday")?.asBoolean ?: obj.get("is_holiday")?.asBoolean ?: false
                            if (!holiday) return@runCatching
                            val day = obj.get("day")?.asInt ?: return@runCatching
                            val iso = normalizeYmd(year, month, day)
                            val name = obj.get("event")?.takeIf { !it.isJsonNull }?.asString
                                ?: obj.get("occasion")?.takeIf { !it.isJsonNull }?.asString
                                ?: "تعطیل رسمی"
                            out[iso] = name.ifBlank { "تعطیل رسمی" }
                        }
                    }
                }
            }
        }
        return out
    }

    private fun normalizeDate(raw: String): String? {
        val p = raw.replace("/", "-").trim().split("-")
        if (p.size < 3) return null
        val y = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        val d = p[2].take(2).toIntOrNull() ?: return null
        return normalizeYmd(y, m, d)
    }

    private fun normalizeYmd(y: Int, m: Int, d: Int): String = "%04d-%02d-%02d".format(y, m, d)
}
