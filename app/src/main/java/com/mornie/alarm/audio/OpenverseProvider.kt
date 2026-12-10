package com.mornie.alarm.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** One audio result from Openverse. The licence text is stored with the download. */
data class OnlineTrack(
    val title: String,
    val creator: String,
    val audioUrl: String,
    val durationMs: Long,
    val license: String,
    val licenseVersion: String,
    val attribution: String,
    val landingUrl: String,
)

/**
 * Searches Openverse, which indexes Creative Commons audio from Freesound,
 * Wikimedia and other providers. No account or API key is needed.
 *
 * Mornie only requests CC0 and CC BY results. The attribution string is saved
 * with each downloaded file. No commercial catalogue is bypassed.
 */
object OpenverseProvider {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun search(query: String, limit: Int = 20): Result<List<OnlineTrack>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = query.trim()
                if (clean.length < 2) error("Type at least two characters")
                val pageSize = limit.coerceIn(1, 50)
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val url = URL(
                    "https://api.openverse.org/v1/audio/?q=$encoded&license=cc0,by&page_size=$pageSize",
                )
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty(
                        "User-Agent",
                        "Mornie-Alarm/${com.mornie.alarm.BuildConfig.VERSION_NAME} (https://github.com/itzSNSR/Mornie-Alarm)",
                    )
                }
                try {
                    if (connection.responseCode !in 200..299) {
                        val message = connection.errorStream?.bufferedReader()?.use { it.readText() }
                            ?.take(200)
                        error("Openverse returned HTTP ${connection.responseCode}${message?.let { ": $it" } ?: ""}")
                    }
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    if (body.length > 2_000_000) error("The search response was too large")
                    parse(body)
                } finally {
                    connection.disconnect()
                }
            }
        }

    private fun parse(body: String): List<OnlineTrack> {
        val root = json.parseToJsonElement(body).jsonObject
        val results = root["results"]?.jsonArray ?: return emptyList()
        return results.mapNotNull { element ->
            val item = element.jsonObject
            val audioUrl = item["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            if (!audioUrl.startsWith("https://")) return@mapNotNull null
            OnlineTrack(
                title = item["title"]?.jsonPrimitive?.contentOrNull?.ifBlank { "Untitled" } ?: "Untitled",
                creator = item["creator"]?.jsonPrimitive?.contentOrNull?.ifBlank { "Unknown artist" }
                    ?: "Unknown artist",
                audioUrl = audioUrl,
                durationMs = item["duration"]?.jsonPrimitive?.longOrNull ?: 0L,
                license = item["license"]?.jsonPrimitive?.contentOrNull ?: "",
                licenseVersion = item["license_version"]?.jsonPrimitive?.contentOrNull ?: "",
                attribution = item["attribution"]?.jsonPrimitive?.contentOrNull ?: "",
                landingUrl = item["foreign_landing_url"]?.jsonPrimitive?.contentOrNull ?: "",
            )
        }
    }
}
