package dev.multision.immersivereplay.mixin.mc;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lerpSteps") int immersiveReplay$getLerpSteps();
    @Accessor("lerpSteps") void immersiveReplay$setLerpSteps(int steps);
    @Accessor("lerpX") double immersiveReplay$getLerpX();
    @Accessor("lerpY") double immersiveReplay$getLerpY();
    @Accessor("lerpZ") double immersiveReplay$getLerpZ();
    @Accessor("lerpYRot") double immersiveReplay$getLerpYRot();
    @Accessor("lerpXRot") double immersiveReplay$getLerpXRot();
}
