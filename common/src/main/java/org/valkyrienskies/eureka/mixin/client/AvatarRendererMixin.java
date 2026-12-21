package org.valkyrienskies.eureka.mixin.client;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.mod.common.entity.ShipMountingEntity;

/**
 * Players steering at a helm stand instead of sit. The model only sees the render state, so this happens when the state
 * is filled in (1.20.1 did it in {@code PlayerModel.setupAnim}).
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {

    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL")
    )
    private void vs_eureka$standAtHelm(final Avatar avatar, final AvatarRenderState state, final float partialTicks,
        final CallbackInfo info) {
        final Entity vehicle = avatar.getVehicle();
        if (vehicle instanceof ShipMountingEntity) {
            var pos = vehicle.position();
            if (Math.abs((pos.x + .5) % 1.0) < .05 && Math.abs((pos.z + .5) % 1.0) < .05) {
                state.isPassenger = false;
            }
        }
    }

}
