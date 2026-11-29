package app.tauri.livekit_mobile

import app.tauri.plugin.JSArray
import app.tauri.plugin.JSObject
import io.livekit.android.room.track.Track

internal data class NativeRemoteParticipant(
    val identity: String,
    val camera: Camera? = null,
    val screenShare: ScreenShare? = null,
    val screenShareAudio: Microphone? = null,
    val microphone: Microphone? = null,
    val connectionQuality: String? = null,
    val speaking: Boolean = false,
    val encryptionState: String? = null,
) {
    val publishes: Boolean
        get() = camera != null || screenShare != null || screenShareAudio != null || microphone != null

    internal data class Camera(
        val sid: String,
        val muted: Boolean,
        val subscribed: Boolean,
    )

    internal data class ScreenShare(
        val sid: String,
        val muted: Boolean,
        val subscribed: Boolean,
    )

    internal data class Microphone(
        val sid: String,
        val muted: Boolean,
        val subscribed: Boolean,
    )
}

/**
 * Authoritative native-room snapshot. Pure immutable data; the controller owns
 * all mutation and the revision counter on its single dispatcher.
 */
internal data class NativeCallSnapshot(
    val revision: Long = 0L,
    val callId: String? = null,
    val connectionState: String = NativeCallWire.STATE_IDLE,
    val microphoneEnabled: Boolean = false,
    val cameraEnabled: Boolean = false,
    val screenShareEnabled: Boolean = false,
    val participantCount: Int = 0,
    val remoteParticipants: List<NativeRemoteParticipant> = emptyList(),
    val lastErrorCode: String? = null,
    val localConnectionQuality: String? = null,
    val subscriberBackends: List<String> = emptyList(),
    val localSpeaking: Boolean = false,
    val localEncryptionState: String? = null,
    val deafened: Boolean = false,
    val screenShareAudioEnabled: Boolean = false,
) {
    /** True while a connect is in flight or a room is up. */
    val isActive: Boolean
        get() = callId != null && connectionState in ACTIVE_STATES

    /** Idle view of this snapshot; the controller re-applies the revision bump. */
    fun toIdle(): NativeCallSnapshot =
        copy(
            callId = null,
            connectionState = NativeCallWire.STATE_IDLE,
            microphoneEnabled = false,
            cameraEnabled = false,
            screenShareEnabled = false,
            participantCount = 0,
            remoteParticipants = emptyList(),
            lastErrorCode = null,
            localConnectionQuality = null,
            subscriberBackends = emptyList(),
            localSpeaking = false,
            localEncryptionState = null,
            deafened = false,
            screenShareAudioEnabled = false,
        )

    companion object {
        private val ACTIVE_STATES =
            setOf(
                NativeCallWire.STATE_CONNECTING,
                NativeCallWire.STATE_CONNECTED,
                NativeCallWire.STATE_RECONNECTING,
            )
    }
}

/** A participant can be in several rooms of a call and publishes in one, so
 * the entry with publications wins; the earlier room wins a tie. */
internal fun mergeRemoteParticipants(
    rooms: List<List<NativeRemoteParticipant>>,
): List<NativeRemoteParticipant> {
    val merged = mutableMapOf<String, NativeRemoteParticipant>()
    for (participant in rooms.flatten()) {
        val seen = merged[participant.identity]
        if (seen != null && (seen.publishes || !participant.publishes)) continue
        merged[participant.identity] = participant
    }
    return merged.values.sortedBy { it.identity }
}

internal fun deafenedSubscription(source: Track.Source, desired: Boolean, deafened: Boolean): Boolean? =
    when {
        source != Track.Source.MICROPHONE && source != Track.Source.SCREEN_SHARE_AUDIO -> null
        desired != deafened -> null
        else -> !deafened
    }

internal data class ScreenAudioRoute(
    val recordMicrophone: Boolean,
    val microphoneMuted: Boolean,
    val screenAudioMuted: Boolean,
)

internal fun screenAudioRoute(microphoneEnabled: Boolean): ScreenAudioRoute =
    ScreenAudioRoute(
        recordMicrophone = microphoneEnabled,
        microphoneMuted = !microphoneEnabled,
        screenAudioMuted = microphoneEnabled,
    )

internal fun JSObject.putSubscriberBackends(ids: List<String>) {
    if (ids.isNotEmpty()) put("subscriberBackends", JSArray(ids))
}
