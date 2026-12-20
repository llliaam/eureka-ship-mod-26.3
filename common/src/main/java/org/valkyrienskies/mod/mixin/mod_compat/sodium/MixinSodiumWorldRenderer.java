package org.valkyrienskies.mod.mixin.mod_compat.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.Collection;
import java.util.List;
import java.util.SortedSet;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.mod.common.VSClientGameUtils;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.compat.SodiumCompat;
import org.valkyrienskies.mod.mixinducks.mod_compat.sodium.RenderSectionManagerDuck;

@Mixin(value = SodiumWorldRenderer.class, priority = 1100)
public abstract class MixinSodiumWorldRenderer {

    @Shadow
    private ClientLevel level;

    @Shadow
    private RenderSectionManager renderSectionManager;

    @Unique
    private SortedRenderLists currentRenderLists;

    /**
     * Ship terrain is drawn after each world layer group (1.20.1: after drawChunkLayer, in the Fabric module).
     */
    @Inject(method = "drawChunkLayer", at = @At("TAIL"))
    private void afterChunkLayer(final RenderPass pass, final ChunkSectionLayerGroup group,
        final ChunkRenderMatrices matrices, final double x, final double y, final double z,
        final GpuSampler terrainSampler, final @Nullable OitStage stage, final CallbackInfo ci) {
        SodiumCompat.renderShips((SodiumWorldRenderer) (Object) this, renderSectionManager, group, pass, matrices,
            x, y, z, terrainSampler, stage);
    }

    /**
     * Ship block entities live in the ship render lists. 1.20.1 ran renderBlockEntities again for each ship, which
     * is extractBlockEntities in Sodium 0.9. The global block entities are only extracted once.
     */
    @WrapMethod(method = "extractBlockEntities")
    private void extractShipBlockEntities(final Camera camera, final float tickDelta,
        final Long2ObjectMap<SortedSet<BlockDestructionProgress>> progression,
        final LevelRenderState levelRenderState, final Operation<Void> original) {
        original.call(camera, tickDelta, progression, levelRenderState);

        for (final SortedRenderLists renderLists : ((RenderSectionManagerDuck) this.renderSectionManager)
            .vs_getShipRenderLists().values()) {
            this.currentRenderLists = renderLists;
            try {
                original.call(camera, tickDelta, progression, levelRenderState);
            } finally {
                this.currentRenderLists = null;
            }
        }
    }

    @ModifyExpressionValue(
        method = "extractBlockEntities",
        at = @At(value = "INVOKE",
            target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;getRenderLists()Lnet/caffeinemc/mods/sodium/client/render/chunk/lists/SortedRenderLists;")
    )
    private SortedRenderLists redirectGetRenderLists(final SortedRenderLists original) {
        if (currentRenderLists != null) {
            return currentRenderLists;
        } else {
            return original;
        }
    }

    @ModifyExpressionValue(
        method = "extractBlockEntities",
        at = @At(value = "INVOKE",
            target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;getSectionsWithGlobalEntities()Ljava/util/Collection;")
    )
    private Collection<RenderSection> skipGlobalsForShips(final Collection<RenderSection> original) {
        return currentRenderLists != null ? List.of() : original;
    }

    /**
     * The block breaking overlay of block entities, like the vanilla path in client.renderer.MixinLevelExtractor
     * (1.20.1: the renderBlockEntity translate redirect).
     */
    @WrapOperation(
        method = "extractBlockEntity",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V")
    )
    private void transformShipBlockEntityCrumbling(final PoseStack poseStack, final double x, final double y,
        final double z, final Operation<Void> translate, @Local final BlockPos blockPos,
        @Local(argsOnly = true) final Camera camera) {
        final ClientShip ship = VSGameUtilsKt.getLoadedShipManagingPos(this.level, blockPos);
        if (ship != null) {
            final Vec3 cam = camera.position();
            VSClientGameUtils.transformRenderWithShip(ship.getRenderTransform(), poseStack, blockPos, cam.x, cam.y,
                cam.z);
        } else {
            translate.call(poseStack, x, y, z);
        }
    }

    /**
     * Fix entities in ships not rendering when Sodium is installed
     */
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true)
    private <T extends Entity> void isEntityVisible(final EntityRenderer<T, ?> renderer, final T entity,
        final float partialTicks, final CallbackInfoReturnable<Boolean> cir) {
        if (VSGameUtilsKt.isBlockInShipyard(level, entity.position())) {
            cir.setReturnValue(true);
        }
    }
}
