package app.tauri.livekit_mobile

import io.livekit.android.room.track.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class NativeCallDeafenTest {
    @Test
    fun `deafening unsubscribes microphone and screen share audio`() {
        assertEquals(
            false,
            deafenedSubscription(Track.Source.MICROPHONE, desired = true, deafened = true),
        )
        assertEquals(
            false,
            deafenedSubscription(Track.Source.SCREEN_SHARE_AUDIO, desired = true, deafened = true),
        )
    }

    @Test
    fun `undeafening subscribes them again`() {
        assertEquals(
            true,
            deafenedSubscription(Track.Source.MICROPHONE, desired = false, deafened = false),
        )
        assertEquals(
            true,
            deafenedSubscription(Track.Source.SCREEN_SHARE_AUDIO, desired = false, deafened = false),
        )
    }

    @Test
    fun `a publication already in the wanted state is left alone`() {
        assertNull(deafenedSubscription(Track.Source.MICROPHONE, desired = false, deafened = true))
        assertNull(deafenedSubscription(Track.Source.MICROPHONE, desired = true, deafened = false))
    }

    @Test
    fun `video publications are never touched`() {
        for (source in listOf(Track.Source.CAMERA, Track.Source.SCREEN_SHARE, Track.Source.UNKNOWN)) {
            assertNull(deafenedSubscription(source, desired = true, deafened = true))
            assertNull(deafenedSubscription(source, desired = false, deafened = false))
        }
    }

    @Test
    fun `toIdle clears deafened`() {
        assertFalse(
            NativeCallSnapshot(
                callId = "a",
                connectionState = NativeCallWire.STATE_CONNECTED,
                deafened = true,
            ).toIdle().deafened,
        )
    }
}
