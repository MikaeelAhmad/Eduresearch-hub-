package com.eduresearchhub.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class ResearchSource(
    val title: String,
    val authors: String,
    val publisher: String,
    val year: String,
    val doi: String,
    val url: String,
    val verified: Boolean
)

/** Keyless scholarly search through Crossref. Verification checks DOI metadata, not paper claims. */
object CrossrefResearch {
    suspend fun search(query: String): List<ResearchSource> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Enter a topic to search." }
        require(query.length <= 300) { "Search query is too long." }
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val root = getJson("https://api.crossref.org/works?query.bibliographic=$encoded&rows=8&select=DOI,title,author,publisher,published,URL")
        val items = root.optJSONObject("message")?.optJSONArray("items")
            ?: throw IllegalStateException("The scholarly search service returned an unexpected response.")
        val verificationSlots = Semaphore(3)
        coroutineScope {
            val pending = mutableListOf<kotlinx.coroutines.Deferred<ResearchSource>>()
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val doi = item.optString("DOI").trim()
                val title = item.optJSONArray("title")?.optString(0)?.takeIf { it.isNotBlank() } ?: continue
                val authorArray = item.optJSONArray("author")
                val authors = if (authorArray == null) "" else (0 until authorArray.length()).mapNotNull { authorIndex ->
                    authorArray.optJSONObject(authorIndex)?.let { author ->
                        listOf(author.optString("given"), author.optString("family"))
                            .filter { it.isNotBlank() }.joinToString(" ")
                    }?.takeIf { it.isNotBlank() }
                }.joinToString(", ")
                val dateParts = item.optJSONObject("published")?.optJSONArray("date-parts")?.optJSONArray(0)
                val year = dateParts?.optInt(0)?.takeIf { it > 0 }?.toString() ?: ""
                val publisher = item.optString("publisher")
                val sourceUrl = item.optString("URL").takeIf { it.startsWith("https://") }
                    ?: if (doi.isNotBlank()) "https://doi.org/$doi" else ""
                pending += async {
                    val verified = verificationSlots.withPermit { verifyDoi(doi, title) }
                    ResearchSource(title, authors, publisher, year, doi, sourceUrl, verified)
                }
            }
            pending.awaitAll()
        }
    }

    private fun verifyDoi(doi: String, expectedTitle: String): Boolean {
        if (doi.isBlank()) return false
        return try {
            val encodedDoi = URLEncoder.encode(doi, StandardCharsets.UTF_8.name()).replace("+", "%20")
            val message = getJson("https://api.crossref.org/works/$encodedDoi").optJSONObject("message")
                ?: return false
            val registeredDoi = message.optString("DOI")
            val registeredTitle = message.optJSONArray("title")?.optString(0).orEmpty()
            registeredDoi.equals(doi, ignoreCase = true) &&
                registeredTitle.trim().equals(expectedTitle.trim(), ignoreCase = true)
        } catch (_: Exception) { false }
    }

    private fun getJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "EdureSearchHub/0.3 (Android educational research app)")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("Scholarly search returned HTTP $status. Please try again later.")
            return JSONObject(response)
        } finally { connection.disconnect() }
    }
}
