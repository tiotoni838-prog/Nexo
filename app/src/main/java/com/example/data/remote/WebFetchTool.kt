package com.example.data.remote

import android.text.Html
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class FetchedWebPage(
    val url: String,
    val title: String,
    val readableText: String,
)

class WebFetchTool {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchUrl(rawUrl: String): Result<FetchedWebPage> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl
            } else {
                "https://$rawUrl"
            }

            val request = Request.Builder()
                .url(normalized)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("No se pudo abrir $normalized (HTTP ${response.code}).")
                }
                val body = response.body?.string().orEmpty()
                val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(body)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_COMPACT).toString().trim() }
                    .orEmpty()

                val cleanedHtml = body
                    .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                    .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                    .replace(Regex("<noscript[^>]*>.*?</noscript>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")

                val plainText = Html.fromHtml(cleanedHtml, Html.FROM_HTML_MODE_COMPACT)
                    .toString()
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(12000)

                FetchedWebPage(
                    url = response.request.url.toString(),
                    title = titleMatch.ifBlank { normalized },
                    readableText = plainText.ifBlank { "Página cargada sin texto legible." },
                )
            }
        }
    }
}
