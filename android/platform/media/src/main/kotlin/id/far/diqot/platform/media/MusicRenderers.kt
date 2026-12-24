package id.far.diqot.platform.media

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import uniffi.diqot_core.MusicLeveler
import java.nio.ByteBuffer

internal class VolumePreference {
    @Volatile var enabled = false
}

@UnstableApi
internal class MusicRenderers(context: Context, private val preference: VolumePreference) :
    DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): AudioSink = DefaultAudioSink.Builder(context)
        .setEnableFloatOutput(enableFloatOutput)
        .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
        .setAudioProcessors(arrayOf(VolumeProcessor(preference)))
        .build()
}

/** Media3 owns audio buffers and calls this on the renderer thread. DSP lives in Rust. */
@UnstableApi
internal class VolumeProcessor(private val preference: VolumePreference) : BaseAudioProcessor() {
    private var meter: MusicLeveler? = null
    private var scratch = ByteArray(0)
    private var releaseFrames = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
        if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount in 1..2)
            inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) = clearMeter()

    private fun clearMeter() {
        meter?.close()
        meter = null
        releaseFrames = 0
    }

    override fun onReset() {
        clearMeter()
        scratch = ByteArray(0)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val output = replaceOutputBuffer(size)
        val enabled = preference.enabled
        if (!enabled && meter == null) {
            output.put(inputBuffer)
        } else {
            val processor = meter ?: MusicLeveler(
                inputAudioFormat.channelCount.toUInt(), inputAudioFormat.sampleRate.toUInt(),
            ).also { meter = it }
            if (scratch.size != size) scratch = ByteArray(size)
            inputBuffer.get(scratch)
            output.put(processor.process(scratch, enabled))
            // Keep feeding the release ramp briefly when switched off, then bypass JNI.
            if (enabled) releaseFrames = 0 else {
                releaseFrames += size / inputAudioFormat.bytesPerFrame
                if (releaseFrames >= 3 * inputAudioFormat.sampleRate) clearMeter()
            }
        }
        output.flip()
    }
}
