package id.far.diqot.app

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import uniffi.diqot_core.AppRelease
import java.util.concurrent.TimeUnit

internal enum class UpdateStage { Checking, Current, Available, Downloading, Ready, Verifying, Error }

internal data class UpdateState(
    val visible: Boolean = false,
    val stage: UpdateStage = UpdateStage.Checking,
    val release: AppRelease? = null,
    val percent: Int = 0,
    val error: String? = null,
)

internal fun String.versionLabel() = replace("-beta.", " Beta ")

/** Shared by the activity and periodic job. Never keep an Activity or install automatically. */
internal class AppUpdates private constructor(private val app: Context) {
    private val prefs = app.getSharedPreferences("diqot_updates_${BuildConfig.UPDATE_TEST_PORT}", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val files = UpdateFiles(app)
    private val status = MutableStateFlow(UpdateState())
    val state = status.asStateFlow()
    private var transfer: Job? = null

    fun onResume() {
        UpdateCheckJob.schedule(app)
        scope.launch { checkFeed() }
    }

    fun open(fromNotification: Boolean = false) {
        val current = status.value
        if (current.stage in listOf(UpdateStage.Downloading, UpdateStage.Ready, UpdateStage.Verifying) ||
            (fromNotification && current.release != null)
        ) {
            status.update { it.copy(visible = true) }
            return
        }
        status.update { UpdateState(visible = true) }
        scope.launch { checkFeed(manual = true, force = !fromNotification) }
    }

    fun dismiss() {
        val release = status.value.release
        if (release != null) {
            prefs.edit().putInt("dismissed", release.code).apply()
            UpdateCheckJob.clear(app)
        }
        status.update { it.copy(visible = false) }
    }

    suspend fun checkFeed(manual: Boolean = false, force: Boolean = false): Boolean = lock.withLock {
        val now = System.currentTimeMillis()
        val old = prefs.getString("feed", null)
        val fresh = now - prefs.getLong("checked", 0) in 0 until TimeUnit.HOURS.toMillis(12)
        if (!manual && fresh && status.value.stage != UpdateStage.Checking) return@withLock true
        try {
            val cached = !force && fresh && old != null
            val raw = if (cached) old.orEmpty() else files.fetch()
            val release = files.latest(raw)
            if (!cached) prefs.edit().putString("feed", raw).putLong("checked", now).apply()
            if (release == null) {
                files.clear()
                UpdateCheckJob.clear(app)
                status.update { UpdateState(it.visible, UpdateStage.Current) }
            } else {
                val ready = files.valid(release)
                val stage = if (ready) UpdateStage.Ready else UpdateStage.Available
                val prompt = prefs.getInt("dismissed", 0) < release.code
                status.update { UpdateState(it.visible || (!manual && prompt), stage, release) }
                if (!manual && prompt && prefs.getInt("notified", 0) < release.code &&
                    UpdateCheckJob.notify(app, release, ready)) {
                    prefs.edit().putInt("notified", release.code).apply()
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A previously verified download remains installable without a connection.
            val saved = old?.let { runCatching { files.latest(it) }.getOrNull() }
            if (saved != null && runCatching { files.valid(saved) }.getOrDefault(false)) {
                status.update { UpdateState(it.visible, UpdateStage.Ready, saved) }
                return@withLock false
            }
            if (manual || status.value.visible) {
                status.update { UpdateState(it.visible, UpdateStage.Error, error = "Belum bisa memeriksa versi. Periksa koneksi dan coba lagi.") }
            }
            false
        }
    }

    fun download() {
        val release = status.value.release ?: return
        if (transfer?.isActive == true) return
        UpdateCheckJob.clear(app)
        status.update { it.copy(stage = UpdateStage.Downloading, percent = 0, error = null) }
        transfer = scope.launch {
            lock.withLock {
                try {
                    files.download(release) { percent -> status.update { it.copy(percent = percent) } }
                    status.update { it.copy(stage = UpdateStage.Ready) }
                    if (!status.value.visible) UpdateCheckJob.notify(app, release, true)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val reason = if (e is IllegalStateException) "APK tidak cocok dengan Diqot di HP ini."
                        else "Unduhan gagal. Periksa koneksi dan ruang penyimpanan."
                    status.update { it.copy(stage = UpdateStage.Error, error = reason) }
                }
            }
        }
    }

    fun cancel() {
        transfer?.cancel()
        transfer = null
        status.update { it.copy(stage = UpdateStage.Available, percent = 0) }
    }

    suspend fun installer(): Intent? = withContext(Dispatchers.IO) {
        lock.withLock {
            val release = status.value.release ?: return@withLock null
            status.update { it.copy(stage = UpdateStage.Verifying) }
            try {
                check(files.valid(release))
                val intent = files.installer()
                status.update { it.copy(stage = UpdateStage.Ready) }
                intent
            } catch (_: Exception) {
                files.clear()
                status.update { it.copy(stage = UpdateStage.Error, error = "APK tidak valid. Unduh ulang pembaruan.") }
                null
            }
        }
    }

    companion object {
        private var instance: AppUpdates? = null
        @Synchronized fun get(context: Context): AppUpdates =
            instance ?: AppUpdates(context.applicationContext).also { instance = it }
    }
}
