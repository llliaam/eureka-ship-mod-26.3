package org.valkyrienskies.mod.mixin.feature.teleport_reconnected_player_to_ship;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.config.PrepareSpawnTask;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.common.util.ReconnectedPlayerPosition;

/**
 * The chunks around a joining player are loaded before the player exists, load the ones around their ship.
 */
@Mixin(PrepareSpawnTask.class)
public class MixinPrepareSpawnTask {

    @ModifyExpressionValue(
        method = "start",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer$SavedPosition;position()Ljava/util/Optional;")
    )
    private Optional<Vec3> useShipPosition(final Optional<Vec3> savedPosition,
        @Local(ordinal = 0) final Optional<ValueInput> loadedData, @Local final ServerLevel spawnLevel) {
        return loadedData.map(input -> ReconnectedPlayerPosition.get(input, spawnLevel)).or(() -> savedPosition);
    }
}
