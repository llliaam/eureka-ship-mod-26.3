package org.valkyrienskies.mod.mixin.feature.fluid_escaping_ship_config;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.joml.primitives.AABBic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.core.api.ships.Ship;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.config.VSGameConfig;

@Mixin(FlowingFluid.class)
public class MixinFlowingFluid {

    @Unique
    private static boolean vs$isEscapingShip(final Level level, final BlockPos toPos) {
        if (VSGameConfig.SERVER.getPreventFluidEscapingShip()) {
            final Ship ship = VSGameUtilsKt.getShipManagingPos(level, toPos);
            if (ship != null && ship.getShipAABB() != null) {
                final AABBic a = ship.getShipAABB();
                final int x = toPos.getX();
                final int y = toPos.getY();
                final int z = toPos.getZ();

                return x < a.minX() || y < a.minY() || z < a.minZ() || x >= a.maxX() || y >= a.maxY() || z >= a.maxZ();
            }
        }
        return false;
    }

    // 1.20.1 checked both directions in canSpreadTo, which was split up since then
    @WrapOperation(
        method = "spread",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FlowingFluid;canMaybePassThrough(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)Z"
        )
    )
    private boolean beforeSpreadDown(final FlowingFluid instance, final BlockGetter getter, final BlockPos fromPos,
        final BlockState fromState, final Direction direction, final BlockPos toPos, final BlockState toState,
        final FluidState toFluidState, final Operation<Boolean> original,
        @Local(argsOnly = true) final ServerLevel level) {

        return !vs$isEscapingShip(level, toPos)
            && original.call(instance, getter, fromPos, fromState, direction, toPos, toState, toFluidState);
    }

    @WrapOperation(
        method = "spreadToSides",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FlowingFluid;spreadTo(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;)V"
        )
    )
    private void beforeSpreadToSide(final FlowingFluid instance, final LevelAccessor accessor, final BlockPos toPos,
        final BlockState toState, final Direction direction, final FluidState target, final Operation<Void> original,
        @Local(argsOnly = true) final ServerLevel level) {

        if (!vs$isEscapingShip(level, toPos)) {
            original.call(instance, accessor, toPos, toState, direction, target);
        }
    }
}
