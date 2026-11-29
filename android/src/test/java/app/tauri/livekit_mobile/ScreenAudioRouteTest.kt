package app.tauri.livekit_mobile

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenAudioRouteTest {
    @Test
    fun `a muted user shares screen audio on its own publication`() {
        val route = screenAudioRoute(microphoneEnabled = false)
        assertFalse(route.recordMicrophone)
        assertTrue(route.microphoneMuted)
        assertFalse(route.screenAudioMuted)
    }

    @Test
    fun `an unmuted user carries screen audio on the microphone`() {
        val route = screenAudioRoute(microphoneEnabled = true)
        assertTrue(route.recordMicrophone)
        assertFalse(route.microphoneMuted)
        assertTrue(route.screenAudioMuted)
    }

    @Test
    fun `the two publications are never both live`() {
        for (enabled in listOf(true, false)) {
            val route = screenAudioRoute(enabled)
            assertTrue(route.microphoneMuted || route.screenAudioMuted)
        }
    }

    @Test
    fun `toIdle clears screen share audio`() {
        assertFalse(
            NativeCallSnapshot(
                callId = "a",
                connectionState = NativeCallWire.STATE_CONNECTED,
                screenShareAudioEnabled = true,
            ).toIdle().screenShareAudioEnabled,
        )
    }
}
