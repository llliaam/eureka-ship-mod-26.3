package org.valkyrienskies.mod.mixinducks.mod_compat.sodium;

import java.util.WeakHashMap;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import org.valkyrienskies.core.api.ships.ClientShip;

public interface RenderSectionManagerDuck {

    WeakHashMap<ClientShip, SortedRenderLists> vs_getShipRenderLists();

    /**
     * Which terrain passes have something to draw for each ship. Sodium 0.9 keeps this in the chunk renderer for the
     * last prepared render lists only, so it is kept per ship and swapped in while the ship is drawn.
     */
    WeakHashMap<ClientShip, boolean[]> vs_getShipShouldDraw();

}
