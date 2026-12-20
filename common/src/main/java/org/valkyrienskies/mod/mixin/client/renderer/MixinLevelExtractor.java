package org.valkyrienskies.mod.mixin.client.renderer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.mod.common.VSClientGameUtils;
import org.valkyrienskies.mod.common.VSGameUtilsKt;

@Mixin(LevelExtractor.class)
public class MixinLevelExtractor {

    @Shadow
    private @Nullable ClientLevel level;

    /**
     * @reason This mixin forces the game to always render block damage (1.20.1: in renderLevel).
     */
    @ModifyConstant(
        method = "extractBlockDestroyAnimation",
        constant = @Constant(doubleValue = 1024.0)
    )
    private double disableBlockDamageDistanceCheck(final double originalBlockDamageDistanceConstant) {
        return Double.MAX_VALUE;
    }

    /**
     * If an entity, for example an arrow stuck on a ship, is attached outside the border of the ship's chunk claim,
     * it won't be rendered because the chunk isn't compiled.
     * This injector bypasses that if the entity is in shipyard next to the compiled chunk.
     */
    @WrapOperation(
        method = "isEntityVisible",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiledAndVisible(Lnet/minecraft/core/BlockPos;J)Z")
    )
    private boolean isInShipyardBorder(final LevelRenderer instance, final BlockPos blockPos,
        final long chunkFadeDuration, final Operation<Boolean> original) {
        if (original.call(instance, blockPos, chunkFadeDuration)) return true;
        if (this.level != null && VSGameUtilsKt.isBlockInShipyard(this.level, blockPos)) {
            final BlockPos blockPos1 = blockPos.offset(-1, -1, -1);
            final BlockPos blockPos2 = blockPos.offset(1, 1, 1);
            for (final BlockPos neighbor : BlockPos.betweenClosed(blockPos1, blockPos2)) {
                if (original.call(instance, neighbor, chunkFadeDuration)) return true;
            }
        }
        return false;
    }

    /**
     * The block breaking overlay of block entities is placed here since 1.21.9, move it with the ship.
     */
    @WrapOperation(
        method = "extractVisibleBlockEntities",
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
}
