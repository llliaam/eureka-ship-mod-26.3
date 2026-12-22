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

    @Unique
    @Nullable
    private ReconnectedPlayerPosition.OnShip vs$positionOnShip;

    /**
     * Whether the client has loaded since {@link #vs$positionOnShip} was set.
     */
    @Unique
    private boolean vs$clientLoaded;

    /**
     * Once the client has loaded: ticks left in which it is sent back to {@link #vs$positionOnShip} when it is not
     * there.
     */
    @Unique
    private int vs$settleTicksLeft;

    /**
     * Ticks in a row the player has stood on the ship near {@link #vs$positionOnShip}.
     */
    @Unique
    private int vs$settledTicks;

    @Unique
    private static final int VS$SETTLE_TICKS = 200;

    @Unique
    private static final int VS$SETTLED_TICKS = 20;

    @Unique
    private static final int VS$SETTLE_RESEND_INTERVAL = 5;

    @Unique
    private static final double VS$SETTLE_MAX_DISTANCE = 3.0;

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

    @Override
    public void vs$onClientLoaded() {
        if (vs$positionOnShip == null)
            return;
        vs$clientLoaded = true;
        vs$settleTicksLeft = VS$SETTLE_TICKS;
        vs$settledTicks = 0;
        ReconnectedPlayerPosition.onClientLoaded((ServerPlayer) (Object) this, vs$positionOnShip);
    }

    /**
     * Until the client of a reconnected player has loaded, the player does not move, while the ship does. Keep the
     * player on its spot of the ship meanwhile. The client is sent there once it says it has loaded (see
     * MixinServerGamePacketListenerImpl); the server's load timeout is not used, as a slow client may still be loading.
     * The client may not be on its spot at first: the ship's chunks can reach it later, and its first ticks drag it by
     * the whole distance the ship moved while it was loading. So send it back to its spot whenever it is off it, until
     * it has stood on the ship near its spot for a second, for ten seconds at most.
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void followShipWhileLoading(final CallbackInfo ci) {
        if (vs$positionOnShip == null)
            return;
        final ServerPlayer self = (ServerPlayer) (Object) this;
        final Vec3 playerWorldPosition = ReconnectedPlayerPosition.toWorld(vs$positionOnShip, level());
        if (playerWorldPosition == null || isPassenger()) {
            vs$positionOnShip = null;
            return;
        }
        if (!vs$clientLoaded) {
            setPos(playerWorldPosition.x, playerWorldPosition.y, playerWorldPosition.z);
            return;
        }
        if (vs$settleTicksLeft <= 0 || vs$settledTicks >= VS$SETTLED_TICKS) {
            vs$positionOnShip = null;
            return;
        }
        vs$settleTicksLeft--;
        final Long standingOn = ((IEntityDraggingInformationProvider) this).getDraggingInformation().getLastShipStoodOn();
        final boolean nearSpot = position().distanceTo(playerWorldPosition) <= VS$SETTLE_MAX_DISTANCE;
        if (nearSpot && standingOn != null && standingOn == vs$positionOnShip.getShipId()) {
            vs$settledTicks++;
        } else {
            vs$settledTicks = 0;
            if (!nearSpot && vs$settleTicksLeft % VS$SETTLE_RESEND_INTERVAL == 0) {
                ReconnectedPlayerPosition.onClientLoaded(self, vs$positionOnShip);
            }
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    void teleportToShip(final ValueInput input, final CallbackInfo ci) {
        final ReconnectedPlayerPosition.OnShip positionOnShip = ReconnectedPlayerPosition.getOnShip(input, level());
        if (positionOnShip == null)
            return;
        final Vec3 playerWorldPosition = ReconnectedPlayerPosition.toWorld(positionOnShip, level());
        if (playerWorldPosition == null)
            return;
        vs$positionOnShip = positionOnShip;
        vs$clientLoaded = false;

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
