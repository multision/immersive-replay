package dev.multision.immersivereplay.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecordedPlayerDimensionTest {
    private static final String OW = "minecraft:overworld", NETHER = "minecraft:the_nether";

    @Test
    void vanillaServerRecordingIsLeftAlone() {
        RecordedPlayerDimension s = new RecordedPlayerDimension();
        s.onLoginOrRespawn(OW);
        assertNull(s.redirectTarget());
        s.onLoginOrRespawn(NETHER);
        assertNull(s.redirectTarget());
    }

    @Test
    void markerFollowsPortalCrossingAndReturn() {
        RecordedPlayerDimension s = new RecordedPlayerDimension();
        s.onDimensionSync();
        s.onLoginOrRespawn(OW);
        s.onMarker(OW);
        assertEquals(OW, s.redirectTarget());
        s.onMarker(NETHER);
        assertEquals(NETHER, s.redirectTarget());
        s.onMarker(OW);
        assertEquals(OW, s.redirectTarget());
        assertTrue(s.isAddonRecording());
    }

    @Test
    void staleServerConfirmIsIgnoredOnceMarkersExist() {
        RecordedPlayerDimension s = new RecordedPlayerDimension();
        s.onDimensionSync();
        s.onLoginOrRespawn(OW);
        s.onMarker(OW);
        s.onMarker(NETHER);
        s.onMarker(OW);                    // crossed back before the server confirmed the first crossing
        s.onLegacyTeleportConfirm(NETHER); // late confirm of the first crossing
        assertEquals(OW, s.redirectTarget());
    }

    @Test
    void legacyRecordingFallsBackToServerConfirm() {
        RecordedPlayerDimension s = new RecordedPlayerDimension();
        s.onDimensionSync();
        s.onLoginOrRespawn(OW);
        s.onLegacyTeleportConfirm(NETHER);
        assertEquals(NETHER, s.redirectTarget());
        assertFalse(s.isAddonRecording());
    }

    @Test
    void vanillaRespawnOverridesMarker() {
        RecordedPlayerDimension s = new RecordedPlayerDimension();
        s.onDimensionSync();
        s.onLoginOrRespawn(OW);
        s.onMarker(NETHER);
        s.onLoginOrRespawn("minecraft:the_end");
        assertEquals("minecraft:the_end", s.redirectTarget());
    }

    @Test
    void seekBackwardsReplaysToTheSameState() {
        RecordedPlayerDimension linear = new RecordedPlayerDimension();
        linear.onDimensionSync();
        linear.onLoginOrRespawn(OW);
        linear.onMarker(OW);
        String atT1 = linear.redirectTarget();
        linear.onMarker(NETHER);

        // seek back to T1: Replay Mod restarts the connection and re-sends the prefix
        linear.reset();
        assertNull(linear.redirectTarget());
        linear.onDimensionSync();
        linear.onLoginOrRespawn(OW);
        linear.onMarker(OW);
        assertEquals(atT1, linear.redirectTarget());
    }
}
