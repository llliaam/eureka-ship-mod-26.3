package org.valkyrienskies.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import org.valkyrienskies.core.api.ships.ClientShip;

/**
 * The prepared draws of the visible sections of one ship, for one frame of the vanilla renderer.
 *
 * @param poseStack the camera rotation followed by the ship transform relative to the camera, like the pose stack the
 *                  1.20.1 ship render events had
 */
public record ShipSectionsToRender(
    ClientShip ship,
    ObjectList<RenderSection> sections,
    ChunkSectionsToRender chunkSectionsToRender,
    PoseStack poseStack
) {
}
