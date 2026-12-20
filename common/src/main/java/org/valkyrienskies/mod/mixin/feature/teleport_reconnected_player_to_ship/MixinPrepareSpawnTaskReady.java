package org.valkyrienskies.mod.mixin.feature.teleport_reconnected_player_to_ship;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.mixinducks.feature.teleport_reconnected_player_to_ship.ReconnectedPlayerDuck;

@Mixin(targets = "net.minecraft.server.network.config.PrepareSpawnTask$Ready")
public class MixinPrepareSpawnTaskReady {

    /**
     * Keep the position on the ship, which may have moved since the spawn position was picked.
     */
    @WrapOperation(
        method = "spawn",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;snapTo(Lnet/minecraft/world/phys/Vec3;FF)V")
    )
    private void keepShipPosition(final ServerPlayer player, final Vec3 spawnPosition, final float yRot,
        final float xRot, final Operation<Void> original) {
        final boolean onShip = ((ReconnectedPlayerDuck) player).vs$isReconnectedToShip();
        original.call(player, onShip ? player.position() : spawnPosition, yRot, xRot);
    }
}
