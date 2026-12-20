package org.valkyrienskies.mod.mixin.client.renderer;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.valkyrienskies.mod.mixinducks.client.render.EntityRenderStateDuck;

@Mixin(EntityRenderState.class)
public class MixinEntityRenderState implements EntityRenderStateDuck {

    @Unique
    private @Nullable Matrix4f vs$shipPose;
    @Unique
    private @Nullable Vector3d vs$shipPoseCameraPos;
    @Unique
    private boolean vs$shipPoseReplacing;
    @Unique
    private @Nullable Quaternionf vs$shipRotation;

    @Override
    public void vs$setShipPose(final @Nullable Matrix4f pose, final @Nullable Vector3d cameraPos,
        final boolean replace) {
        this.vs$shipPose = pose;
        this.vs$shipPoseCameraPos = cameraPos;
        this.vs$shipPoseReplacing = replace;
    }

    @Override
    public @Nullable Matrix4f vs$getShipPose() {
        return this.vs$shipPose;
    }

    @Override
    public @Nullable Vector3d vs$getShipPoseCameraPos() {
        return this.vs$shipPoseCameraPos;
    }

    @Override
    public boolean vs$isShipPoseReplacing() {
        return this.vs$shipPoseReplacing;
    }

    @Override
    public void vs$setShipRotation(final @Nullable Quaternionf rotation) {
        this.vs$shipRotation = rotation;
    }

    @Override
    public @Nullable Quaternionf vs$getShipRotation() {
        return this.vs$shipRotation;
    }
}
