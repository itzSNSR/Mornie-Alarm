package com.mornie.alarm.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.mornie.alarm.BuildConfig
import com.mornie.alarm.alarm.RingSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

@Serializable
private data class GhAsset(
    val name: String = "",
    val browser_download_url: String = "",
    val size: Long = 0,
)

@Serializable
private data class GhRelease(
    val tag_name: String = "",
    val name: String = "",
    val body: String = "",
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val published_at: String = "",
    val assets: List<GhAsset> = emptyList(),
)

data class UpdateInfo(
    val versionName: String,
    val changelog: String,
    val publishedAt: String,
    val apkUrl: String,
    val apkSize: Long,
    val sha256Url: String?,
    val prerelease: Boolean,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Int, val bytes: Long, val total: Long) : UpdateState
    data class Downloaded(val info: UpdateInfo, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/** GitHub Releases update checking + verified APK download. No server of our own is involved. */
object UpdateChecker {

    private val json = Json { ignoreUnknownKeys = true }
    private val allowedHosts = setOf(
        "github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "raw.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )
    private const val MAX_APK_BYTES = 200L * 1024 * 1024

    suspend fun check(context: Context, includePrerelease: Boolean): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val owner = BuildConfig.UPDATE_REPO_OWNER
            val repo = BuildConfig.UPDATE_REPO_NAME
            val url = URL("https://api.github.com/repos/$owner/$repo/releases?per_page=20")
            val body = httpGet(url, accept = "application/vnd.github+json", maxBytes = 2 * 1024 * 1024)
            val releases = json.decodeFromString<List<GhRelease>>(body)
            val installed = BuildConfig.VERSION_NAME
            val release = releases.firstOrNull { release ->
                !release.draft &&
                    (includePrerelease || !release.prerelease) &&
                    release.assets.any { it.name.endsWith(".apk", ignoreCase = true) } &&
                    isNewer(release.tag_name, installed)
            } ?: return@runCatching null
            val apk = release.assets.first { it.name.endsWith(".apk", ignoreCase = true) }
            if (!isSafeHttpsUrl(apk.browser_download_url)) error("Release download link is not HTTPS")
            if (apk.size > MAX_APK_BYTES) error("Release APK is unexpectedly large")
            val checksum = release.assets.firstOrNull {
                it.name.endsWith(".sha256") || it.name.endsWith(".sha256sum")
            }?.browser_download_url?.takeIf(::isSafeHttpsUrl)
            UpdateInfo(
                versionName = release.tag_name.removePrefix("v").ifBlank { release.name },
                changelog = release.body.take(6000),
                publishedAt = release.published_at,
                apkUrl = apk.browser_download_url,
                apkSize = apk.size,
                sha256Url = checksum,
                prerelease = release.prerelease,
            )
        }
    }

    suspend fun download(
        context: Context,
        info: UpdateInfo,
        wifiOnly: Boolean,
        onProgress: (progress: Int, bytes: Long, total: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (wifiOnly && !isUnmetered(context)) error("Waiting for Wi-Fi (Wi-Fi only is enabled)")
            if (!isSafeHttpsUrl(info.apkUrl)) error("Unsafe download link")
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val temp = File(dir, "mornie-update.apk.part")
            val target = File(dir, "mornie-update.apk")
            temp.delete()
            target.delete()

            val connection = openConnection(URL(info.apkUrl))
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: info.apkSize
            if (total > MAX_APK_BYTES) error("Update is too large")
            connection.inputStream.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var readTotal = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        readTotal += read
                        if (readTotal > MAX_APK_BYTES) error("Update is too large")
                        output.write(buffer, 0, read)
                        val percent = if (total > 0) ((readTotal * 100) / total).toInt() else 0
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent, readTotal, total)
                        }
                    }
                }
            }
            if (temp.length() < 1024) error("Download was empty")
            temp.renameTo(target)

            info.sha256Url?.let { url ->
                val expected = httpGet(URL(url), maxBytes = 4096).trim().substringBefore(' ').lowercase()
                val actual = sha256(target)
                if (expected.length >= 64 && actual != expected.take(64)) error("Checksum mismatch — download rejected")
            }
            verifyApk(context, target)
            onProgress(100, target.length(), target.length())
            target
        }
    }

    fun install(context: Context, file: File): Result<Unit> = runCatching {
        if (RingSession.state.value != null) error("An alarm is ringing right now")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    /** Package identity, version and signing certificate must all match this install. */
    fun verifyApk(context: Context, file: File) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
        }
        val archive = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: error("Not a valid APK")
        if (archive.packageName != context.packageName) error("Update is for a different application")
        if (PackageInfoCompat.getLongVersionCode(archive) <= BuildConfig.VERSION_CODE.toLong()) {
            error("Update is not newer than the installed build")
        }
        val installed = pm.getPackageInfo(context.packageName, flags)
        val currentSigner = signerDigest(installed)
        val updateSigner = signerDigest(archive)
        if (currentSigner == null || updateSigner == null || currentSigner != updateSigner) {
            error("Update is signed with a different key and cannot be installed")
        }
    }

    fun isNewer(remoteTag: String, installed: String): Boolean {
        fun rank(value: String): List<Int> {
            val core = value.trim().removePrefix("v").substringBefore('-').substringBefore('+')
            return core.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        }
        val remote = rank(remoteTag)
        val local = rank(installed)
        val size = maxOf(remote.size, local.size)
        for (i in 0 until size) {
            val r = remote.getOrElse(i) { 0 }
            val l = local.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    private fun isUnmetered(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private fun isSafeHttpsUrl(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return uri.scheme == "https" && uri.host?.lowercase() in allowedHosts
    }

    private fun openConnection(url: URL): HttpURLConnection {
        if (url.protocol != "https" || url.host?.lowercase() !in allowedHosts) error("Unsafe download host")
        return (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mornie-Alarm/${BuildConfig.VERSION_NAME}")
            connect()
            if (url.protocol != "https" || url.host?.lowercase() !in allowedHosts) error("Unsafe redirect")
            if (responseCode !in 200..299) error("Download failed (HTTP $responseCode)")
        }
    }

    private fun httpGet(url: URL, accept: String? = null, maxBytes: Int): String {
        if (url.protocol != "https" || url.host?.lowercase() !in allowedHosts) error("Unsafe request host")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mornie-Alarm/${BuildConfig.VERSION_NAME}")
            if (accept != null) setRequestProperty("Accept", accept)
        }
        try {
            if (connection.responseCode !in 200..299) {
                error(
                    when (connection.responseCode) {
                        404 -> "No releases found yet"
                        403 -> "GitHub rate limit reached — try again later"
                        else -> "Update server returned HTTP ${connection.responseCode}"
                    },
                )
            }
            val bytes = connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) error("Response too large")
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun signerDigest(info: android.content.pm.PackageInfo): String? {
        val bytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: run {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null
        return MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }
}
