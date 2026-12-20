package org.valkyrienskies.mod.mixin.mod_compat.vanilla_renderer;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.SectionUpdateTracker.SectionDirtyState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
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
import org.valkyrienskies.mod.mixin.accessors.client.render.SectionDirtyStateAccessor;
import org.valkyrienskies.mod.mixinducks.client.render.SectionUpdateTrackerDuck;

/**
 * In 1.20.1 {@code ViewArea.setDirty} marked render chunks dirty. In 26.3 the dirty flags live in
 * {@link SectionUpdateTracker}, which only covers the sections around the camera. This mixin keeps the dirty flags of
 * ship sections, which are far away in the shipyard.
 */
@Mixin(SectionUpdateTracker.class)
public class MixinSectionUpdateTracker implements SectionUpdateTrackerDuck {

    // Maps chunk position to the dirty states of its sections, indexed by section Y - min section Y
    @Unique
    private final Long2ObjectMap<SectionDirtyState[]> vs$shipDirtyStates = new Long2ObjectOpenHashMap<>();
    @Unique
    private int vs$minSectionY;
    @Unique
    private int vs$sectionsCount;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void postInit(final LevelHeightAccessor levelHeightAccessor, final int renderDistance,
        final CallbackInfo ci) {
        this.vs$minSectionY = levelHeightAccessor.getMinSectionY();
        this.vs$sectionsCount = levelHeightAccessor.getSectionsCount();
    }

    @Unique
    private @Nullable SectionDirtyState vs$getOrCreate(final int sectionX, final int sectionY, final int sectionZ) {
        final int yIndex = sectionY - vs$minSectionY;
        if (yIndex < 0 || yIndex >= vs$sectionsCount) {
            return null; // Weird, but just ignore it
        }
        final SectionDirtyState[] states = vs$shipDirtyStates.computeIfAbsent(ChunkPos.pack(sectionX, sectionZ),
            k -> new SectionDirtyState[vs$sectionsCount]);
        if (states[yIndex] == null) {
            // A new ship section has never been compiled, so it starts dirty
            states[yIndex] = SectionDirtyStateAccessor.vs$new(true, false,
                SectionPos.asLong(sectionX, sectionY, sectionZ));
        }
        return states[yIndex];
    }

    /**
     * Marks ship sections dirty (1.20.1: ViewArea.setDirty).
     */
    @Inject(method = "setDirty", at = @At("HEAD"), cancellable = true)
    private void preSetDirty(final int sectionX, final int sectionY, final int sectionZ, final boolean playerChanged,
        final CallbackInfo ci) {
        final ClientLevel level = Minecraft.getInstance().level;
        final ClientShip ship = (ClientShip) VSGameUtilsKt.getShipManagingPos(level, sectionX, sectionZ);
        if (ship != null && ShipRendererKt.getShipRenderer(ship) == ShipRenderer.VANILLA) {
            final SectionDirtyState state = vs$getOrCreate(sectionX, sectionY, sectionZ);
            if (state != null) {
                state.setDirty(playerChanged);
            }
            ci.cancel();
        }
    }

    /**
     * Ship sections that were never marked dirty are created dirty here. This also recompiles ships after F3+A, which
     * creates a new tracker (replaces the 1.20.1 allChanged hook).
     */
    @Inject(method = "getDirtyState", at = @At("HEAD"), cancellable = true)
    private void preGetDirtyState(final long sectionNode, final CallbackInfoReturnable<SectionDirtyState> cir) {
        final ClientLevel level = Minecraft.getInstance().level;
        final int sectionX = SectionPos.x(sectionNode);
        final int sectionZ = SectionPos.z(sectionNode);
        if (level != null && VSGameUtilsKt.isChunkInShipyard(level, sectionX, sectionZ)) {
            cir.setReturnValue(vs$getOrCreate(sectionX, SectionPos.y(sectionNode), sectionZ));
        }
    }

    /**
     * Ship sections don't wait for their neighbours, which may never exist (1.20.1: RenderChunk.hasAllNeighbors).
     */
    @Inject(method = "hasAllNeighbors", at = @At("HEAD"), cancellable = true)
    private void preHasAllNeighbors(final ClientLevel level, final long sectionNode,
        final CallbackInfoReturnable<Boolean> cir) {
        if (VSGameUtilsKt.isChunkInShipyard(level, SectionPos.x(sectionNode), SectionPos.z(sectionNode))) {
            cir.setReturnValue(true);
        }
    }

    @Override
    public void vs$unloadShipChunk(final int chunkX, final int chunkZ) {
        vs$shipDirtyStates.remove(ChunkPos.pack(chunkX, chunkZ));
    }
}
