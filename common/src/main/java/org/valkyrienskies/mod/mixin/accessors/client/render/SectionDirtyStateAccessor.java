package org.valkyrienskies.mod.mixin.accessors.client.render;

import net.minecraft.client.SectionUpdateTracker.SectionDirtyState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SectionDirtyState.class)
public interface SectionDirtyStateAccessor {

    @Invoker("<init>")
    static SectionDirtyState vs$new(final boolean isDirty, final boolean isDirtyFromPlayer, final long sectionNode) {
        throw new AssertionError();
    }
}
