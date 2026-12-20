package org.valkyrienskies.mod.mixin.feature.teleport_reconnected_player_to_ship;

import com.mojang.authlib.GameProfile;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.core.api.ships.Ship;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.util.EntityDraggingInformation;
import org.valkyrienskies.mod.common.util.IEntityDraggingInformationProvider;
import org.valkyrienskies.mod.common.util.ReconnectedPlayerPosition;
import org.valkyrienskies.mod.mixinducks.feature.teleport_reconnected_player_to_ship.ReconnectedPlayerDuck;

@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayer extends Player implements ReconnectedPlayerDuck {

    @Unique
    private boolean vs$reconnectedToShip = false;

    @Shadow
    public abstract ServerLevel level();

    public MixinServerPlayer(final Level level, final GameProfile gameProfile) {
        super(level, gameProfile);
        throw new IllegalStateException("Unreachable");
    }

    @Override
    public boolean vs$isReconnectedToShip() {
        return vs$reconnectedToShip;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    void teleportToShip(final ValueInput input, final CallbackInfo ci) {
        final Vec3 playerWorldPosition = ReconnectedPlayerPosition.get(input, level());
        if (playerWorldPosition == null)
            return;

        setPos(playerWorldPosition.x, playerWorldPosition.y, playerWorldPosition.z);
        vs$reconnectedToShip = true;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    void rememberLastShip(final ValueOutput output, final CallbackInfo ci) {
        final EntityDraggingInformation draggingInformation = ((IEntityDraggingInformationProvider) this).getDraggingInformation();

        if (!draggingInformation.isEntityBeingDraggedByAShip())
            return;

        @Nullable final Long lastShipId = draggingInformation.getLastShipStoodOn();
        if (lastShipId == null)
            return;

        final Ship ship = VSGameUtilsKt.getShipObjectWorld(level()).getAllShips().getById(lastShipId);
        if (ship == null)
            return;

        output.putLong("LastShipId", lastShipId);

        // Get position relative to ship
        // (Technically, this grabs the position in the shipyard, but it works well enough...)
        final Vector3d playerWorldPosition = new Vector3d(getX(), getY(), getZ());
        final Vector3d playerShipPosition = ship.getWorldToShip().transformPosition(playerWorldPosition);

        output.putDouble("RelativeShipX", playerShipPosition.x);
        output.putDouble("RelativeShipY", playerShipPosition.y);
        output.putDouble("RelativeShipZ", playerShipPosition.z);
    }
}
