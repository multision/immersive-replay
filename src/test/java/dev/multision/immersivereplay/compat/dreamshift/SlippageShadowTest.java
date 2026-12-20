package dev.multision.immersivereplay.compat.dreamshift;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SlippageShadowTest {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String DREAM = "dreamshift:instance_1";
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Test
    void facesAreOnlyExpectedInTheRecordedPlayersDimension() {
        SlippageShadow shadow = new SlippageShadow();
        shadow.onPlayerDimension(OVERWORLD);
        shadow.onSync(OVERWORLD, Map.of(a, "A"));
        assertEquals(List.of("A"), shadow.expectedFor(OVERWORLD));
        assertEquals(List.of(), shadow.expectedFor(DREAM));
    }

    @Test
    void cameraLeavingAndReturningGetsTheSameFacesBack() {
        SlippageShadow shadow = new SlippageShadow();
        shadow.onSync(OVERWORLD, Map.of(a, "A"));
        shadow.expectedFor(DREAM); // camera away
        assertEquals(List.of("A"), shadow.expectedFor(OVERWORLD));
    }

    @Test
    void addUpdateRemove() {
        SlippageShadow shadow = new SlippageShadow();
        shadow.onSync(OVERWORLD, Map.of());
        shadow.onAddOrUpdate(OVERWORLD, a, "A1");
        shadow.onAddOrUpdate(OVERWORLD, b, "B");
        shadow.onAddOrUpdate(OVERWORLD, a, "A2");
        assertEquals(List.of("A2", "B"), shadow.expectedFor(OVERWORLD));
        shadow.onRemove(a);
        assertEquals(List.of("B"), shadow.expectedFor(OVERWORLD));
    }

    @Test
    void recordedPlayerChangingDimensionDropsOldFacesLikeTheLiveClient() {
        SlippageShadow shadow = new SlippageShadow();
        shadow.onSync(OVERWORLD, Map.of(a, "A"));
        shadow.onPlayerDimension(DREAM); // entered the slippage; the face is consumed without a remove packet
        assertEquals(List.of(), shadow.expectedFor(OVERWORLD));
        assertEquals(List.of(), shadow.expectedFor(DREAM));
        shadow.onPlayerDimension(DREAM); // repeated notification changes nothing
        shadow.onAddOrUpdate(DREAM, b, "B");
        assertEquals(List.of("B"), shadow.expectedFor(DREAM));
    }

    @Test
    void resetForgetsEverything() {
        SlippageShadow shadow = new SlippageShadow();
        shadow.onSync(OVERWORLD, Map.of(a, "A"));
        shadow.reset();
        assertEquals(List.of(), shadow.expectedFor(OVERWORLD));
    }
}
