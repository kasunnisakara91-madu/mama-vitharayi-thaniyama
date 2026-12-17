package com.example.tools

import android.content.Context
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadItemEntity
import com.example.data.local.UsageStatDao
import com.example.data.local.UsageStatEntity
import com.example.data.remote.GitHubAsset
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

data class UpdateCheckResult(
    val currentVersion: String,
    val latestVersion: String,
    val isUpdateAvailable: Boolean,
    val isForceUpdate: Boolean,
    val releaseTitle: String,
    val releaseNotes: String,
    val releaseHtmlUrl: String,
    val apkAsset: GitHubAsset?,
    val sourceLabel: String
)

class DownloadAndUpdateRepository(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val usageStatDao: UsageStatDao
) {
    fun observeDownloads(userId: Long): Flow<List<DownloadItemEntity>> =
        downloadDao.observeDownloads(userId)

    suspend fun deleteDownload(item: DownloadItemEntity) {
        item.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        downloadDao.deleteById(item.id)
    }

    suspend fun downloadFile(
        userId: Long,
        title: String,
        sourceUrl: String,
        fileName: String,
        category: String,
        mimeType: String
    ): Result<DownloadItemEntity> = withContext(Dispatchers.IO) {
        val cleanUrl = sourceUrl.trim()
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            return@withContext Result.failure(IllegalArgumentException("URL must start with http:// or https://"))
        }

        val initialId = downloadDao.insert(
            DownloadItemEntity(
                userId = userId,
                title = title,
                sourceUrl = cleanUrl,
                mimeType = mimeType,
                category = category,
                status = "DOWNLOADING",
                progress = 0
            )
        )

        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank {
            "download_${System.currentTimeMillis()}"
        }
        val destFile = File(ImageAndFileTools.downloadsDir(context), safeName)

        try {
            val request = Request.Builder().url(cleanUrl).get().build()
            NetworkModule.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = "HTTP ${response.code}: ${response.message}"
                    downloadDao.updateProgress(initialId, "FAILED", 0, 0L, 0L, null, err)
                    return@withContext Result.failure(IllegalStateException(err))
                }
                val body = response.body ?: throw IllegalStateException("Empty download body.")
                val total = body.contentLength()
                val maxAllowedBytes = 250L * 1024L * 1024L
                if (total > maxAllowedBytes) {
                    val err = "File exceeds 250 MB safety limit."
                    downloadDao.updateProgress(initialId, "FAILED", 0, 0L, total, null, err)
                    return@withContext Result.failure(IllegalStateException(err))
                }

                var downloaded = 0L
                var lastPct = -1
                body.byteStream().use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (downloaded > maxAllowedBytes) {
                                throw IllegalStateException("Download exceeded 250 MB limit.")
                            }
                            val pct = if (total > 0) ((downloaded * 100L) / total).toInt().coerceIn(0, 99) else 50
                            if (pct != lastPct && (pct - lastPct >= 5 || pct == 99)) {
                                lastPct = pct
                                downloadDao.updateProgress(
                                    id = initialId,
                                    status = "DOWNLOADING",
                                    progress = pct,
                                    downloaded = downloaded,
                                    total = total.coerceAtLeast(downloaded),
                                    path = destFile.absolutePath,
                                    error = null
                                )
                            }
                        }
                    }
                }
                downloadDao.updateProgress(
                    id = initialId,
                    status = "COMPLETED",
                    progress = 100,
                    downloaded = downloaded,
                    total = downloaded,
                    path = destFile.absolutePath,
                    error = null
                )
                usageStatDao.insert(
                    UsageStatEntity(
                        userId = userId,
                        featureType = "DOWNLOAD",
                        modelOrDetail = category,
                        success = true
                    )
                )
                val finalEntity = downloadDao.getById(initialId)!!
                Result.success(finalEntity)
            }
        } catch (e: Exception) {
            runCatching { destFile.delete() }
            val msg = e.localizedMessage ?: "Download failed."
            downloadDao.updateProgress(initialId, "FAILED", 0, 0L, 0L, null, msg)
            usageStatDao.insert(
                UsageStatEntity(
                    userId = userId,
                    featureType = "DOWNLOAD",
                    modelOrDetail = category,
                    success = false
                )
            )
            Result.failure(e)
        }
    }

    suspend fun checkGitHubUpdates(
        repoSlug: String,
        currentVersion: String,
        configuredLatestVersion: String,
        configuredMinVersion: String,
        configuredReleaseNotes: String,
        forceUpdateFlag: Boolean
    ): Result<UpdateCheckResult> = withContext(Dispatchers.IO) {
        val parts = repoSlug.trim().split("/").filter { it.isNotBlank() }
        if (parts.size != 2) {
            return@withContext Result.failure(IllegalArgumentException("Invalid GitHub repository format. Use owner/repo."))
        }
        try {
            val release = NetworkModule.gitHubApi.getLatestRelease(parts[0], parts[1])
            val latestTag = release.tagName.ifBlank { configuredLatestVersion }
            val apkAsset = release.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true)
            }
            val updateAvailable = compareSemver(latestTag, currentVersion) > 0
            val required = forceUpdateFlag || compareSemver(configuredMinVersion, currentVersion) > 0
            Result.success(
                UpdateCheckResult(
                    currentVersion = normalizeVersion(currentVersion),
                    latestVersion = normalizeVersion(latestTag),
                    isUpdateAvailable = updateAvailable,
                    isForceUpdate = required,
                    releaseTitle = release.name ?: "Release $latestTag",
                    releaseNotes = release.body?.ifBlank { configuredReleaseNotes } ?: configuredReleaseNotes,
                    releaseHtmlUrl = release.htmlUrl,
                    apkAsset = apkAsset,
                    sourceLabel = "GitHub Releases ($repoSlug)"
                )
            )
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty()
            // If repo has no published release yet (HTTP 404), fall back to Admin-configured version metadata cleanly
            if ("404" in msg) {
                val updateAvailable = compareSemver(configuredLatestVersion, currentVersion) > 0
                val required = forceUpdateFlag || compareSemver(configuredMinVersion, currentVersion) > 0
                Result.success(
                    UpdateCheckResult(
                        currentVersion = normalizeVersion(currentVersion),
                        latestVersion = normalizeVersion(configuredLatestVersion),
                        isUpdateAvailable = updateAvailable,
                        isForceUpdate = required,
                        releaseTitle = "NINJA X MD ${normalizeVersion(configuredLatestVersion)}",
                        releaseNotes = "$configuredReleaseNotes\n\n(Note: GitHub Releases returned 404 for $repoSlug; showing local/admin release metadata.)",
                        releaseHtmlUrl = "https://github.com/$repoSlug/releases",
                        apkAsset = null,
                        sourceLabel = "Admin Version Config (GitHub repo has no published release yet)"
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }

    fun normalizeVersion(v: String): String {
        val clean = v.trim().removePrefix("v").removePrefix("V")
        return "v$clean"
    }

    fun compareSemver(a: String, b: String): Int {
        val pa = a.trim().removePrefix("v").removePrefix("V").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.trim().removePrefix("v").removePrefix("V").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
