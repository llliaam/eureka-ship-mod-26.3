package org.valkyrienskies.mod.mixin.accessors.client.render;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EntityRenderer.class)
public interface EntityRendererAccessor {

    @Invoker("getBoundingBoxForCulling")
    AABB vs$getBoundingBoxForCulling(Entity entity, float partialTicks);
}
