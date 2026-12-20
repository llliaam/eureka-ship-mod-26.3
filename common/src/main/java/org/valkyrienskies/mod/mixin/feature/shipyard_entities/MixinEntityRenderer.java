package org.valkyrienskies.mod.mixin.feature.shipyard_entities;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.sugar.Local;
import org.valkyrienskies.mod.mixinducks.client.render.EntityRenderStateDuck;

@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {
    /**
     * Entities are rendered along with their name tags, which is good as the ship transforms are already applied.
     * For readability, however, we want the tags to always be vertically oriented so we negate rotation of the ship.
     * We inject specifically after translation as offsetting the tag vertically in shipspace makes more sense.
     *
     * <p>In 26.3 the translation happens inside SubmitNodeCollector.submitNameTag, as
     * {@code translate(attachment + (0, 0.5, 0))} followed by the camera rotation. Rotating by the inverse ship rotation
     * first and moving the attachment by the ship rotation gives the same pose as rotating after the translation.
     */
    @WrapOperation(
        method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitNameTag(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/phys/Vec3;ILnet/minecraft/network/chat/Component;ZILnet/minecraft/client/renderer/state/level/CameraRenderState;)V"
        )
    )
    private void revertShipRotation(final SubmitNodeCollector instance, final PoseStack poseStack,
        final Vec3 nameTagAttachment, final int offset, final Component name, final boolean seeThrough,
        final int lightCoords, final CameraRenderState camera, final Operation<Void> original,
        @Local(argsOnly = true) final EntityRenderState state) {
        final Quaternionf shipRotation = ((EntityRenderStateDuck) state).vs$getShipRotation();
        if (shipRotation == null || nameTagAttachment == null) {
            original.call(instance, poseStack, nameTagAttachment, offset, name, seeThrough, lightCoords, camera);
            return;
        }
        final Vector3f rotated = shipRotation.transform(new Vector3f(
            (float) nameTagAttachment.x, (float) (nameTagAttachment.y + 0.5), (float) nameTagAttachment.z));
        poseStack.pushPose();
        poseStack.rotate(new Quaternionf(shipRotation).invert());
        original.call(instance, poseStack, new Vec3(rotated.x, rotated.y - 0.5, rotated.z), offset, name, seeThrough,
            lightCoords, camera);
        poseStack.popPose();
    }
}
