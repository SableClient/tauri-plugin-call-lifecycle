package app.tauri.livekit_mobile

import io.livekit.android.audio.AudioProcessorInterface
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val MAX_MICROPHONE_GAIN = 4f

internal fun microphoneGainOf(value: Double?): Float =
    if (value == null || !value.isFinite()) 1f else value.toFloat().coerceIn(0f, MAX_MICROPHONE_GAIN)

internal class MicrophoneGain : AudioProcessorInterface {
    @Volatile
    var gain = 1f

    override fun isEnabled(): Boolean = gain != 1f

    override fun getName(): String = "microphone_gain"

    override fun initializeAudioProcessing(sampleRateHz: Int, numChannels: Int) = Unit

    override fun resetAudioProcessing(newRate: Int) = Unit

    override fun processAudio(numBands: Int, numFrames: Int, buffer: ByteBuffer) {
        val gain = gain
        if (gain == 1f) return
        val samples = buffer.order(ByteOrder.nativeOrder()).asFloatBuffer()
        for (i in 0 until samples.limit()) {
            samples.put(i, (samples.get(i) * gain).coerceIn(Short.MIN_VALUE.toFloat(), Short.MAX_VALUE.toFloat()))
        }
    }
}
