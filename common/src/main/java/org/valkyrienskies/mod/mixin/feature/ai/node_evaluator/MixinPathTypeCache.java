package org.valkyrienskies.mod.mixin.feature.ai.node_evaluator;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathTypeCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.mod.common.config.VSGameConfig;

@Mixin(PathTypeCache.class)
public class MixinPathTypeCache {
    /**
     * The cache is only invalidated by block changes, but {@link WalkNodeEvaluatorMixin} makes path types depend on
     * the ships around the position, which move without changing any block. 1.20.1 had no such cache.
     */
    @Inject(method = "getOrCompute", at = @At("HEAD"), cancellable = true)
    private void skipCacheWithShips(final BlockGetter level, final BlockPos pos,
        final CallbackInfoReturnable<PathType> cir) {
        if (level instanceof PathNavigationRegion && VSGameConfig.SERVER.getAiOnShips()) {
            cir.setReturnValue(WalkNodeEvaluatorAccessor.callGetPathTypeFromState(level, pos));
        }
    }
}
