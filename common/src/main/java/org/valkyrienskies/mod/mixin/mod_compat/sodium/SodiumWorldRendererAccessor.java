package org.valkyrienskies.mod.mixin.mod_compat.sodium;

import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SodiumWorldRenderer.class)
public interface SodiumWorldRendererAccessor {
    @Accessor("uniformBufferManager")
    UniformBufferManager vs$getUniformBufferManager();

    @Accessor("lastFogParameters")
    FogParameters vs$getLastFogParameters();

    @Accessor("useTranslucencySorting")
    boolean vs$getUseTranslucencySorting();
}
