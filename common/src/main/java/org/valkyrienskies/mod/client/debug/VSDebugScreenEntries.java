package org.valkyrienskies.mod.client.debug;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugEntryPosition;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3dc;
import org.valkyrienskies.core.api.ships.LoadedServerShip;
import org.valkyrienskies.core.api.ships.Ship;
import org.valkyrienskies.core.api.world.ServerShipWorld;
import org.valkyrienskies.mod.common.ValkyrienSkiesMod;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.util.EntityDraggingInformation;
import org.valkyrienskies.mod.common.util.IEntityDraggingInformationProvider;

/**
 * The F3 lines that 1.20.1 added in DebugScreenOverlay.getGameInformation/getSystemInformation. 26.3 builds the F3
 * screen from registered entries, so the same lines are entries here. They are shown with the F3 overlay in the
 * default debug profile, like in 1.20.1, and can be toggled in the debug options screen.
 */
public final class VSDebugScreenEntries {

    public static final Identifier SHIPS_LOADED = id("ships_loaded");
    public static final Identifier DRAGGED_BY = id("dragged_by");
    public static final Identifier LOOKING_AT_SHIP = id("looking_at_ship");

    private VSDebugScreenEntries() {
    }

    private static Identifier id(final String path) {
        return Identifier.fromNamespaceAndPath(ValkyrienSkiesMod.MOD_ID, path);
    }

    /**
     * Called at the end of DebugScreenEntries static init
     */
    public static void register(final BiConsumer<Identifier, DebugScreenEntry> registry) {
        registry.accept(SHIPS_LOADED, new ShipsLoaded());
        registry.accept(DRAGGED_BY, new DraggedBy());
        registry.accept(LOOKING_AT_SHIP, new LookingAtShip());
    }

    /**
     * Statuses added to the default debug profile
     */
    public static void addDefaultStatuses(final Map<Identifier, DebugScreenEntryStatus> statuses) {
        statuses.putIfAbsent(SHIPS_LOADED, DebugScreenEntryStatus.IN_OVERLAY);
        statuses.putIfAbsent(DRAGGED_BY, DebugScreenEntryStatus.IN_OVERLAY);
        statuses.putIfAbsent(LOOKING_AT_SHIP, DebugScreenEntryStatus.IN_OVERLAY);
    }

    private static final class ShipsLoaded implements DebugScreenEntry {
        @Override
        public void display(final DebugScreenDisplayer displayer, final @Nullable Level level,
            final @Nullable LevelChunk clientChunk, final @Nullable LevelChunk serverChunk) {
            if (level instanceof final ServerLevel serverLevel) {
                final ServerShipWorld world = VSGameUtilsKt.getShipObjectWorld(serverLevel);
                displayer.addLine("Ships Loaded: " + world.getLoadedShips().size() + "/" + world.getAllShips().size());
            }
        }
    }

    private static final class DraggedBy implements DebugScreenEntry {
        @Override
        public void display(final DebugScreenDisplayer displayer, final @Nullable Level level,
            final @Nullable LevelChunk clientChunk, final @Nullable LevelChunk serverChunk) {
            final Entity player = Minecraft.getInstance().player;
            if (player == null || level == null) {
                return;
            }
            final EntityDraggingInformation info = ((IEntityDraggingInformationProvider) player).getDraggingInformation();
            if (info != null) {
                if (info.isEntityBeingDraggedByAShip()) {
                    final Long shipId = info.getLastShipStoodOn();
                    if (shipId != null) {
                        final Ship ship = VSGameUtilsKt.getAllShips(level).getById(shipId);
                        if (ship != null) {
                            displayer.addToGroup(DebugEntryPosition.GROUP, "Dragged by: " + ship.getSlug());
                        }
                    }
                }
            }
        }
    }

    private static final class LookingAtShip implements DebugScreenEntry {
        @Override
        public void display(final DebugScreenDisplayer displayer, final @Nullable Level l,
            final @Nullable LevelChunk clientChunk, final @Nullable LevelChunk serverChunk) {
            final Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
            if (cameraEntity == null || l == null) {
                return;
            }
            // Same pick as the F3 block info, 1.20.1 DebugScreenOverlay.block
            final HitResult block = cameraEntity.pick(20.0, 0.0F, false);
            if (!(block instanceof final BlockHitResult blockHitResult)) {
                return;
            }
            final BlockPos blockPos = blockHitResult.getBlockPos();
            final Ship ship = VSGameUtilsKt.getShipManagingPos(l, blockPos);
            final LoadedServerShip lsship =
                l instanceof ServerLevel ? VSGameUtilsKt.getLoadedShipManagingPos((ServerLevel) l, blockPos) : null;
            if (ship != null) {
                final List<String> list = new ArrayList<>();
                list.add(ChatFormatting.UNDERLINE + "Targeted Ship: " + ship.getSlug());
                if (lsship != null) {
                    // Info about physical properties is only visible in singleplayer or while hosting an integrated server.
                    list.add("Static: " + lsship.isStatic());
                    list.add("Mass: " + lsship.getInertiaData().getMass() + " kg");
                    list.add("");
                }
                final Vector3dc scale = ship.getTransform().getShipToWorldScaling();
                list.add(String.format(
                    Locale.ROOT,
                    "Ship Scale: %.3f / %.3f / %.3f",
                    scale.x(),
                    scale.y(),
                    scale.z()
                ));
                final Vector3dc linVel = ship.getVelocity();
                list.add(String.format(
                    Locale.ROOT,
                    "Linear Velocity: %.3f / %.3f / %.3f, total: %.3f m/s",
                    linVel.x(),
                    linVel.y(),
                    linVel.z(),
                    linVel.length()
                ));
                final Vector3dc angVel = ship.getOmega();
                list.add(String.format(
                    Locale.ROOT,
                    "Angular Velocity: %.3f / %.3f / %.3f",
                    angVel.x(),
                    angVel.y(),
                    angVel.z()
                ));
                final Vec3 pos = VSGameUtilsKt.toWorldCoordinates(ship, Vec3.atCenterOf(blockPos));
                list.add(String.format(
                    Locale.ROOT,
                    "Targeted World Position: %.3f / %.3f / %.3f",
                    pos.x(),
                    pos.y(),
                    pos.z()
                ));
                displayer.addToGroup(LOOKING_AT_SHIP, list);
            }
        }
    }
}
