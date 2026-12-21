package org.valkyrienskies.eureka.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.eureka.block.RemovalListener;

/**
 * Calls {@link RemovalListener} where 1.20.1 called {@code BlockState.onRemove}: after the section changed and before
 * the check that leads to {@code onPlace}.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {

    @Shadow
    @Final
    Level level;

    @Inject(
        method = "setBlockState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;",
            ordinal = 0
        )
    )
    private void vs_eureka$onRemove(final BlockPos pos, final BlockState state, final int flags,
        final CallbackInfoReturnable<BlockState> cir, @Local(ordinal = 1) final BlockState oldState) {
        if (this.level instanceof ServerLevel serverLevel && oldState.getBlock() instanceof RemovalListener listener) {
            listener.onRemoved(oldState, serverLevel, pos, state);
        }
    }
}
