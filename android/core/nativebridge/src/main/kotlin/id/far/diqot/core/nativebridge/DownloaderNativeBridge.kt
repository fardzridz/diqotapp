package id.far.diqot.core.nativebridge

import uniffi.diqot_core.downloaderAddonCheck
import uniffi.diqot_core.downloaderCancel
import uniffi.diqot_core.downloaderProbe
import uniffi.diqot_core.downloaderProgress
import uniffi.diqot_core.downloaderStart
import uniffi.diqot_core.uniffiEnsureInitialized

/**
 * Jembatan tipis ke host Rust add-on Pengunduh Video.
 *
 * Semua fungsi mengembalikan string JSON (`{"ok":true,...}` / `{"ok":false,"error":"..."}`)
 * agar kontrak lintas FFI stabil; add-on yang sebenarnya (`addon-<abi>.so`) dimuat dinamis
 * oleh host Rust lewat `dlopen`.
 */
object DownloaderNativeBridge {
    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInitialized() {
        if (!initialized) {
            uniffiEnsureInitialized()
            initialized = true
        }
    }

    /** Cek apakah add-on di [addonPath] bisa dimuat host + versi ABI cocok. */
    fun checkAddon(addonPath: String): String {
        ensureInitialized()
        return downloaderAddonCheck(addonPath)
    }

    /** Resolve link lewat add-on. Blocking: panggil dari Dispatchers.IO. */
    fun probe(addonPath: String, url: String): String {
        ensureInitialized()
        return downloaderProbe(addonPath, url)
    }

    /** Mulai unduhan di thread latar host; pantau lewat [progress]. */
    fun start(addonPath: String, requestJson: String, outDir: String): String {
        ensureInitialized()
        return downloaderStart(addonPath, requestJson, outDir)
    }

    /** Status unduhan terkini (JSON: state/done/total/result/error). */
    fun progress(): String {
        ensureInitialized()
        return downloaderProgress()
    }

    /** Batalkan unduhan berjalan. */
    fun cancel(): String {
        ensureInitialized()
        return downloaderCancel()
    }
}
