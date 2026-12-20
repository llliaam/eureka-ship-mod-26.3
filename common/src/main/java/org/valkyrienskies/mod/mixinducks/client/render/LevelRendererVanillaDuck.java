package org.valkyrienskies.mod.mixinducks.client.render;

import net.minecraft.client.renderer.culling.Frustum;

public interface LevelRendererVanillaDuck {

    void vs$addShipVisibleChunks(final Frustum frustum);

    /**
     * Forgets the render sections of a ship chunk that was unloaded.
     */
    void vs$unloadShipChunk(int chunkX, int chunkZ);
}
