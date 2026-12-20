package org.valkyrienskies.mod.mixin.feature.ai.goal.bees;

import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.mod.common.VSGameUtilsKt;

@Mixin(Bee.BeePollinateGoal.class)
public abstract class MixinPollinateGoal {
    @Shadow
    @Final
    Bee this$0;

    /**
     * The vanilla search only covers blocks around the bee in its own space. When it finds nothing, repeat the same
     * search around the position of the bee in the space of every nearby ship.
     */
    @Inject(method = "findNearbyFlower", at = @At("RETURN"), cancellable = true)
    private void preFindNearbyFlower(CallbackInfoReturnable<Optional<BlockPos>> cir) {
        if (cir.getReturnValue().isEmpty()) {
            final Level level = this.this$0.level();
            final BlockPos beePos = this.this$0.blockPosition();

            cir.setReturnValue(
                VSGameUtilsKt.transformToNearbyShipsAndWorld(level, beePos.getX(), beePos.getY(), beePos.getZ(), 5.0)
                    .stream()
                    .map(pos -> BlockPos.containing(pos.x, pos.y, pos.z))
                    // The vanilla search has already covered this position, including its unreachable flower cache
                    .filter(pos -> !pos.equals(beePos))
                    .flatMap(pos -> level.findBlocksInBoxByManhattanDistance(pos, 5)
                        .filterState(Bee::attractsBees).findFirst().stream())
                    .min(Comparator.comparingDouble(pos -> VSGameUtilsKt.squaredDistanceBetweenInclShips(level,
                        beePos.getX(), beePos.getY(), beePos.getZ(), pos.getX(), pos.getY(), pos.getZ())))
            );
        }
    }
}
