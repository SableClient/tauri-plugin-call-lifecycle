package app.tauri.livekit_mobile

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class MicrophoneGainTest {
    private fun frame(vararg samples: Float): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(samples.size * 4).order(ByteOrder.nativeOrder())
        samples.forEach { buffer.putFloat(it) }
        buffer.rewind()
        return buffer.order(ByteOrder.BIG_ENDIAN)
    }

    private fun samplesOf(buffer: ByteBuffer): FloatArray {
        val floats = buffer.duplicate().order(ByteOrder.nativeOrder()).asFloatBuffer()
        return FloatArray(floats.limit()) { floats.get(it) }
    }

    @Test
    fun `gain is clamped to the supported range`() {
        assertEquals(0f, microphoneGainOf(-1.0))
        assertEquals(4f, microphoneGainOf(9.0))
        assertEquals(1.5f, microphoneGainOf(1.5))
    }

    @Test
    fun `a missing or non-finite gain is unity`() {
        assertEquals(1f, microphoneGainOf(null))
        assertEquals(1f, microphoneGainOf(Double.NaN))
        assertEquals(1f, microphoneGainOf(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `unity gain leaves the captured audio untouched`() {
        val buffer = frame(0.5f, -1234.25f, 32767f)
        val before = ByteArray(buffer.capacity()).also { buffer.duplicate().get(it) }
        MicrophoneGain().processAudio(1, 3, buffer)
        val after = ByteArray(buffer.capacity()).also { buffer.duplicate().get(it) }
        assertArrayEquals(before, after)
    }

    @Test
    fun `gain scales every sample and saturates at the sample range`() {
        val gain = MicrophoneGain().apply { gain = 2f }
        val buffer = frame(100f, -200f, 20000f, -20000f)
        gain.processAudio(1, 4, buffer)
        assertArrayEquals(floatArrayOf(200f, -400f, 32767f, -32768f), samplesOf(buffer), 0f)
    }

    @Test
    fun `zero gain silences the microphone`() {
        val gain = MicrophoneGain().apply { gain = 0f }
        val buffer = frame(100f, -200f)
        gain.processAudio(1, 2, buffer)
        assertArrayEquals(floatArrayOf(0f, 0f), samplesOf(buffer), 0f)
    }
}
