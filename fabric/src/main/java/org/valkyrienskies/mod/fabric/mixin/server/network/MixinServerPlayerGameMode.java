package org.valkyrienskies.mod.fabric.mixin.server.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.common.config.VSGameConfig;

@Mixin(ServerPlayerGameMode.class)
public class MixinServerPlayerGameMode {

    /**
     * Includes ships in server-side distance check when player breaks a block.
     */
    @WrapOperation(
        method = "handleBlockBreakAction",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;isWithinBlockInteractionRange(Lnet/minecraft/core/BlockPos;D)Z")
    )
    public boolean handleBlockBreakAction(final ServerPlayer player, final BlockPos pos, final double buffer,
        final Operation<Boolean> original) {

        if (VSGameConfig.SERVER.getEnableInteractDistanceChecks()) {
            // Ships are included by distance_replace.MixinPlayer
            return original.call(player, pos, buffer);
        } else {
            final double maxRange = player.blockInteractionRange() + buffer;
            return new AABB(pos).distanceToSqr(player.getEyePosition()) < maxRange * maxRange;
        }
    }
}
