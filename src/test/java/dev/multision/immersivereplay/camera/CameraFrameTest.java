package dev.multision.immersivereplay.camera;

import org.junit.jupiter.api.Test;



import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.*;

class CameraFrameTest {
    private static final String OW = "minecraft:overworld", NETHER = "minecraft:the_nether";

    @Test
    void pathSpaceStaysContinuousThroughAPortal() {
        CameraFrame f = CameraFrame.identity(OW);
        // camera at the portal plane, IP teleports it 160 blocks up into the nether
        double[] before = {0.5, -60, 6.0};
        double[] after = {0.5, 100, 6.0};
        double[] pathBefore = f.toPath(before[0], before[1], before[2]);
        CameraFrame g = f.afterPortal(NETHER, before, after);
        double[] pathAfter = g.toPath(after[0], after[1], after[2]);
        assertArrayEquals(pathBefore, pathAfter, 1e-9);
        assertEquals(NETHER, g.dimension());
        // one block further along the path is one block further in the nether
        assertArrayEquals(new double[]{0.5, 100, 7.0}, g.toReal(0.5, -60, 7.0), 1e-9);
    }

    @Test
    void crossingAndReturningRestoresTheOriginalFrame() {
        CameraFrame f = CameraFrame.identity(OW);
        CameraFrame g = f.afterPortal(NETHER, new double[]{0.5, -60, 6}, new double[]{0.5, 100, 6});
        CameraFrame h = g.afterPortal(OW, new double[]{0.5, 100, 6}, new double[]{0.5, -60, 6});
        assertTrue(h.sameFrame(f));
        assertTrue(h.isIdentity());
        assertFalse(g.sameFrame(f));
    }

    @Test
    void sameDimensionPortalOnlyChangesTheOffset() {
        CameraFrame f = CameraFrame.identity(OW);
        CameraFrame g = f.afterPortal(OW, new double[]{6, -60, 0.5}, new double[]{40.5, -60, 0.5});
        assertEquals(OW, g.dimension());
        assertFalse(g.sameFrame(f));
        assertArrayEquals(new double[]{41.5, -60, 0.5}, g.toReal(7, -60, 0.5), 1e-9);
    }

    @Test
    void anchorsRoundTripAndAreKeyedByExactPosition() {
        KeyframeAnchors a = new KeyframeAnchors();
        CameraFrame g = CameraFrame.identity(OW).afterPortal(NETHER, new double[]{0.5, -60, 6}, new double[]{0.5, 100, 6});
        a.put(0.5, -60, 9, g);
        KeyframeAnchors b = KeyframeAnchors.fromJson(new StringReader(a.toJson()));
        assertTrue(b.get(0.5, -60, 9).sameFrame(g));
        assertNull(b.get(0.5, -60, 9.0000001));
    }

    @Test
    void newerAnchorFormatIsRejectedNotMisread() {
        assertThrows(IllegalArgumentException.class,
                () -> KeyframeAnchors.fromJson(new StringReader("{\"version\": 99, \"anchors\": {}}")));
    }

    @Test
    void cutOnlyWhenKeyframeIsNotReachableThroughThePortalJustCrossed() {
        CameraFrame overworld = CameraFrame.identity("minecraft:overworld");
        CameraFrame behindPortal = new CameraFrame("minecraft:the_nether", 0, -160, 0);

        // start of playback with the camera elsewhere: cut
        assertTrue(CameraFrame.needsCut(overworld, behindPortal, null));
        // camera already where the keyframe was made
        assertFalse(CameraFrame.needsCut(behindPortal, behindPortal, overworld));
        // three keyframes placed in the overworld, portal crossed between the first two: no cut at the second
        assertFalse(CameraFrame.needsCut(behindPortal, overworld, overworld));
        // keyframe made after flying through a portal that the camera did not cross this time: cut
        assertTrue(CameraFrame.needsCut(overworld, behindPortal, overworld));
    }
}
