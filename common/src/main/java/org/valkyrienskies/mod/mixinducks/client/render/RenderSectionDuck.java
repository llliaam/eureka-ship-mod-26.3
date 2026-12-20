package org.valkyrienskies.mod.mixinducks.client.render;

import org.jetbrains.annotations.Nullable;
import org.valkyrienskies.core.api.ships.ClientShip;

/**
 * Stores the ship that owns a ship render section, so that render worker threads never have to look it up in the ship
 * world.
 */
public interface RenderSectionDuck {

    @Nullable ClientShip vs$getShip();

    void vs$setShip(@Nullable ClientShip ship);
}
