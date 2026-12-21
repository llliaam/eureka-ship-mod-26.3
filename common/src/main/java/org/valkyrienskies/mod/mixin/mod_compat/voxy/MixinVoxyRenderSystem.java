package org.valkyrienskies.mod.mixin.mod_compat.voxy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.mod.compat.SodiumCompat;

/**
 * Voxy draws its distant terrain at the end of every cutout draw of Sodium's chunk renderer. Ships are drawn with that
 * renderer too, with the camera in ship space, so Voxy drew everything again for each ship and moved the center of its
 * render distance to the shipyard and back every frame. Only the draw of the world may trigger it.
 */
@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.VoxyRenderSystem")
public class MixinVoxyRenderSystem {

    @Inject(method = "setupViewport", at = @At("HEAD"), cancellable = true)
    private void vs$skipViewportForShips(final CallbackInfoReturnable<Object> cir) {
        if (SodiumCompat.isDrawingShip()) {
            // Only passed to renderOpaque, which is skipped as well
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "renderOpaque", at = @At("HEAD"), cancellable = true)
    private void vs$skipRenderForShips(final CallbackInfo ci) {
        if (SodiumCompat.isDrawingShip()) {
            ci.cancel();
        }
    }
}
