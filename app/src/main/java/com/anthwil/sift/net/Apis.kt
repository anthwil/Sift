package com.anthwil.sift.net

import com.anthwil.sift.BuildConfig
import com.anthwil.sift.data.Breach
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class ApiException(message: String) : Exception(message)

internal object Http {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val USER_AGENT = "Sift-Android/" + BuildConfig.VERSION_NAME

    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            val builder = Request.Builder().url(url).header("User-Agent", USER_AGENT)
            headers.forEach { (k, v) -> builder.header(k, v) }
            try {
                client.newCall(builder.build()).execute().use { r -> r.code to (r.body?.string() ?: "") }
            } catch (e: java.io.IOException) {
                throw ApiException("Couldn't reach the server. Check your connection.")
            }
        }
}

private fun JsonObject.str(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull ?: ""

private fun JsonElement?.asObj(): JsonObject? = this as? JsonObject
private fun JsonElement?.asArr(): JsonArray? = this as? JsonArray

/**
 * XposedOrNot (https://xposedornot.com). Calls go straight from the phone, so the
 * developer never sees the user's email.
 *
 * NOTE: the free API is for personal / low-volume use. Before charging for the app,
 * move to xonAPI+ (paid, from $5/mo) and update BASE + headers here.
 */
object XonApi {
    private const val BASE = "https://api.xposedornot.com/v1"
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    // Free API allows 2 requests/second; keep well under that.
    private val throttle = Mutex()
    private var lastCall = 0L

    private suspend fun throttledGet(url: String): Pair<Int, String> = throttle.withLock {
        val wait = 700 - (System.currentTimeMillis() - lastCall)
        if (wait > 0) delay(wait)
        try { Http.get(url) } finally { lastCall = System.currentTimeMillis() }
    }

    private fun checkStatus(code: Int) {
        when {
            code == 429 -> throw ApiException("Too many checks right now. Try again in a minute.")
            code !in 200..299 -> throw ApiException("Breach service error ($code). Try again later.")
        }
    }

    /** All known breaches for an email, with what data each one exposed. */
    suspend fun breachesForEmail(email: String): List<Breach> {
        val url = "$BASE/breach-analytics".toHttpUrl().newBuilder()
            .addQueryParameter("email", email.trim().lowercase())
            .build().toString()
        val (code, body) = throttledGet(url)
        if (code == 404 || body.contains("\"Not found\"", ignoreCase = true)) return emptyList()
        checkStatus(code)

        val root = runCatching { json.parseToJsonElement(body) }.getOrNull().asObj()
            ?: throw ApiException("Unexpected response from breach service.")
        val details = root["ExposedBreaches"].asObj()?.get("breaches_details").asArr() ?: return emptyList()
        return details.mapNotNull { el ->
            val o = el.asObj() ?: return@mapNotNull null
            val name = o.str("breach").ifBlank { return@mapNotNull null }
            Breach(
                name = name,
                domain = o.str("domain"),
                date = o.str("xposed_date"),
                exposedData = o.str("xposed_data").split(";").map { it.trim() }.filter { it.isNotEmpty() },
                records = o.str("xposed_records").toLongOrNull() ?: 0,
                description = o.str("details"),
            )
        }
    }

    /** Breaches XON knows about for a company's website, e.g. "netflix.com". */
    suspend fun breachesForDomain(domain: String): List<Breach> {
        val url = "$BASE/breaches".toHttpUrl().newBuilder()
            .addQueryParameter("domain", domain)
            .build().toString()
        val (code, body) = throttledGet(url)
        if (code == 404) return emptyList()
        checkStatus(code)

        val root = runCatching { json.parseToJsonElement(body) }.getOrNull().asObj()
            ?: throw ApiException("Unexpected response from breach service.")
        val list = root["exposedBreaches"].asArr() ?: return emptyList()
        return list.mapNotNull { el ->
            val o = el.asObj() ?: return@mapNotNull null
            val exposed = when (val d = o["exposedData"]) {
                is JsonArray -> d.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                is JsonPrimitive -> d.contentOrNull.orEmpty().split(";", ",").map { it.trim() }.filter { it.isNotEmpty() }
                else -> emptyList()
            }
            Breach(
                name = o.str("breachID").ifBlank { return@mapNotNull null },
                domain = o.str("domain"),
                date = o.str("breachedDate").take(10),
                exposedData = exposed,
                records = o.str("exposedRecords").toLongOrNull() ?: 0,
                description = o.str("exposureDescription"),
            )
        }
    }
}

/**
 * Have I Been Pwned's free Pwned Passwords API using k-anonymity: only the first
 * 5 characters of the password's SHA-1 hash ever leave the phone.
 */
object PwnedPasswords {
    /** How many times this password appears in known breaches (0 = not found). */
    suspend fun timesSeen(password: String): Int {
        val sha1 = MessageDigest.getInstance("SHA-1")
            .digest(password.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02X".format(it) }
        val prefix = sha1.take(5)
        val suffix = sha1.drop(5)
        val (code, body) = Http.get(
            "https://api.pwnedpasswords.com/range/$prefix",
            mapOf("Add-Padding" to "true"),
        )
        if (code !in 200..299) throw ApiException("Password service error ($code). Try again later.")
        for (line in body.lineSequence()) {
            val parts = line.trim().split(":")
            if (parts.size == 2 && parts[0].equals(suffix, ignoreCase = true)) {
                return parts[1].toIntOrNull() ?: 0
            }
        }
        return 0
    }
}

/** Turns "https://www.Netflix.com/login" into "netflix.com". */
fun normalizeDomain(input: String): String =
    input.trim().lowercase()
        .removePrefix("https://").removePrefix("http://")
        .removePrefix("www.")
        .substringBefore("/").substringBefore("?")

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
fun isValidEmail(s: String) = EMAIL_REGEX.matches(s.trim())
