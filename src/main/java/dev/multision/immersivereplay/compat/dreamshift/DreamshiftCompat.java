package dev.multision.immersivereplay.compat.dreamshift;

import dev.multision.immersivereplay.version.Ids;
import dev.multision.immersivereplay.ImmersiveReplay;
import dev.multision.immersivereplay.playback.ReplayState;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Optional integration with Dreamshift (only active when the mod {@code dreamshift} is loaded; everything is
 * looked up reflectively, so the addon has no compile-time or runtime dependency on it).
 * <p>
 * It does one thing: during a replay it keeps Dreamshift's client slippage cache (which drives the wall cutout,
 * the slit overlay and the no-clip opening) equal to what the recording says for the dimension the camera is in.
 * See {@link SlippageShadow}. Nothing server-side is re-run; no slippage, encounter or dimension is generated.
 */
public final class DreamshiftCompat {
    private static final ResourceLocation SYNC = Ids.of("dreamshift", "slippage_sync");
    private static final ResourceLocation ADD_OR_UPDATE = Ids.of("dreamshift", "slippage_add_or_update");
    private static final ResourceLocation REMOVE = Ids.of("dreamshift", "slippage_remove");

    private static final SlippageShadow SHADOW = new SlippageShadow();
    private static boolean active;
    private static Method faceRead;
    private static Method faceDimension;
    private static Method faceId;
    private static Method stateFaces;
    private static Method stateReplaceAll;

    private DreamshiftCompat() {}

    public static void init(boolean dreamshiftLoaded) {
        if (!dreamshiftLoaded) {
            return;
        }
        try {
            Class<?> face = Class.forName("dev.multision.dreamshift.slippage.SlippageFace");
            Class<?> state = Class.forName("dev.multision.dreamshift.client.slippage.ClientSlippageState");
            faceRead = face.getMethod("read", FriendlyByteBuf.class);
            faceDimension = face.getMethod("dimension");
            faceId = face.getMethod("id");
            stateFaces = state.getMethod("faces");
            stateReplaceAll = state.getMethod("replaceAll", ResourceKey.class, Collection.class);
            active = true;
            ImmersiveReplay.LOGGER.info("Dreamshift detected: slippage openings follow the replay camera");
        } catch (ReflectiveOperationException | LinkageError e) {
            ImmersiveReplay.LOGGER.error("Dreamshift is installed but its slippage client classes are not the ones "
                    + "this version of Immersive Replay knows; slippage walls may look wrong in replays when the "
                    + "camera changes dimension", e);
        }
    }

    private static final ResourceLocation ARCHITECTURY_FORGE_CHANNEL = Ids.of("architectury", "network");

    public static void reset() {
        SHADOW.reset();
    }

    public static void onRecordedPlayerDimension(String dimension) {
        if (active) {
            SHADOW.onPlayerDimension(dimension);
        }
    }

    /** Called for every recorded custom payload, on the replay sender thread. The payload itself is not consumed. */
    public static void onReplayPayload(ResourceLocation channel, java.util.function.Supplier<FriendlyByteBuf> content) {
        if (!active) {
            return;
        }
        ResourceLocation id = channel;
        FriendlyByteBuf buf = content.get();
        if (buf == null) {
            return;
        }
        if (id.equals(ARCHITECTURY_FORGE_CHANNEL)) {
            // On Forge, Architectury sends every packet through one channel and puts the real id first.
            try {
                id = buf.readResourceLocation();
            } catch (RuntimeException e) {
                return; // not ours to judge; Architectury's own handler will report it
            }
        }
        if (!id.equals(SYNC) && !id.equals(ADD_OR_UPDATE) && !id.equals(REMOVE)) {
            return;
        }
        try {
            if (id.equals(SYNC)) {
                String dimension = buf.readResourceLocation().toString();
                int count = buf.readVarInt();
                Map<UUID, Object> faces = new LinkedHashMap<>();
                for (int i = 0; i < count; i++) {
                    Object face = faceRead.invoke(null, buf);
                    faces.put((UUID) faceId.invoke(face), face);
                }
                SHADOW.onSync(dimension, faces);
            } else if (id.equals(ADD_OR_UPDATE)) {
                Object face = faceRead.invoke(null, buf);
                ResourceKey<?> dimension = (ResourceKey<?>) faceDimension.invoke(face);
                SHADOW.onAddOrUpdate(dimension.location().toString(), (UUID) faceId.invoke(face), face);
            } else {
                SHADOW.onRemove(buf.readUUID());
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            active = false;
            ImmersiveReplay.LOGGER.error("Could not read a recorded Dreamshift slippage payload ({}); Dreamshift "
                    + "integration is off for this session", id, e);
        }
    }

    public static void onEndClientTick(Minecraft mc) {
        if (!active || mc.level == null || !ReplayState.inReplay()) {
            return;
        }
        ResourceKey<Level> cameraDimension = mc.level.dimension();
        List<Object> expected = SHADOW.expectedFor(cameraDimension.location().toString());
        try {
            Collection<?> actual = (Collection<?>) stateFaces.invoke(null);
            if (actual.size() == expected.size() && new HashSet<Object>(actual).equals(new HashSet<>(expected))) {
                return;
            }
            stateReplaceAll.invoke(null, cameraDimension, expected);
            if (ImmersiveReplay.DEBUG) {
                ImmersiveReplay.LOGGER.info("[debug] Dreamshift slippage cache set to {} face(s) for {}",
                        expected.size(), cameraDimension.location());
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            active = false;
            ImmersiveReplay.LOGGER.error("Could not update Dreamshift's slippage cache; Dreamshift integration is "
                    + "off for this session", e);
        }
    }
}
