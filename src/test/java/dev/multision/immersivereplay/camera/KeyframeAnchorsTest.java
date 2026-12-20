package dev.multision.immersivereplay.camera;

import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KeyframeAnchorsTest {
    @Test
    void roundTripsThroughJson() {
        KeyframeAnchors anchors = new KeyframeAnchors();
        CameraFrame nether = new CameraFrame("minecraft:the_nether", 0, -160, 0);
        anchors.put(0.5, -60, 12, nether);
        anchors.put(0.5, -60, 2, CameraFrame.identity("minecraft:overworld"));

        KeyframeAnchors read = KeyframeAnchors.fromJson(new StringReader(anchors.toJson()));

        assertEquals(2, read.size());
        assertEquals(nether, read.get(0.5, -60, 12));
        assertEquals(CameraFrame.identity("minecraft:overworld"), read.get(0.5, -60, 2));
        assertNull(read.get(1, 2, 3));
    }

    @Test
    void emptyFileIsEmpty() {
        assertEquals(0, KeyframeAnchors.fromJson(new StringReader("")).size());
    }

    @Test
    void otherVersionsAreRejectedInsteadOfMisread() {
        assertThrows(IllegalArgumentException.class,
                () -> KeyframeAnchors.fromJson(new StringReader("{\"version\": 2, \"anchors\": {}}")));
    }
}
