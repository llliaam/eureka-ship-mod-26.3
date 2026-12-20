package org.valkyrienskies.mod.mixin.mod_compat.vanilla_renderer;

import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.mod.mixinducks.client.render.RenderSectionDuck;

@Mixin(RenderSection.class)
public class MixinRenderSection implements RenderSectionDuck {

    @Shadow
    @Final
    public int index;

    @Unique
    private volatile @Nullable ClientShip vs$ship;

    @Override
    public @Nullable ClientShip vs$getShip() {
        return vs$ship;
    }

    @Override
    public void vs$setShip(final @Nullable ClientShip ship) {
        this.vs$ship = ship;
    }

    /**
     * 1.20.1 had no chunk fade-in. Ship sections are created by VS (with index -1) and are always fully visible, so
     * ships don't fade in again every time their render sections are recreated.
     */
    @Inject(method = "getVisibility", at = @At("HEAD"), cancellable = true)
    private void shipSectionsAreAlwaysVisible(final long now, final long fadeDuration,
        final CallbackInfoReturnable<Float> cir) {
        if (this.index < 0) {
            cir.setReturnValue(1.0F);
        }
    }
}
