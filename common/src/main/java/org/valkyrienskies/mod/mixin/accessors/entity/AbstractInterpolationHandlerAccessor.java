package org.valkyrienskies.mod.mixin.accessors.entity;

import net.minecraft.world.entity.AbstractInterpolationHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractInterpolationHandler.class)
public interface AbstractInterpolationHandlerAccessor {

    @Accessor
    int getInterpolationSteps();

    @Accessor
    void setInterpolationSteps(int interpolationSteps);
}
