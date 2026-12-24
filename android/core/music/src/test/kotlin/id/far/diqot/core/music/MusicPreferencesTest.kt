package id.far.diqot.core.music

import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicNativeBridge
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicPreferencesTest {
    @Test fun inheritsPreviousAudioQuality() {
        val prefs = MusicCodec.decodeUserState("""{"settings":{"quality":"Hemat","videoResolution":-1}}""").settings
        assertEquals(MusicAudioTier.Hemat, prefs.mobileQuality)
        assertEquals(MusicAudioTier.Hemat, prefs.downloadQuality)
        assertEquals(0, prefs.videoResolution)
    }

    @Test fun newPreferencesPersistInStateAndBackup() {
        val prefs = MusicSettings(
            quality = MusicAudioTier.Tinggi, mobileQuality = MusicAudioTier.Hemat,
            downloadQuality = MusicAudioTier.Sedang, showResume = false, pauseAtPrayer = false,
            videoResolution = 720, askBeforeOpening = true, normalizeVolume = true,
        )
        val user = MusicUserState(settings = prefs)
        assertEquals(prefs, MusicCodec.decodeUserState(MusicCodec.encodeUserState(user)).settings)
        assertEquals(prefs, MusicCodec.decodeBackup(MusicCodec.encodeBackup(MusicCodec.toBackup(user))).settings)
        fun tier(wifi: Boolean, offline: Boolean) = MusicNativeBridge.tier(wifi, offline,
            prefs.quality, prefs.mobileQuality, prefs.downloadQuality)
        assertEquals(prefs.quality, tier(true, false))
        assertEquals(prefs.mobileQuality, tier(false, false))
        assertEquals(prefs.downloadQuality, tier(false, true))
    }
}
