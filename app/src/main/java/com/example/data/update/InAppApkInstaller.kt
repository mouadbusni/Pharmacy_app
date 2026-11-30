package com.example.data.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ApkInstallResult {
    data object LaunchedInstaller : ApkInstallResult
    data object NeedsInstallPermission : ApkInstallResult
    data object OpenedBrowserFallback : ApkInstallResult
    data class Failed(val message: String) : ApkInstallResult
}

interface ApkDownloadController {
    suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<String>

    fun installLocalApk(localApkPath: String): ApkInstallResult

    fun openInstallPermissionSettings(): Boolean
}

class InAppApkInstaller(private val context: Context) : ApkDownloadController {

    private val downloadManager: DownloadManager?
        get() = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

    override suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = info.apkDownloadUrl.trim()
            require(url.isNotBlank()) { "Missing download URL" }
            if (!isDirectApkUrl(url)) {
                throw DirectBrowserFallbackException(url)
            }

            val dm = downloadManager ?: throw IllegalStateException("DownloadManager unavailable")
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir
            if (!dir.exists()) dir.mkdirs()

            val sanitizedTag = info.tagName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "latest" }
            val targetFile = File(dir, "Saydaliyati-$sanitizedTag.apk")
            if (targetFile.exists()) targetFile.delete()

            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle("Saydaliyati ${info.versionName}")
                .setDescription("Downloading app update")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setDestinationUri(Uri.fromFile(targetFile))
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadId = dm.enqueue(request)
            onProgress(5)

            var finished = false
            while (!finished) {
                delay(350L)
                val query = DownloadManager.Query().setFilterById(downloadId)
                var cursor: Cursor? = null
                try {
                    cursor = dm.query(query)
                    if (cursor != null && cursor.moveToFirst()) {
                        val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        val bytesIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                        val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_RUNNING
                        val downloaded = if (bytesIdx >= 0) cursor.getLong(bytesIdx) else 0L
                        val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                        if (total > 0L) {
                            val pct = ((downloaded * 100L) / total).toInt().coerceIn(5, 99)
                            onProgress(pct)
                        }
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                onProgress(100)
                                finished = true
                            }
                            DownloadManager.STATUS_FAILED -> {
                                throw IllegalStateException("APK download failed")
                            }
                        }
                    } else {
                        throw IllegalStateException("Download cancelled")
                    }
                } finally {
                    cursor?.close()
                }
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                throw IllegalStateException("Downloaded APK file is empty")
            }
            targetFile.absolutePath
        }.recoverCatching { throwable ->
            if (throwable is DirectBrowserFallbackException) {
                val opened = openBrowserUrl(throwable.url)
                if (opened) {
                    return@recoverCatching BROWSER_FALLBACK_SENTINEL
                }
            }
            throw throwable
        }
    }

    override fun installLocalApk(localApkPath: String): ApkInstallResult {
        if (localApkPath == BROWSER_FALLBACK_SENTINEL) {
            return ApkInstallResult.OpenedBrowserFallback
        }
        val file = File(localApkPath)
        if (!file.exists()) {
            return ApkInstallResult.Failed("APK file not found")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return ApkInstallResult.NeedsInstallPermission
        }
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            ApkInstallResult.LaunchedInstaller
        } catch (e: Exception) {
            ApkInstallResult.Failed(e.message ?: "Unable to launch package installer")
        }
    }

    override fun openInstallPermissionSettings(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun openBrowserUrl(url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private class DirectBrowserFallbackException(val url: String) : Exception()

    companion object {
        const val BROWSER_FALLBACK_SENTINEL = "__BROWSER_FALLBACK__"

        fun isDirectApkUrl(url: String): Boolean {
            val lower = url.lowercase().substringBefore('?')
            return lower.endsWith(".apk")
        }
    }
}
