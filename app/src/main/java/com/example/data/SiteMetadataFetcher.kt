package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

data class FetchedSiteMetadata(
    val normalizedUrl: String,
    val title: String,
    val description: String,
    val imageUrl: String
)

object SiteMetadataFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchFromSite(rawUrl: String): Result<FetchedSiteMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawUrl.trim()
            require(trimmed.isNotEmpty()) { "Enter your website URL first." }
            val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                trimmed
            } else {
                "https://$trimmed"
            }
            val parsedUri = URI(normalized)
            require(parsedUri.scheme == "http" || parsedUri.scheme == "https") {
                "Only http and https website links are supported."
            }
            require(!parsedUri.host.isNullOrBlank()) { "Please enter a valid website domain." }

            // Direct image link support (user pasted an image URL directly from their site)
            val lowerPath = parsedUri.path?.lowercase().orEmpty()
            if (lowerPath.endsWith(".jpg") || lowerPath.endsWith(".jpeg") ||
                lowerPath.endsWith(".png") || lowerPath.endsWith(".webp") || lowerPath.endsWith(".gif")
            ) {
                val filename = parsedUri.path?.substringAfterLast('/')?.substringBeforeLast('.')
                    ?.replace('-', ' ')?.replace('_', ' ')
                    ?.replaceFirstChar { it.uppercase() }
                    .orEmpty()
                return@runCatching FetchedSiteMetadata(
                    normalizedUrl = normalized,
                    title = filename.ifBlank { parsedUri.host },
                    description = "Shared from ${parsedUri.host}",
                    imageUrl = normalized
                )
            }

            val request = Request.Builder()
                .url(normalized)
                .header("User-Agent", "TGFY-Android/1.0 (+https://tgfy.app)")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Site returned HTTP ${response.code}. You can still enter the title and image URL manually.")
                }
                val contentType = response.header("Content-Type").orEmpty()
                if (contentType.startsWith("image/", ignoreCase = true)) {
                    return@runCatching FetchedSiteMetadata(
                        normalizedUrl = normalized,
                        title = parsedUri.host,
                        description = "Shared image from ${parsedUri.host}",
                        imageUrl = normalized
                    )
                }

                val html = response.body?.string()?.take(200_000).orEmpty()
                val title = extractMeta(html, "og:title")
                    ?: extractMeta(html, "twitter:title")
                    ?: extractTitleTag(html)
                    ?: parsedUri.host
                val desc = extractMeta(html, "og:description")
                    ?: extractMeta(html, "twitter:description")
                    ?: extractMeta(html, "description")
                    ?: ""
                val rawImg = extractMeta(html, "og:image")
                    ?: extractMeta(html, "twitter:image")
                    ?: ""
                val resolvedImg = resolveUrl(parsedUri, rawImg)

                FetchedSiteMetadata(
                    normalizedUrl = normalized,
                    title = decodeHtmlEntities(title).take(160),
                    description = decodeHtmlEntities(desc).take(400),
                    imageUrl = resolvedImg.take(500)
                )
            }
        }
    }

    private fun extractTitleTag(html: String): String? {
        val regex = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        return regex.find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun extractMeta(html: String, key: String): String? {
        val escaped = Regex.escape(key)
        val pattern1 = Regex(
            """<meta[^>]+(?:property|name)\s*=\s*["']$escaped["'][^>]+content\s*=\s*["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val pattern2 = Regex(
            """<meta[^>]+content\s*=\s*["']([^"']+)["'][^>]+(?:property|name)\s*=\s*["']$escaped["']""",
            RegexOption.IGNORE_CASE
        )
        return (pattern1.find(html) ?: pattern2.find(html))?.groupValues?.getOrNull(1)?.trim()
    }

    private fun resolveUrl(baseUri: URI, candidate: String): String {
        val trimmed = candidate.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            val resolved = baseUri.resolve(trimmed).toString()
            if (resolved.startsWith("http://") || resolved.startsWith("https://")) resolved else ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun decodeHtmlEntities(input: String): String =
        input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()
}
