package org.valkyrienskies.mod.mixin.feature.tick_ship_chunks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.util.List;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.core.api.ships.ServerShip;
import org.valkyrienskies.mod.common.VSGameUtilsKt;

/**
 * These methods fix random ticking and natural spawning on ship chunks
 */
@Mixin(ChunkMap.class)
public abstract class MixinChunkMap {

    @Shadow
    @Final
    private ServerLevel level;

    @Shadow
    private volatile Long2ObjectLinkedOpenHashMap<ChunkHolder> visibleChunkMap;

    @WrapOperation(
        method = "playerIsCloseEnoughForSpawning",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ChunkMap;euclideanDistanceSquared(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/phys/Vec3;)D")
    )
    private double preDistanceToSqr(final ChunkPos chunkPos, final Vec3 pos, final Operation<Double> original) {
        final double d = chunkPos.x() * 16 + 8;
        final double e = chunkPos.z() * 16 + 8;
        return VSGameUtilsKt.squaredDistanceBetweenInclShips(level, pos.x, 0, pos.z, d, 0, e);
    }

    @Inject(method = "anyPlayerCloseEnoughForSpawning", at = @At("RETURN"), cancellable = true)
    void noPlayersCloseForSpawning(final ChunkPos chunkPos, final CallbackInfoReturnable<Boolean> cir) {
        if (VSGameUtilsKt.isChunkInShipyard(level, chunkPos.x(), chunkPos.z())) {
            if (!cir.getReturnValue()) {
                final ServerShip ship = VSGameUtilsKt.getShipObjectWorld(level).getLoadedShips()
                    .getByChunkPos(chunkPos.x(), chunkPos.z(), VSGameUtilsKt.getDimensionId(level));
                if (ship != null) {
                    cir.setReturnValue(true);
                }
            }
        }
    }

    /**
     * Spawning only looks at the chunks around players now, instead of testing every ticking chunk with
     * anyPlayerCloseEnoughForSpawning, so the chunks of loaded ships have to be added.
     */
    @Inject(method = "collectSpawningChunks", at = @At("TAIL"))
    private void collectShipChunks(final List<LevelChunk> output, final CallbackInfo ci) {
        final String dimensionId = VSGameUtilsKt.getDimensionId(level);
        for (final ServerShip ship : VSGameUtilsKt.getShipObjectWorld(level).getLoadedShips()) {
            if (!ship.getChunkClaimDimension().equals(dimensionId)) continue;

            ship.getActiveChunksSet().forEach((x, z) -> {
                final ChunkHolder holder = visibleChunkMap.get(ChunkPos.pack(x, z));
                final LevelChunk chunk = holder == null ? null : holder.getTickingChunk();
                if (chunk != null) {
                    output.add(chunk);
                }
            });
        }
    }
}
