package id.far.diqot.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import uniffi.diqot_core.AppRelease
import uniffi.diqot_core.appLatestRelease
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class UpdateProvider : FileProvider()

private const val RELEASES = "https://api.github.com/repos/fardzridz/diqotapp/releases?per_page=30"

internal class UpdateFiles(private val context: Context) {
    private val directory = File(context.filesDir, "updates")
    private val apk = File(directory, "diqot.apk")
    private val fixture = if (BuildConfig.DEBUG && BuildConfig.UPDATE_TEST_PORT > 0)
        "http://127.0.0.1:${BuildConfig.UPDATE_TEST_PORT}" else null

    fun latest(json: String): AppRelease? = appLatestRelease(
        json, BuildConfig.VERSION_CODE, BuildConfig.DEBUG, BuildConfig.VERSION_NAME.contains("-beta."),
    )

    fun fetch(): String = get(fixture?.let { "$it/releases" } ?: RELEASES) { input ->
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(16384)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (bytes.size() + count > 2_000_000) throw IOException("Feed too large")
            bytes.write(buffer, 0, count)
        }
        bytes.toString("UTF-8")
    }

    private inline fun <T> get(url: String, read: (InputStream) -> T): T {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 12000
            connection.readTimeout = 25000
            connection.setRequestProperty("User-Agent", "Diqot/${BuildConfig.VERSION_NAME}")
            connection.setRequestProperty("Accept-Encoding", "identity")
            if (connection.responseCode != 200 || (fixture == null && connection.url.protocol != "https")) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            connection.inputStream.use(read)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(release: AppRelease, progress: (Int) -> Unit) {
        directory.mkdirs()
        val part = File(directory, "download.part.apk")
        try {
            get(fixture?.let { "$it/update.apk" } ?: release.url) { input ->
                part.outputStream().buffered().use { out ->
                    val buffer = ByteArray(65536)
                    var total = 0L
                    var last = -1
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > release.size) throw IOException("Invalid APK size")
                        out.write(buffer, 0, count)
                        val percent = (total * 100 / release.size).toInt()
                        if (last != percent) {
                            progress(percent)
                            last = percent
                        }
                    }
                }
            }
            check(valid(release, part)) { "Invalid APK" }
            currentCoroutineContext().ensureActive()
            if (!part.renameTo(apk)) throw IOException("Cannot store APK")
        } finally {
            part.delete()
        }
    }

    fun clear() {
        apk.delete()
        File(directory, "download.part.apk").delete()
    }

    @Suppress("DEPRECATION")
    private fun PackageInfo.signers() = if (Build.VERSION.SDK_INT >= 28)
        signingInfo?.apkContentsSigners?.toSet().orEmpty() else signatures?.toSet().orEmpty()

    @Suppress("DEPRECATION")
    fun valid(release: AppRelease, file: File = apk): Boolean {
        if (!file.isFile || file.length() != release.size || release.code <= BuildConfig.VERSION_CODE) return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(65536)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        if (digest.digest().joinToString("") { "%02x".format(it) } != release.sha256) return false
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val pm = context.packageManager
        val candidate = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return false
        val installed = pm.getPackageInfo(context.packageName, flags)
        return candidate.packageName == context.packageName &&
            candidate.versionName == release.version &&
            PackageInfoCompat.getLongVersionCode(candidate) == release.code.toLong() &&
            installed.signers().isNotEmpty() && candidate.signers() == installed.signers()
    }

    fun installer(): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
