package org.valkyrienskies.mod.mixin.client.renderer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.mod.common.VSClientGameUtils;
import org.valkyrienskies.mod.common.VSGameUtilsKt;

@Mixin(LevelRenderer.class)
public abstract class MixinLevelRenderer {

    /**
     * Places blocks that are drawn one by one at their position on the ship.
     *
     * <p>In 1.20.1 this was done by several mixins: block entities (optifine_vanilla), block damage (fabric
     * client.render), and the block hit outline (client.renderer and hit_outline). In 26.3 each of these methods moves
     * its pose to the block with exactly one {@code translate(double, double, double)}, so one wrap covers all of them.
     */
    @WrapOperation(
        method = {"submitBlockEntities", "submitBlockDestroyAnimation", "submitTransientBlocks", "submitBlockOutline"},
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V")
    )
    private void transformShipBlock(final PoseStack poseStack, final double x, final double y, final double z,
        final Operation<Void> translate, @Local final BlockPos blockPos,
        @Local(argsOnly = true) final LevelRenderState levelRenderState) {
        final ClientShip ship = VSGameUtilsKt.getLoadedShipManagingPos(Minecraft.getInstance().level, blockPos);
        if (ship != null) {
            final Vec3 cam = levelRenderState.cameraRenderState.pos;
            VSClientGameUtils.transformRenderWithShip(ship.getRenderTransform(), poseStack, blockPos, cam.x, cam.y,
                cam.z);
        } else {
            translate.call(poseStack, x, y, z);
        }
    }
}
