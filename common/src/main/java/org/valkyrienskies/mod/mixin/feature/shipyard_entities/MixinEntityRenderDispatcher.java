package org.valkyrienskies.mod.mixin.feature.shipyard_entities;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.primitives.AABBd;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.core.api.ships.properties.ShipTransform;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.entity.ShipMountedToData;
import org.valkyrienskies.mod.common.entity.handling.VSEntityManager;
import org.valkyrienskies.mod.common.util.VectorConversionsMCKt;
import org.valkyrienskies.mod.mixin.accessors.client.render.EntityRendererAccessor;
import org.valkyrienskies.mod.mixinducks.client.render.EntityRenderStateDuck;

@Mixin(value = EntityRenderDispatcher.class, priority = 500)
public abstract class MixinEntityRenderDispatcher {

    @Shadow
    public @Nullable Camera camera;

    @Shadow
    public abstract <T extends Entity> EntityRenderer<? super T, ?> getRenderer(T entity);

    @Shadow
    public abstract <S extends EntityRenderState> EntityRenderer<?, ? super S> getRenderer(S entityRenderState);

    @Inject(method = "distanceToSqr(Lnet/minecraft/world/entity/Entity;)D", at = @At("HEAD"), cancellable = true)
    private void preDistanceToSqr(final Entity entity, final CallbackInfoReturnable<Double> cir) {
        // entity seems to be null sometimes when the "real camera" mod is used
        if (entity == null) return;
        final Vec3 pos = entity.position();
        cir.setReturnValue(VSGameUtilsKt.squaredDistanceToInclShips(entity, pos.x, pos.y, pos.z));
    }

    /**
     * Computes the ship transform of the entity. This is the 1.20.1 code of EntityRenderDispatcher.render, run while
     * the render state is extracted (see {@link EntityRenderStateDuck}) and applied in {@link #applyShipPose}.
     */
    @Inject(method = "extractEntity", at = @At("RETURN"))
    private <E extends Entity> void computeShipPose(final E entity, final float partialTicks,
        final CallbackInfoReturnable<EntityRenderState> cir) {
        final EntityRenderState renderState = cir.getReturnValue();
        final EntityRenderStateDuck duck = (EntityRenderStateDuck) renderState;
        duck.vs$setShipPose(null, null, false);
        duck.vs$setShipRotation(null);

        final Vector3d cameraPos = this.camera == null ? new Vector3d() :
            VectorConversionsMCKt.toJOML(this.camera.position());
        // Same arguments as 1.20.1 EntityRenderDispatcher.render got from LevelRenderer
        final double x = renderState.x - cameraPos.x;
        final double y = renderState.y - cameraPos.y;
        final double z = renderState.z - cameraPos.z;
        @SuppressWarnings("unchecked")
        final EntityRenderer<? super E, EntityRenderState> entityRenderer =
            (EntityRenderer<? super E, EntityRenderState>) this.getRenderer(entity);

        final ShipMountedToData shipMountedToData = VSGameUtilsKt.getShipMountedToData(entity, partialTicks);

        if (shipMountedToData != null) {
            final ShipTransform renderTransform =
                ((ClientShip) shipMountedToData.getShipMountedTo()).getRenderTransform();

            final Vec3 entityPosition = entity.getPosition(partialTicks);
            final Vector3dc transformed = renderTransform.getShipToWorld()
                .transformPosition(shipMountedToData.getMountPosInShip(), new Vector3d());

            final double camX = x - entityPosition.x;
            final double camY = y - entityPosition.y;
            final double camZ = z - entityPosition.z;

            final Vec3 offset = entityRenderer.getRenderOffset(renderState);
            final Vector3dc scale = renderTransform.getShipToWorldScaling();

            final PoseStack matrixStack = new PoseStack();
            matrixStack.translate(transformed.x() + camX, transformed.y() + camY, transformed.z() + camZ);
            matrixStack.mulPose(new Matrix4f().rotation(new Quaternionf(renderTransform.getShipToWorldRotation())));
            matrixStack.scale((float) scale.x(), (float) scale.y(), (float) scale.z());
            matrixStack.translate(offset.x, offset.y, offset.z);
            duck.vs$setShipPose(new Matrix4f(matrixStack.last().pose()), cameraPos, true);
        } else {
            final ClientShip ship =
                (ClientShip) VSGameUtilsKt.getLoadedShipManagingPos(entity.level(), entity.blockPosition());
            if (ship != null) {
                final PoseStack matrixStack = new PoseStack();
                VSEntityManager.INSTANCE.getHandler(entity)
                    .applyRenderTransform(ship, entity, renderState, entityRenderer, x, y, z, partialTicks,
                        matrixStack);
                duck.vs$setShipPose(new Matrix4f(matrixStack.last().pose()), cameraPos, true);
                // For the name tag, see MixinEntityRenderer
                duck.vs$setShipRotation(new Quaternionf(ship.getRenderTransform().getShipToWorldRotation()));
            } else if (entity.isPassenger()) {
                final ClientShip vehicleShip =
                    (ClientShip) VSGameUtilsKt.getLoadedShipManagingPos(entity.level(),
                        entity.getVehicle().blockPosition());
                // If the entity is a passenger and that vehicle is in ship space
                if (vehicleShip != null) {
                    final PoseStack matrixStack = new PoseStack();
                    VSEntityManager.INSTANCE.getHandler(entity.getVehicle())
                        .applyRenderOnMountedEntity(vehicleShip, entity.getVehicle(), entity, partialTicks,
                            matrixStack);
                    duck.vs$setShipPose(new Matrix4f(matrixStack.last().pose()), cameraPos, false);
                }
            }
        }
    }

    @Inject(method = "submit",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"
        )
    )
    private <S extends EntityRenderState> void applyShipPose(final S renderState, final CameraRenderState camera,
        final double x, final double y, final double z, final PoseStack poseStack,
        final SubmitNodeCollector submitNodeCollector, final CallbackInfo ci) {
        final EntityRenderStateDuck duck = (EntityRenderStateDuck) renderState;
        final Matrix4f shipPose = duck.vs$getShipPose();
        if (shipPose == null) return;

        if (duck.vs$isShipPoseReplacing()) {
            // Remove the earlier applied translation
            poseStack.popPose();
            poseStack.pushPose();
            // The pose was made relative to the camera at extraction, move it to the position given here (the same
            // for the level, different for entities drawn in a GUI)
            final Vector3d extractCameraPos = duck.vs$getShipPoseCameraPos();
            poseStack.translate(
                x - (renderState.x - extractCameraPos.x),
                y - (renderState.y - extractCameraPos.y),
                z - (renderState.z - extractCameraPos.z)
            );
        }
        poseStack.mulPose(shipPose);
    }

    @ModifyReturnValue(
        method = "shouldRender",
        at = @At("RETURN")
    )
    private boolean shouldRender(final boolean returns, final Entity entity, final Frustum frustum,
        final double camX, final double camY, final double camZ, final float partialTicks) {

        if (!returns) {
            final ClientShip ship =
                (ClientShip) VSGameUtilsKt.getLoadedShipManagingPos(entity.level(), entity.blockPosition());
            if (ship != null) {
                AABB aABB = ((EntityRendererAccessor) this.getRenderer(entity))
                    .vs$getBoundingBoxForCulling(entity, partialTicks).inflate(0.5);
                if (aABB.hasNaN() || aABB.getSize() == 0.0) {
                    aABB = new AABB(entity.getX() - 2.0, entity.getY() - 2.0,
                        entity.getZ() - 2.0, entity.getX() + 2.0,
                        entity.getY() + 2.0, entity.getZ() + 2.0);
                }
                final AABBd aabb = VectorConversionsMCKt.toJOML(aABB);

                // Get the in world position and do it minus what the aabb already has and then add the offset
                aabb.transform(ship.getRenderTransform().getShipToWorld());
                return frustum.isVisible(VectorConversionsMCKt.toMinecraft(aabb));
            }
        }

        return returns;
    }

}
