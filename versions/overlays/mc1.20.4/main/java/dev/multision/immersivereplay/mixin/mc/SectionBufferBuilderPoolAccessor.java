package dev.multision.immersivereplay.mixin.mc;

import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Queue;

@Mixin(SectionBufferBuilderPool.class)
public interface SectionBufferBuilderPoolAccessor {
    @Accessor("freeBuffers")
    Queue<SectionBufferBuilderPack> immersiveReplay$getFreeBuffers();
}
