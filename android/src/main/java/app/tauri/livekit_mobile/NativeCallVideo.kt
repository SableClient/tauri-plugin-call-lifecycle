package app.tauri.livekit_mobile

import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.VideoCaptureParameter
import io.livekit.android.room.track.VideoEncoding
import kotlin.math.roundToInt

internal data class NativeVideoEncoding(
    val width: Int? = null,
    val height: Int? = null,
    val frameRate: Int? = null,
    val maxBitrate: Int? = null,
    val codec: String? = null,
    val simulcast: Boolean? = null,
)

internal data class NativeVideoPreferences(
    val camera: NativeVideoEncoding? = null,
    val screen: NativeVideoEncoding? = null,
)

private val VIDEO_CODECS = setOf("vp8", "vp9", "h264", "av1")

private fun Int?.positive(): Int? = this?.takeIf { it > 0 }

internal fun fitScreenEncoding(
    encoding: NativeVideoEncoding,
    displayWidth: Int,
    displayHeight: Int,
): NativeVideoEncoding {
    val width = encoding.width.positive()
    val height = encoding.height.positive()
    if (width == null && height == null) return encoding
    val long = maxOf(displayWidth, displayHeight)
    val short = minOf(displayWidth, displayHeight)
    if (short <= 0) return encoding.copy(width = null, height = null)
    val boundLong = maxOf(width ?: 0, height ?: 0)
    val boundShort = if (width != null && height != null) minOf(width, height) else Int.MAX_VALUE
    val scale = minOf(1.0, boundLong.toDouble() / long, boundShort.toDouble() / short)
    return encoding.copy(width = (long * scale).roundToInt(), height = (short * scale).roundToInt())
}

internal fun videoCaptureOptions(
    base: LocalVideoTrackOptions,
    preference: NativeVideoEncoding?,
): LocalVideoTrackOptions {
    if (preference == null) return base
    val params = base.captureParams
    return base.copy(
        captureParams =
            params.copy(
                width = preference.width.positive() ?: params.width,
                height = preference.height.positive() ?: params.height,
                maxFps = preference.frameRate.positive() ?: params.maxFps,
            ),
    )
}

internal fun videoPublishDefaults(
    base: VideoTrackPublishDefaults,
    capture: VideoCaptureParameter,
    preference: NativeVideoEncoding?,
): VideoTrackPublishDefaults {
    if (preference == null) return base
    val maxBitrate = preference.maxBitrate.positive()
    val frameRate = preference.frameRate.positive()
    val bitrate = maxBitrate ?: base.videoEncoding?.maxBitrate
    val encoding =
        if (bitrate == null || (maxBitrate == null && frameRate == null)) {
            base.videoEncoding
        } else {
            VideoEncoding(bitrate, frameRate ?: base.videoEncoding?.maxFps ?: capture.maxFps)
        }
    return base.copy(
        videoEncoding = encoding,
        videoCodec = preference.codec?.lowercase()?.takeIf { it in VIDEO_CODECS } ?: base.videoCodec,
        simulcast = preference.simulcast ?: base.simulcast,
    )
}
