package com.example.data

import com.example.model.AudioUrlResolver
import com.example.model.RadioCatalogValidator
import com.example.model.RadioCategory
import com.example.model.RadioCountry
import com.example.model.RadioHealthStatus
import com.example.model.RadioStationDoc
import com.example.model.RadioStreamFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Fetches official public live Islamic radio stations from MP3Quran API v3
 * (`https://mp3quran.net/api/v3/radios?language=ar` & `language=eng`)
 * and performs lightweight HTTPS stream health checks without inventing URLs.
 */
data class StreamHealthReport(
    val status: RadioHealthStatus,
    val httpCode: Int = 0,
    val contentType: String = "",
    val format: RadioStreamFormat = RadioStreamFormat.MP3,
    val finalUrl: String = "",
    val redirectedCount: Int = 0,
    val upgradedToHttps: Boolean = false,
    val message: String = ""
)

object Mp3QuranRadioApi {
    private const val ENDPOINT_AR = "https://mp3quran.net/api/v3/radios?language=ar"
    private const val ENDPOINT_EN = "https://mp3quran.net/api/v3/radios?language=eng"
    private const val MAX_REDIRECT_HOPS = 5
    private const val DEFAULT_USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 NoorAlQuran/1.0"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val noRedirectClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /**
     * Pure helper that resolves a redirect Location header against the current URL
     * and upgrades cleartext `http://` targets (e.g. RadioJar `n13.radiojar.com`) to `https://`.
     */
    fun upgradeRedirectLocationToHttps(currentUrl: String, locationHeader: String): String? {
        val rawLoc = locationHeader.trim()
        if (rawLoc.isBlank()) return null
        val resolved = runCatching {
            java.net.URI(currentUrl).resolve(rawLoc).toString()
        }.getOrNull() ?: return null
        return AudioUrlResolver.normalizeHttpsStreamUrl(resolved)
    }

    /**
     * Follows redirects manually up to [MAX_REDIRECT_HOPS] hops, upgrading `http://` → `https://`
     * so Android 9+ (`targetSdk = 36`) MediaPlayer can play RadioJar streams without enabling
     * insecure cleartext traffic globally.
     */
    suspend fun resolveFinalHttpsUrl(
        rawUrl: String,
        timeoutMs: Long = 8000L
    ): StreamHealthReport = withContext(Dispatchers.IO) {
        val startUrl = AudioUrlResolver.normalizeHttpsStreamUrl(rawUrl)
            ?: return@withContext StreamHealthReport(
                status = RadioHealthStatus.UNAVAILABLE,
                message = "Invalid or non-HTTPS URL"
            )
        val probeClient = noRedirectClient.newBuilder()
            .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()

        var currentUrl = startUrl
        var redirects = 0
        var upgraded = false
        var lastCode = 0
        var lastContentType = ""

        runCatching {
            while (redirects <= MAX_REDIRECT_HOPS) {
                val req = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", DEFAULT_USER_AGENT)
                    .header("Accept", "audio/mpeg, audio/*, */*")
                    .header("Range", "bytes=0-1023")
                    .build()

                val step = probeClient.newCall(req).execute().use { resp ->
                    val code = resp.code
                    val loc = resp.header("Location").orEmpty()
                    val ctype = resp.header("Content-Type").orEmpty()
                    Triple(code, loc, ctype)
                }
                lastCode = step.first
                lastContentType = step.third

                if (lastCode in listOf(301, 302, 303, 307, 308) && step.second.isNotBlank()) {
                    if (step.second.trim().startsWith("http://", ignoreCase = true)) {
                        upgraded = true
                    }
                    val nextUrl = upgradeRedirectLocationToHttps(currentUrl, step.second)
                        ?: return@withContext StreamHealthReport(
                            status = RadioHealthStatus.UNAVAILABLE,
                            httpCode = lastCode,
                            contentType = lastContentType,
                            format = detectFormat(currentUrl),
                            finalUrl = currentUrl,
                            redirectedCount = redirects,
                            upgradedToHttps = upgraded,
                            message = "Blocked redirect target: ${step.second}"
                        )
                    currentUrl = nextUrl
                    redirects++
                    continue
                }

                val ctypeLower = lastContentType.lowercase()
                val looksLikeAudio = ctypeLower.contains("audio") ||
                    ctypeLower.contains("mpeg") ||
                    ctypeLower.contains("aac") ||
                    ctypeLower.contains("ogg") ||
                    ctypeLower.contains("mp4") ||
                    ctypeLower.contains("octet-stream") ||
                    ctypeLower.contains("mpegurl") ||
                    ctypeLower.isBlank()
                val detectedFmt = when {
                    ctypeLower.contains("mpegurl") -> RadioStreamFormat.HLS
                    ctypeLower.contains("aac") -> RadioStreamFormat.AAC
                    ctypeLower.contains("ogg") -> RadioStreamFormat.OGG
                    else -> detectFormat(currentUrl)
                }

                val status = when {
                    lastCode in 200..299 && looksLikeAudio -> RadioHealthStatus.WORKING
                    lastCode in 200..299 -> RadioHealthStatus.UNAVAILABLE
                    lastCode == 503 -> RadioHealthStatus.PAUSED
                    else -> RadioHealthStatus.UNAVAILABLE
                }
                val msg = when {
                    status == RadioHealthStatus.WORKING && upgraded ->
                        "HTTP $lastCode • ${lastContentType.ifBlank { "audio" }} • Upgraded HTTP redirect to HTTPS"
                    status == RadioHealthStatus.WORKING ->
                        "HTTP $lastCode • ${lastContentType.ifBlank { "audio" }}"
                    lastCode in 200..299 ->
                        "Unexpected Content-Type: $lastContentType"
                    else -> "HTTP $lastCode"
                }
                return@withContext StreamHealthReport(
                    status = status,
                    httpCode = lastCode,
                    contentType = lastContentType,
                    format = detectedFmt,
                    finalUrl = currentUrl,
                    redirectedCount = redirects,
                    upgradedToHttps = upgraded,
                    message = msg
                )
            }
            StreamHealthReport(
                status = RadioHealthStatus.UNAVAILABLE,
                httpCode = lastCode,
                contentType = lastContentType,
                finalUrl = currentUrl,
                redirectedCount = redirects,
                upgradedToHttps = upgraded,
                message = "Too many redirects (>$MAX_REDIRECT_HOPS)"
            )
        }.getOrElse { err ->
            StreamHealthReport(
                status = RadioHealthStatus.UNAVAILABLE,
                httpCode = lastCode,
                contentType = lastContentType,
                finalUrl = currentUrl,
                redirectedCount = redirects,
                upgradedToHttps = upgraded,
                message = err.localizedMessage ?: err.javaClass.simpleName
            )
        }
    }

    suspend fun checkStreamHealthDetailed(
        rawUrl: String,
        timeoutMs: Long = 8000L
    ): StreamHealthReport = resolveFinalHttpsUrl(rawUrl, timeoutMs)

    suspend fun fetchOfficialStations(): Result<List<RadioStationDoc>> = withContext(Dispatchers.IO) {
        runCatching {
            val arReq = Request.Builder().url(ENDPOINT_AR).header("User-Agent", DEFAULT_USER_AGENT).build()
            val enReq = Request.Builder().url(ENDPOINT_EN).header("User-Agent", DEFAULT_USER_AGENT).build()
            val arBody = client.newCall(arReq).execute().use { resp ->
                if (!resp.isSuccessful) error("MP3Quran AR HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            val enBody = runCatching {
                client.newCall(enReq).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
            }.getOrDefault("")
            parseRadiosJson(arBody, enBody)
        }
    }

    /**
     * Pure parser tested via Robolectric/JVM unit tests.
     * Drops non-HTTPS URLs and classifies categories/countries from station labels.
     */
    fun parseRadiosJson(arJson: String, enJson: String = ""): List<RadioStationDoc> {
        if (arJson.isBlank()) return emptyList()
        val enNamesById = mutableMapOf<Int, String>()
        if (enJson.isNotBlank()) {
            runCatching {
                val enArr = JSONObject(enJson).optJSONArray("radios") ?: return@runCatching
                for (i in 0 until enArr.length()) {
                    val obj = enArr.optJSONObject(i) ?: continue
                    val id = obj.optInt("id", -1)
                    val name = obj.optString("name", "").trim()
                    if (id > 0 && name.isNotBlank()) enNamesById[id] = name
                }
            }
        }
        val root = JSONObject(arJson)
        val arr = root.optJSONArray("radios") ?: return emptyList()
        val result = mutableListOf<RadioStationDoc>()
        val seenUrls = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val numericId = obj.optInt("id", i + 1)
            val nameAr = obj.optString("name", "").trim()
            val rawUrl = obj.optString("url", "").trim()
            if (!rawUrl.startsWith("https://", ignoreCase = true)) continue
            val safeUrl = AudioUrlResolver.normalizeHttpsStreamUrl(rawUrl) ?: continue
            if (nameAr.isBlank() || !seenUrls.add(safeUrl.lowercase())) continue
            val nameEn = enNamesById[numericId]?.ifBlank { nameAr } ?: nameAr
            val category = classifyCategory(nameAr, nameEn)
            val country = classifyCountry(nameAr, nameEn)
            val format = detectFormat(safeUrl)
            val docId = RadioCatalogValidator.sanitizeId("mp3q_$numericId", "mp3q")
            result.add(
                RadioStationDoc(
                    id = docId,
                    nameAr = nameAr.take(120),
                    nameEn = nameEn.take(120),
                    descriptionAr = "بث مباشر رسمي من دليل MP3Quran الإذاعي • ${country.nameAr}",
                    descriptionEn = "Official live stream from MP3Quran Radio directory • ${country.nameEn}",
                    category = category.key,
                    liveStreamUrl = safeUrl,
                    countryCode = country.code,
                    countryAr = country.nameAr,
                    countryEn = country.nameEn,
                    streamFormat = format.key,
                    featured = numericId in setOf(1, 2, 3, 4),
                    healthStatus = RadioHealthStatus.WORKING.key,
                    lastCheckedAtMs = 0L,
                    reciterHintAr = extractReciterHint(nameAr),
                    reciterHintEn = nameEn.take(60),
                    sortOrder = (100 + numericId).toLong(),
                    enabled = true,
                    allowOfflinePlaylist = false,
                    licenseInfo = "MP3Quran Official Public Radio API (v3)",
                    licenseVerified = true,
                    isBuiltIn = false
                )
            )
        }
        return result
    }

    suspend fun checkStreamHealth(rawUrl: String, timeoutMs: Long = 8000L): RadioHealthStatus =
        resolveFinalHttpsUrl(rawUrl, timeoutMs).status

    fun classifyCategory(nameAr: String, nameEn: String): RadioCategory {
        val s = "$nameAr $nameEn".lowercase()
        return when {
            s.contains("رقية") || s.contains("ruqyah") -> RadioCategory.RUQYAH
            s.contains("أذكار") || s.contains("اذكار") || s.contains("أدعية") || s.contains("ادعية") || s.contains("azkar") || s.contains("adhkar") || s.contains("dua") -> RadioCategory.AZKAR
            s.contains("تفسير") || s.contains("علوم القرآن") || s.contains("tafsir") -> RadioCategory.TAFSIR
            s.contains("حديث") || s.contains("الحديث") || s.contains("hadith") || s.contains("صحيح البخاري") || s.contains("مسلم") -> RadioCategory.HADITH
            s.contains("سيرة") || s.contains("السيرة") || s.contains("seerah") || s.contains("sirah") -> RadioCategory.SEERAH
            s.contains("تجويد") || s.contains("tajweed") || s.contains("مخارج") || s.contains("تعليم") -> RadioCategory.TAJWEED
            s.contains("فتاو") || s.contains("دروس") || s.contains("محاضرات") || s.contains("فقه") || s.contains("fatwa") || s.contains("lesson") || s.contains("lecture") -> RadioCategory.LECTURES
            s.contains("حرم") || s.contains("مكة") || s.contains("المدين") || s.contains("haram") || s.contains("makkah") || s.contains("madinah") -> RadioCategory.HARAM
            s.contains("مجود") || s.contains("mujawwad") || s.contains("mojawwad") -> RadioCategory.MUJAWWAD
            s.contains("مرتل") || s.contains("murattal") -> RadioCategory.MURATTAL
            s.contains("تلاوات") || s.contains("قرآن") || s.contains("quran") || s.contains("تراتيل") -> RadioCategory.QURAN
            else -> RadioCategory.RECITERS
        }
    }

    fun classifyCountry(nameAr: String, nameEn: String): RadioCountry {
        val s = "$nameAr $nameEn".lowercase()
        return when {
            s.contains("سعود") || s.contains("مكة") || s.contains("المدين") || s.contains("الرياض") || s.contains("saudi") || s.contains("makkah") || s.contains("madinah") -> RadioCountry.SA
            s.contains("مصر") || s.contains("القاهرة") || s.contains("egypt") || s.contains("cairo") -> RadioCountry.EG
            s.contains("إمارات") || s.contains("امارات") || s.contains("دبي") || s.contains("أبوظبي") || s.contains("uae") || s.contains("dubai") || s.contains("abu dhabi") -> RadioCountry.AE
            s.contains("كويت") || s.contains("kuwait") -> RadioCountry.KW
            s.contains("قطر") || s.contains("الدوحة") || s.contains("qatar") || s.contains("doha") -> RadioCountry.QA
            s.contains("يمن") || s.contains("صنعاء") || s.contains("yemen") -> RadioCountry.YE
            s.contains("أردن") || s.contains("اردن") || s.contains("عمان") || s.contains("jordan") -> RadioCountry.JO
            s.contains("مغرب") || s.contains("morocco") -> RadioCountry.MA
            else -> RadioCountry.INTL
        }
    }

    fun detectFormat(url: String): RadioStreamFormat {
        val u = url.lowercase()
        return when {
            u.contains(".m3u8") -> RadioStreamFormat.HLS
            u.contains(".aac") -> RadioStreamFormat.AAC
            u.contains(".ogg") -> RadioStreamFormat.OGG
            else -> RadioStreamFormat.MP3
        }
    }

    private fun extractReciterHint(nameAr: String): String =
        nameAr.replace("إذاعة", "").replace("القرآن الكريم", "").trim().take(60)
}
