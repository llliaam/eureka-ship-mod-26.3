package org.valkyrienskies.mod.mixin.mod_compat.voxy;

import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.lwjgl.opengl.GL33C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.mod.compat.SodiumCompat;

/**
 * Voxy draws its distant terrain at the end of every cutout draw of Sodium's chunk renderer. Ships are drawn with that
 * renderer too, with the camera in ship space, so Voxy drew everything again for each ship and moved the center of its
 * render distance to the shipyard and back every frame. Only the draw of the world may trigger it.
 *
 * <p>Voxy also unbinds the samplers of texture units 0 to 11 when it is done. Ships are drawn after that in the same
 * render pass. Minecraft binds the block sampler again for every draw, but Lunar Client skips binds that did not change
 * within a render pass and does not see Voxy's calls. Ships were then drawn without a sampler, which falls back to the
 * linear filtering of the block atlas (blurry blocks with a shader pack). So the samplers are put back after Voxy.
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

    /**
     * The units that Minecraft binds itself (block, overlay and light texture). Iris tracks the samplers of the units
     * after these on its own, and Voxy resets that tracking, so they have to stay unbound.
     */
    @Unique
    private static final int VS$SAMPLER_UNITS = 3;

    @Unique
    private final int[] vs$samplers = new int[VS$SAMPLER_UNITS];

    @Unique
    private boolean vs$samplersSaved = false;

    @Inject(method = "renderOpaque", at = @At("HEAD"))
    private void vs$saveSamplers(final CallbackInfo ci) {
        if (SodiumCompat.isDrawingShip()) {
            return;
        }
        final int activeTexture = GL33C.glGetInteger(GL33C.GL_ACTIVE_TEXTURE);
        for (int unit = 0; unit < VS$SAMPLER_UNITS; unit++) {
            GlStateManager._activeTexture(GL33C.GL_TEXTURE0 + unit);
            this.vs$samplers[unit] = GL33C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
        }
        GlStateManager._activeTexture(activeTexture);
        this.vs$samplersSaved = true;
    }

    @Inject(method = "renderOpaque", at = @At("RETURN"))
    private void vs$restoreSamplers(final CallbackInfo ci) {
        if (!this.vs$samplersSaved) {
            return;
        }
        this.vs$samplersSaved = false;
        for (int unit = 0; unit < VS$SAMPLER_UNITS; unit++) {
            GL33C.glBindSampler(unit, this.vs$samplers[unit]);
        }
    }
}
