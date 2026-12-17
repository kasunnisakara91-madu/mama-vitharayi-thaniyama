package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GitHubAsset(
    val name: String = "",
    @Json(name = "browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @Json(name = "content_type") val contentType: String = ""
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseResponse(
    @Json(name = "tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "published_at") val publishedAt: String? = null,
    val prerelease: Boolean = false,
    val assets: List<GitHubAsset> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ItunesTrack(
    @Json(name = "trackId") val trackId: Long = 0L,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "collectionName") val collectionName: String? = null,
    @Json(name = "previewUrl") val previewUrl: String? = null,
    @Json(name = "artworkUrl100") val artworkUrl100: String? = null,
    @Json(name = "trackTimeMillis") val trackTimeMillis: Long? = null,
    @Json(name = "primaryGenreName") val primaryGenreName: String? = null,
    @Json(name = "trackViewUrl") val trackViewUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class ItunesSearchResponse(
    val resultCount: Int = 0,
    val results: List<ItunesTrack> = emptyList()
)

@JsonClass(generateAdapter = true)
data class YouTubeOEmbedResponse(
    val title: String? = null,
    @Json(name = "author_name") val authorName: String? = null,
    @Json(name = "author_url") val authorUrl: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "provider_name") val providerName: String? = null
)

interface GitHubApiService {
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("Accept") accept: String = "application/vnd.github+json"
    ): GitHubReleaseResponse
}

interface ItunesApiService {
    @GET("search")
    suspend fun searchMusic(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 15
    ): ItunesSearchResponse
}

interface YouTubeOEmbedService {
    @GET("oembed")
    suspend fun getVideoInfo(
        @Query("url") videoUrl: String,
        @Query("format") format: String = "json"
    ): YouTubeOEmbedResponse
}

data class LinkProbeResult(
    val url: String,
    val statusCode: Int,
    val contentType: String,
    val contentLength: Long,
    val title: String?,
    val description: String?,
    val thumbnailUrl: String?,
    val isDirectDownloadable: Boolean
)

object NetworkModule {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .addInterceptor(logging)
            .build()
    }

    val gitHubApi: GitHubApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubApiService::class.java)
    }

    val itunesApi: ItunesApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ItunesApiService::class.java)
    }

    val youTubeOEmbedApi: YouTubeOEmbedService by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.youtube.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeOEmbedService::class.java)
    }

    suspend fun probeUrlMetadata(rawUrl: String): Result<LinkProbeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl
            } else {
                "https://$rawUrl"
            }
            val request = Request.Builder()
                .url(normalized)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) NINJAXMD/1.0")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty()
                val contentLength = response.header("Content-Length")?.toLongOrNull() ?: -1L
                val isHtml = contentType.contains("text/html", ignoreCase = true)
                val isDirect = !isHtml && response.isSuccessful

                var title: String? = null
                var description: String? = null
                var ogImage: String? = null

                if (isHtml) {
                    val bodyStr = response.body?.string()?.take(65_536).orEmpty()
                    title = Regex("<meta[^>]+property=[\"']og:title[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                        .find(bodyStr)?.groupValues?.getOrNull(1)
                        ?: Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE)
                            .find(bodyStr)?.groupValues?.getOrNull(1)?.trim()

                    description = Regex("<meta[^>]+property=[\"']og:description[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                        .find(bodyStr)?.groupValues?.getOrNull(1)

                    ogImage = Regex("<meta[^>]+property=[\"']og:image[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                        .find(bodyStr)?.groupValues?.getOrNull(1)
                }

                LinkProbeResult(
                    url = response.request.url.toString(),
                    statusCode = response.code,
                    contentType = contentType.ifBlank { "unknown" },
                    contentLength = contentLength,
                    title = title,
                    description = description,
                    thumbnailUrl = ogImage,
                    isDirectDownloadable = isDirect
                )
            }
        }
    }

    suspend fun checkCustomBackendHealth(baseUrl: String): Result<Pair<Int, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = baseUrl.trim().trimEnd('/')
            require(trimmed.startsWith("https://")) {
                "Backend URL must use HTTPS."
            }
            val req = Request.Builder().url("$trimmed/api/health").get().build()
            okHttpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string()?.take(2048).orEmpty()
                resp.code to body
            }
        }
    }
}
