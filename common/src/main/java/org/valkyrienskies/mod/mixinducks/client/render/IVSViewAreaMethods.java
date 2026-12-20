package org.valkyrienskies.mod.mixinducks.client.render;

import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import org.valkyrienskies.core.api.ships.ClientShip;

public interface IVSViewAreaMethods {
    void unloadChunk(int chunkX, int chunkZ);

    /**
     * Returns the render section of a ship chunk section, creating it if needed.
     */
    RenderSection vs$getOrCreateShipSection(int sectionX, int sectionY, int sectionZ, ClientShip ship);
}
