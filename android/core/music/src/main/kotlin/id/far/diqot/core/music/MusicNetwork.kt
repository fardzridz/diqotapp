package id.far.diqot.core.music

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicNativeBridge

private fun Context.network(): NetworkCapabilities? {
    val manager = getSystemService(ConnectivityManager::class.java) ?: return null
    return manager.getNetworkCapabilities(manager.activeNetwork)
}

private val NetworkCapabilities?.wifi: Boolean
    get() = this?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
        this?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

fun Context.downloadAllowed(wifiOnly: Boolean): Boolean {
    val network = network()
    return canStartMusicDownload(wifiOnly, network?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true, network.wifi)
}

fun MusicSettings.audioTier(context: Context, offline: Boolean = false): MusicAudioTier =
    MusicNativeBridge.tier(context.network().wifi, offline, quality, mobileQuality, downloadQuality)
