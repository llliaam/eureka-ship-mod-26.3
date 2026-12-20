package org.valkyrienskies.mod.mixinducks.client.render;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * Ship render data of an entity, computed when its render state is extracted.
 *
 * <p>1.20.1 applied the ship transform while rendering the entity. In 26.3 rendering only sees the render state, and
 * the entity positions that VS2 adjusts for the frame are only valid during extraction, so the transform is computed
 * there, relative to the camera position of that moment.
 */
public interface EntityRenderStateDuck {

    /**
     * Sets the pose for the entity.
     *
     * @param pose camera relative pose, computed with the camera at {@code cameraPos}
     * @param cameraPos camera position the pose was computed with
     * @param replace true if the pose replaces the vanilla translation, false if it is multiplied after it
     */
    void vs$setShipPose(@Nullable Matrix4f pose, @Nullable Vector3d cameraPos, boolean replace);

    @Nullable
    Matrix4f vs$getShipPose();

    @Nullable
    Vector3d vs$getShipPoseCameraPos();

    boolean vs$isShipPoseReplacing();

    /**
     * Rotation of the ship the entity lives on, used to keep its name tag upright
     */
    void vs$setShipRotation(@Nullable Quaternionf rotation);

    @Nullable
    Quaternionf vs$getShipRotation();
}
