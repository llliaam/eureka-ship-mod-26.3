package org.valkyrienskies.mod.mixin.feature.ai.node_evaluator;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.SwimNodeEvaluator;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.config.VSGameConfig;

@Mixin(SwimNodeEvaluator.class)
public abstract class SwimNodeEvaluatorMixin extends NodeEvaluator {

    //region Single block obstacle path type
    @Unique
    @Nullable
    private static Level vs$getLevel(final BlockGetter blockGetter) {
        if (blockGetter instanceof PathNavigationRegion) {
            return ((PathNavigationRegionAccessor) blockGetter).getLevel();
        } else if (blockGetter instanceof Level) {
            return (Level) blockGetter;
        }
        return null;
    }

    /**
     * The fluid used to be looked up separately from the block, so it has to ignore the ship block that
     * {@link #getBlockStateRedirectPathType} may have put in place of the world block.
     */
    @WrapOperation(
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;"),
        method = "getPathTypeOfMob"
    )
    private FluidState getFluidStateRedirectPathType(final BlockState instance, final Operation<FluidState> original,
        @Local(argsOnly = true) final PathfindingContext context, @Local final BlockPos.MutableBlockPos blockPos) {

        if (VSGameConfig.SERVER.getAiOnShips()) {
            return context.level().getFluidState(blockPos);
        }

        final FluidState[] fluidState = {original.call(instance)};
        final Level level = vs$getLevel(context.level());

        if (level != null && fluidState[0].isEmpty()) {
            VSGameUtilsKt.transformToNearbyShipsAndWorld(level, blockPos.getX(), blockPos.getY(), blockPos.getZ(), 2,
                (x, y, z) -> {
                    final FluidState tempFluidState = level.getFluidState(BlockPos.containing(x, y, z));
                    if (!tempFluidState.isEmpty()) { // Skip any empty results for the case of intersecting ships
                        fluidState[0] = tempFluidState;
                    }
                });
        }
        return fluidState[0];
    }

    // The block below (ordinal 1) was never replaced by ship blocks, only its pathfindable check was
    @WrapOperation(
        at = {
            @At(value = "INVOKE", ordinal = 0,
                target = "Lnet/minecraft/world/level/pathfinder/PathfindingContext;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),
            @At(value = "INVOKE", ordinal = 2,
                target = "Lnet/minecraft/world/level/pathfinder/PathfindingContext;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
        },
        method = "getPathTypeOfMob"
    )
    private BlockState getBlockStateRedirectPathType(final PathfindingContext instance, final BlockPos blockPos,
        final Operation<BlockState> original) {

        final BlockState[] blockState = {original.call(instance, blockPos)};
        if (instance.level() instanceof PathNavigationRegion && blockState[0].isAir() && VSGameConfig.SERVER.getAiOnShips()) {

            final Level level = vs$getLevel(instance.level());

            VSGameUtilsKt.transformToNearbyShipsAndWorld(level, blockPos.getX(), blockPos.getY(), blockPos.getZ(), 1,
                (x, y, z) -> {
                    final BlockState tempBlockState = level.getBlockState(BlockPos.containing(x, y, z));
                    if (!tempBlockState.isAir()) { // Skip any empty results for the case of intersecting ships
                        blockState[0] = tempBlockState;
                    }
                });
        }
        return blockState[0];
    }

    // 1.20.1 asked the block for its fluid at a position, 26.3 asks the block state itself. Look up the state on the ship.
    @Unique
    private static boolean vs$isPathfindableOnShips(final PathfindingContext context, final BlockPos blockPos,
        final PathComputationType pathComputationType, final Operation<Boolean> original) {

        final boolean[] isPathFindable = {false};
        final Level level = vs$getLevel(context.level());
        if (level != null) {
            VSGameUtilsKt.transformToNearbyShipsAndWorld(level, blockPos.getX(), blockPos.getY(), blockPos.getZ(), 1,
                (x, y, z) -> {
                    final BlockState shipState = level.getBlockState(BlockPos.containing(x, y, z));
                    if (original.call(shipState, pathComputationType)) { // Try to give a true result, not 100% accurate but method expects a single result
                        isPathFindable[0] = true;
                    }
                });
        }
        return isPathFindable[0];
    }

    @WrapOperation(
        at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/block/state/BlockState;isPathfindable(Lnet/minecraft/world/level/pathfinder/PathComputationType;)Z"),
        method = "getPathTypeOfMob"
    )
    private boolean isBelowPathFindableRedirectPathType(final BlockState instance,
        final PathComputationType pathComputationType, final Operation<Boolean> original,
        @Local(argsOnly = true) final PathfindingContext context, @Local final BlockPos.MutableBlockPos blockPos) {

        return original.call(instance, pathComputationType) || VSGameConfig.SERVER.getAiOnShips()
            && vs$isPathfindableOnShips(context, blockPos.below(), pathComputationType, original);
    }

    @WrapOperation(
        at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/world/level/block/state/BlockState;isPathfindable(Lnet/minecraft/world/level/pathfinder/PathComputationType;)Z"),
        method = "getPathTypeOfMob"
    )
    private boolean isPathFindableRedirectPathType(final BlockState instance,
        final PathComputationType pathComputationType, final Operation<Boolean> original,
        @Local(argsOnly = true) final PathfindingContext context, @Local final BlockPos.MutableBlockPos blockPos) {

        return original.call(instance, pathComputationType) || VSGameConfig.SERVER.getAiOnShips()
            && vs$isPathfindableOnShips(context, blockPos, pathComputationType, original);
    }

    //endregion

    @WrapOperation(
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/CollisionGetter;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"),
        method = "findAcceptedNode"
    )
    private FluidState getFluidStateRedirectGetNode(final CollisionGetter instance, final BlockPos blockPos,
        final Operation<FluidState> getFluidState) {
        final FluidState[] fluidState = {getFluidState.call(instance, blockPos)};
        final Level level = vs$getLevel(instance);
        if (!VSGameConfig.SERVER.getAiOnShips()) {
            if (level != null && fluidState[0].isEmpty()) {
                final double origX = blockPos.getX();
                final double origY = blockPos.getY();
                final double origZ = blockPos.getZ();
                VSGameUtilsKt.transformToNearbyShipsAndWorld(level, origX,
                    origY, origZ, 1,
                    (x, y, z) -> {
                        final BlockPos groundPos = BlockPos.containing(x, y, z);
                        final FluidState tempFluidState = getFluidState.call(instance, groundPos);
                        if (!tempFluidState.isEmpty()) { // Skip any empty results for the case of intersecting ships
                            fluidState[0] = tempFluidState;
                        }
                    });
            }
        }
        return fluidState[0];
    }

    // TODO - re-add isFree mixins
}
