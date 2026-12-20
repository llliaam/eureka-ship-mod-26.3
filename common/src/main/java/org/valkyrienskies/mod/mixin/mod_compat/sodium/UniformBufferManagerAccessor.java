package org.valkyrienskies.mod.mixin.mod_compat.sodium;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(UniformBufferManager.class)
public interface UniformBufferManagerAccessor {
    @Accessor("uniformData")
    GpuBufferSlice vs$getUniformData();

    @Accessor("uniformData")
    void vs$setUniformData(GpuBufferSlice uniformData);

    @Accessor("hasUpdatedThisFrame")
    void vs$setHasUpdatedThisFrame(boolean hasUpdatedThisFrame);
}
