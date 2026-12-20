package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.mixin.mc.LevelRendererAccessor;
import dev.multision.immersivereplay.mixin.mc.SectionOcclusionGraphAccessor;
import net.minecraft.client.renderer.LevelRenderer;

/**
 * Minecraft 1.20.2 and newer: Replay Mod's "force chunk loading" loop runs until the section occlusion graph no
 * longer asks for a full update, a flag only vanilla's own terrain setup clears.
 */
public final class PortalTerrain {
    private PortalTerrain() {}

    public static void clearVanillaBookkeeping(LevelRenderer renderer) {
        ((SectionOcclusionGraphAccessor) ((LevelRendererAccessor) renderer).immersiveReplay$getSectionOcclusionGraph())
                .immersiveReplay$setNeedsFullUpdate(false);
    }

    private static LevelRenderer outerRenderer;

    /**
     * Replay Mod (1.20.2 and newer) walks the renderer's whole section array to force chunks. Immersive Portals
     * only fills that array for a world the camera is really in; for a world that is only seen through portals it
     * stays empty (all null) and Replay Mod's loop crashes on it. So during an export the array of such a world
     * is pointed at the sections around the portal view's camera, which is exactly what vanilla does for the
     * camera's own world.
     */
    public static void beforeForcedLoading(LevelRenderer renderer) {
        if (!qouteall.imm_ptl.core.render.context_management.PortalRendering.isRendering()) {
            outerRenderer = renderer;
            return;
        }
        if (renderer == outerRenderer) {
            return; // the camera's own world seen again through a portal: vanilla keeps its array current
        }
        net.minecraft.client.renderer.ViewArea area = ((SectionOcclusionGraphAccessor)
                ((LevelRendererAccessor) renderer).immersiveReplay$getSectionOcclusionGraph()).immersiveReplay$getViewArea();
        if (area != null) {
            net.minecraft.world.phys.Vec3 camera =
                    net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            area.repositionCamera(camera.x, camera.z);
        }
    }
}
