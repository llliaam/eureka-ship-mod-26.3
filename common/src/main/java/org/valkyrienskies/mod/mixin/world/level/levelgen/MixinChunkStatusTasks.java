package org.valkyrienskies.mod.mixin.world.level.levelgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.mod.common.VS2ChunkAllocator;

/**
 * Leaves the chunks in the shipyard empty.
 */
@Mixin(ChunkStatusTasks.class)
public class MixinChunkStatusTasks {

    // STRUCTURE_STARTS, createStructures
    // Here we use a WrapOp target instead of cancelling because the method also calls some ServerLevel things, presumably necessary.
    @WrapOperation(method = "generateStructureStarts", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createStructures(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/resources/ResourceKey;)V"))
    private static void skipCreateStructures(ChunkGenerator instance, RegistryAccess registryAccess,
        ChunkGeneratorStructureState chunkGeneratorStructureState, StructureManager structureManager,
        ChunkAccess chunkAccess, StructureTemplateManager structureTemplateManager, ResourceKey<Level> dimension,
        Operation<Void> original) {
        ChunkPos cp = chunkAccess.getPos();
        if (!VS2ChunkAllocator.INSTANCE.isChunkInShipyardCompanion(cp.x(), cp.z())) original.call(instance, registryAccess, chunkGeneratorStructureState, structureManager, chunkAccess, structureTemplateManager, dimension);
    }

    @Inject(
        method = {
            "generateStructureReferences", // STRUCTURE_REFERENCES, createReferences
            "buildTerrain", // noise, surface and carvers, including the bedrock retrogen
            "generateFeatures", // FEATURES, applyBiomeDecoration
            "generateSpawn", // SPAWN, spawnOriginalMobs
        },
        at = @At("HEAD"), cancellable = true
    )
    private static void skipStage(WorldGenContext context, ChunkStep step, StaticCache2D<GenerationChunkHolder> chunks,
        ChunkAccess chunkAccess, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
        ChunkPos cp = chunkAccess.getPos();
        if (VS2ChunkAllocator.INSTANCE.isChunkInShipyardCompanion(cp.x(), cp.z())) cir.setReturnValue(CompletableFuture.completedFuture(chunkAccess));
    }
}
