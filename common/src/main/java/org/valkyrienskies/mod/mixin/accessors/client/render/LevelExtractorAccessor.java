package org.valkyrienskies.mod.mixin.accessors.client.render;

import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelExtractor.class)
public interface LevelExtractorAccessor {

    @Accessor
    LevelRenderer getLevelRenderer();

    @Accessor
    SectionUpdateTracker getSectionUpdateTracker();
}
