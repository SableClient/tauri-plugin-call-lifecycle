package app.tauri.livekit_mobile

import io.livekit.android.e2ee.E2EEState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NativeCallEncryptionStatesTest {
    @Test
    fun `a track that has not reported yet has no wire value`() {
        assertNull(encryptionStateWire(emptyList()))
        assertNull(encryptionStateWire(listOf(E2EEState.NEW)))
    }

    @Test
    fun `a ratcheted key still reads as ok`() {
        assertEquals("ok", encryptionStateWire(listOf(E2EEState.KEY_RATCHETED)))
        assertEquals("ok", encryptionStateWire(listOf(E2EEState.OK, E2EEState.NEW)))
    }

    @Test
    fun `the worst track state wins`() {
        assertEquals(
            "missing_key",
            encryptionStateWire(listOf(E2EEState.OK, E2EEState.MISSING_KEY)),
        )
        assertEquals(
            "decryption_failed",
            encryptionStateWire(listOf(E2EEState.MISSING_KEY, E2EEState.DECRYPTION_FAILED)),
        )
        assertEquals(
            "encryption_failed",
            encryptionStateWire(listOf(E2EEState.DECRYPTION_FAILED, E2EEState.ENCRYPTION_FAILED)),
        )
        assertEquals(
            "internal_error",
            encryptionStateWire(listOf(E2EEState.ENCRYPTION_FAILED, E2EEState.INTERNAL_ERROR)),
        )
    }

    @Test
    fun `states are kept per participant and per track`() {
        val states = NativeCallEncryptionStates()
        states.record("alice", "TR_MIC", E2EEState.OK)
        states.record("alice", "TR_CAM", E2EEState.MISSING_KEY)
        states.record("bob", "TR_MIC", E2EEState.OK)
        states.record(null, "TR_LOCAL", E2EEState.ENCRYPTION_FAILED)
        assertEquals("missing_key", states.wireFor("alice"))
        assertEquals("ok", states.wireFor("bob"))
        assertEquals("encryption_failed", states.wireFor(null))

        states.record("alice", "TR_CAM", E2EEState.OK)
        assertEquals("ok", states.wireFor("alice"))
    }

    @Test
    fun `forgetting a track or the local tracks drops their state`() {
        val states = NativeCallEncryptionStates()
        states.record("alice", "TR_MIC", E2EEState.OK)
        states.record("alice", "TR_CAM", E2EEState.DECRYPTION_FAILED)
        states.record("bob", "TR_MIC", E2EEState.OK)
        states.record(null, "TR_LOCAL", E2EEState.OK)

        states.forget("alice", "TR_CAM")
        assertEquals("ok", states.wireFor("alice"))

        states.forget("alice", "TR_MIC")
        assertNull(states.wireFor("alice"))
        assertEquals("ok", states.wireFor("bob"))

        states.forgetLocal()
        assertNull(states.wireFor(null))
        assertEquals("ok", states.wireFor("bob"))

        states.clear()
        assertNull(states.wireFor("bob"))
    }
}
