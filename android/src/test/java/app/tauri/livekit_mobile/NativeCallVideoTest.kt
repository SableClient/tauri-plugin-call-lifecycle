package app.tauri.livekit_mobile

import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.ScreenSharePresets
import io.livekit.android.room.track.VideoCaptureParameter
import io.livekit.android.room.track.VideoEncoding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Test

class NativeCallVideoTest {
    private val camera = LocalVideoTrackOptions()
    private val cameraPublish = VideoTrackPublishDefaults()
    private val screen =
        LocalVideoTrackOptions(isScreencast = true, captureParams = ScreenSharePresets.ORIGINAL.capture)
    private val screenPublish =
        VideoTrackPublishDefaults(videoEncoding = ScreenSharePresets.ORIGINAL.encoding)

    @Test
    fun `no preference keeps the SDK defaults`() {
        assertSame(camera, videoCaptureOptions(camera, null))
        assertSame(cameraPublish, videoPublishDefaults(cameraPublish, camera.captureParams, null))
        assertEquals(camera, videoCaptureOptions(camera, NativeVideoEncoding()))
        assertEquals(
            cameraPublish,
            videoPublishDefaults(cameraPublish, camera.captureParams, NativeVideoEncoding()),
        )
    }

    @Test
    fun `resolution and frame rate override only what is given`() {
        val options =
            videoCaptureOptions(camera, NativeVideoEncoding(width = 640, frameRate = 15))
        assertEquals(
            VideoCaptureParameter(640, camera.captureParams.height, 15),
            options.captureParams,
        )
        assertFalse(options.isScreencast)
    }

    @Test
    fun `a bitrate on the camera takes the capture frame rate`() {
        val capture = VideoCaptureParameter(1280, 720, 24)
        assertEquals(
            VideoEncoding(1_700_000, 24),
            videoPublishDefaults(cameraPublish, capture, NativeVideoEncoding(maxBitrate = 1_700_000))
                .videoEncoding,
        )
    }

    @Test
    fun `a frame rate alone on the screen share keeps its bitrate`() {
        assertEquals(
            VideoEncoding(ScreenSharePresets.ORIGINAL.encoding.maxBitrate, 15),
            videoPublishDefaults(screenPublish, screen.captureParams, NativeVideoEncoding(frameRate = 15))
                .videoEncoding,
        )
    }

    @Test
    fun `a frame rate alone on the camera leaves the encoding to the SDK`() {
        assertEquals(
            null,
            videoPublishDefaults(cameraPublish, camera.captureParams, NativeVideoEncoding(frameRate = 15))
                .videoEncoding,
        )
    }

    @Test
    fun `codec and simulcast follow the preference`() {
        val defaults =
            videoPublishDefaults(
                cameraPublish,
                camera.captureParams,
                NativeVideoEncoding(codec = "VP9", simulcast = false),
            )
        assertEquals("vp9", defaults.videoCodec)
        assertFalse(defaults.simulcast)
    }

    @Test
    fun `an unknown codec keeps the default`() {
        assertEquals(
            cameraPublish.videoCodec,
            videoPublishDefaults(cameraPublish, camera.captureParams, NativeVideoEncoding(codec = "h265"))
                .videoCodec,
        )
    }

    @Test
    fun `non-positive numbers are ignored`() {
        assertEquals(
            camera,
            videoCaptureOptions(camera, NativeVideoEncoding(width = 0, height = -1, frameRate = 0)),
        )
        assertEquals(
            cameraPublish,
            videoPublishDefaults(cameraPublish, camera.captureParams, NativeVideoEncoding(maxBitrate = 0)),
        )
    }

    @Test
    fun `a screen box keeps the display aspect in either orientation`() {
        val box = NativeVideoEncoding(width = 1920, height = 1080, frameRate = 15)
        assertEquals(
            box.copy(width = 1920, height = 864),
            fitScreenEncoding(box, displayWidth = 2400, displayHeight = 1080),
        )
        assertEquals(
            box.copy(width = 1920, height = 864),
            fitScreenEncoding(box, displayWidth = 1080, displayHeight = 2400),
        )
    }

    @Test
    fun `a single screen dimension bounds the long side`() {
        assertEquals(
            NativeVideoEncoding(width = 1280, height = 576),
            fitScreenEncoding(NativeVideoEncoding(width = 1280), 2400, 1080),
        )
    }

    @Test
    fun `a screen box larger than the display never upscales`() {
        assertEquals(
            NativeVideoEncoding(width = 2400, height = 1080),
            fitScreenEncoding(NativeVideoEncoding(width = 3840, height = 2160), 1080, 2400),
        )
    }

    @Test
    fun `a screen preference without dimensions is left alone`() {
        val preference = NativeVideoEncoding(frameRate = 30, codec = "vp9")
        assertSame(preference, fitScreenEncoding(preference, 2400, 1080))
    }
}
