package org.valkyrienskies.mod.mixin.mod_compat.vanilla_renderer;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.config.ShipRenderer;
import org.valkyrienskies.mod.common.config.ShipRendererKt;
import org.valkyrienskies.mod.mixinducks.client.render.IVSViewAreaMethods;
import org.valkyrienskies.mod.mixinducks.client.render.RenderSectionDuck;

/**
 * The purpose of this mixin is to allow {@link ViewArea} to render ship chunks.
 */
@Mixin(ViewArea.class)
public class MixinViewAreaVanilla implements IVSViewAreaMethods {

    // Maps chunk position to an array of RenderSection, indexed by section Y - min section Y.
    @Unique
    private final Long2ObjectMap<RenderSection[]> vs$shipRenderSections = new Long2ObjectOpenHashMap<>();
    // This creates render sections
    @Unique
    private SectionRenderDispatcher vs$sectionRenderDispatcher;
    @Unique
    private int vs$minSectionY;
    @Unique
    private int vs$sectionCount;

    /**
     * This mixin stores the [sectionRenderDispatcher] object from the constructor. It is used to create new render
     * sections.
     */
    @Inject(method = "<init>", at = @At("TAIL"))
    private void postInit(final SectionRenderDispatcher sectionRenderDispatcher, final int minY, final int maxY,
        final int minSectionY, final int maxSectionY, final int renderDistance,
        final SectionOcclusionGraph sectionOcclusionGraph, final CallbackInfo callbackInfo) {
        this.vs$sectionRenderDispatcher = sectionRenderDispatcher;
        this.vs$minSectionY = minSectionY;
        this.vs$sectionCount = maxSectionY - minSectionY + 1;
    }

    /**
     * 1.20.1 created ship render chunks in setDirty. In 26.3 dirty flags are kept elsewhere, so the sections are
     * created here when a visible ship section is added.
     *
     * <p>Ship sections get index -1, so the section occlusion graph (which only knows the sections around the camera)
     * ignores them.
     */
    @Override
    public RenderSection vs$getOrCreateShipSection(final int sectionX, final int sectionY, final int sectionZ,
        final ClientShip ship) {
        final int yIndex = sectionY - vs$minSectionY;
        if (yIndex < 0 || yIndex >= vs$sectionCount) {
            return null; // Weird, but just ignore it
        }
        final RenderSection[] sections = vs$shipRenderSections.computeIfAbsent(ChunkPos.pack(sectionX, sectionZ),
            k -> new RenderSection[vs$sectionCount]);
        if (sections[yIndex] == null) {
            sections[yIndex] = vs$sectionRenderDispatcher.new RenderSection(-1,
                SectionPos.asLong(sectionX, sectionY, sectionZ));
        }
        ((RenderSectionDuck) sections[yIndex]).vs$setShip(ship);
        return sections[yIndex];
    }

    @Unique
    private void vs$getShipSection(final int sectionX, final int sectionY, final int sectionZ,
        final CallbackInfoReturnable<RenderSection> cir) {
        final ClientLevel level = Minecraft.getInstance().level;
        final ClientShip ship = (ClientShip) VSGameUtilsKt.getShipManagingPos(level, sectionX, sectionZ);
        if (ship != null && ShipRendererKt.getShipRenderer(ship) == ShipRenderer.VANILLA) {
            final int yIndex = sectionY - vs$minSectionY;
            final RenderSection[] sections = vs$shipRenderSections.get(ChunkPos.pack(sectionX, sectionZ));
            if (sections == null || yIndex < 0 || yIndex >= vs$sectionCount) {
                cir.setReturnValue(null);
            } else {
                cir.setReturnValue(sections[yIndex]);
            }
        }
    }

    /**
     * This mixin allows {@link ViewArea} to return the render sections for ships.
     */
    @Inject(method = "getRenderSectionAt", at = @At("HEAD"), cancellable = true)
    private void preGetRenderSectionAt(final BlockPos pos, final CallbackInfoReturnable<RenderSection> cir) {
        vs$getShipSection(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getY()),
            SectionPos.blockToSectionCoord(pos.getZ()), cir);
    }

    @Inject(method = "getRenderSection", at = @At("HEAD"), cancellable = true)
    private void preGetRenderSection(final long sectionNode, final CallbackInfoReturnable<RenderSection> cir) {
        vs$getShipSection(SectionPos.x(sectionNode), SectionPos.y(sectionNode), SectionPos.z(sectionNode), cir);
    }

    @Override
    public void unloadChunk(final int chunkX, final int chunkZ) {
        final RenderSection[] sections = vs$shipRenderSections.remove(ChunkPos.pack(chunkX, chunkZ));
        if (sections != null) {
            for (final RenderSection section : sections) {
                if (section != null) {
                    section.reset();
                }
            }
        }
    }

    /**
     * Clear VS ship render sections so that we don't leak memory
     */
    @Inject(method = "releaseAllBuffers", at = @At("HEAD"))
    private void preReleaseAllBuffers(final CallbackInfo ci) {
        for (final Entry<RenderSection[]> entry : vs$shipRenderSections.long2ObjectEntrySet()) {
            for (final RenderSection section : entry.getValue()) {
                if (section != null) {
                    section.reset();
                }
            }
        }
        vs$shipRenderSections.clear();
    }
}
