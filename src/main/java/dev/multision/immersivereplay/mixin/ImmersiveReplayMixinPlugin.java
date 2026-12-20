package dev.multision.immersivereplay.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class ImmersiveReplayMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LogManager.getLogger("ImmersiveReplay");
    private static final boolean DISABLED = Boolean.getBoolean("immersive_replay.disable");
    /** For reproducing the unpatched Forge start-up crash; see {@link #dropConflictingReplayParticleMixin()}. */
    private static final boolean KEEP_PARTICLE_MIXIN = Boolean.getBoolean("immersive_replay.keepReplayParticleMixin");

    /** Replay Mod's mixin config and the one mixin in it that cannot coexist with Immersive Portals on Forge. */
    private static final String REPLAY_RENDER_CONFIG = "mixins.render.replaymod.json";
    private static final String REPLAY_PARTICLE_MIXIN = "MixinParticleManager";

    @Override
    public void onLoad(String mixinPackage) {
        if (!KEEP_PARTICLE_MIXIN && isForge()) {
            dropConflictingReplayParticleMixin();
        }
    }

    private static boolean isForge() {
        return ImmersiveReplayMixinPlugin.class.getClassLoader()
                .getResource("net/minecraftforge/fml/loading/FMLLoader.class") != null;
    }

    /**
     * Replay Mod and Immersive Portals both {@code @Redirect} the same call in the particle renderer. Only one
     * redirect can win. On Fabric, Immersive Portals' is applied first and Replay Mod's is skipped with a warning.
     * With the Forge ports the order is the other way round, Immersive Portals' redirect is the one skipped, and
     * because Immersive Portals marks it as required the game crashes while starting ("Critical injection
     * failure: Redirector redirectBuildGeometry").
     *
     * <p>This reproduces the Fabric outcome: Replay Mod's particle mixin, whose only content is that redirect
     * (camera-facing particles in omnidirectional export), is taken out of its config before the config is
     * prepared. Mixin has no public API for that, so this reaches into the config object; if that fails the
     * error is logged and the crash described above will follow.
     */
    private static void dropConflictingReplayParticleMixin() {
        try {
            boolean found = false;
            for (Object config : unpreparedConfigs()) {
                if (!(config instanceof IMixinConfig named) || !REPLAY_RENDER_CONFIG.equals(named.getName())) {
                    continue;
                }
                found = true;
                boolean removed = false;
                for (String fieldName : new String[]{"mixinClasses", "mixinClassesClient"}) {
                    Field field = config.getClass().getDeclaredField(fieldName);
                    field.setAccessible(true);
                    Object value = field.get(config);
                    if (value instanceof List<?> list) {
                        removed |= list.removeIf(REPLAY_PARTICLE_MIXIN::equals);
                    }
                }
                if (removed) {
                    LOGGER.info("Removed Replay Mod's {} from {}: it conflicts with Immersive Portals' particle "
                            + "mixin (omnidirectional exports lose camera-facing particles, as on Fabric)",
                            REPLAY_PARTICLE_MIXIN, REPLAY_RENDER_CONFIG);
                } else {
                    LOGGER.warn("{} has no {}; nothing removed", REPLAY_RENDER_CONFIG, REPLAY_PARTICLE_MIXIN);
                }
            }
            if (!found) {
                LOGGER.warn("Mixin config {} not found among the configs not yet prepared; if the game crashes "
                        + "with 'Redirector redirectBuildGeometry', this is why", REPLAY_RENDER_CONFIG);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("Could not remove Replay Mod's conflicting particle mixin; expect a crash with "
                    + "'Redirector redirectBuildGeometry'", e);
        }
    }

    /** Mixin configs that have been registered but whose mixin lists have not been read yet. */
    private static Collection<Object> unpreparedConfigs() throws ReflectiveOperationException {
        List<Object> result = new ArrayList<>();
        // not selected yet
        for (var handle : Mixins.getConfigs()) {
            result.add(handle.getConfig());
        }
        // selected in this pass before our own config, not prepared yet
        Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
        if (transformer != null) {
            Field processorField = transformer.getClass().getDeclaredField("processor");
            processorField.setAccessible(true);
            Object processor = processorField.get(transformer);
            Field pendingField = processor.getClass().getDeclaredField("pendingConfigs");
            pendingField.setAccessible(true);
            Object pending = pendingField.get(processor);
            if (pending instanceof Collection<?> collection) {
                result.addAll(collection);
            }
        }
        return result;
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return !DISABLED; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String t, ClassNode c, String m, IMixinInfo i) {}
    @Override public void postApply(String t, ClassNode c, String m, IMixinInfo i) {}
}
