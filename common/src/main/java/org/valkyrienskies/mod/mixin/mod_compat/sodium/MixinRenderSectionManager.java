package org.valkyrienskies.mod.mixin.mod_compat.sodium;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.WeakHashMap;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.estimation.UploadResourceBudget;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.executor.ChunkJobCollector;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.VisibleChunkCollector;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.render.viewport.frustum.Frustum;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.mixinducks.mod_compat.sodium.RenderSectionManagerDuck;

/**
 * Hi! Not many people read Valkyrien Skies' code, and even fewer will read this particular file. If you're
 * here because you're contributing to VS, thank you so much! This is complex stuff, and your work is appreciated by
 * all of our users.
 * <p>
 * If you're here because you develop a competitor mod, we can't stop you from using this code - but at least have
 * the decency to give credit to us, the original authors, and abide by the terms of our open source license. Don't
 * pretend that you wrote this code. That's not cool.
 *
 * @author Rubydesic
 */
@Mixin(RenderSectionManager.class)
public abstract class MixinRenderSectionManager implements RenderSectionManagerDuck {

    @Unique
    private final WeakHashMap<ClientShip, SortedRenderLists> shipRenderLists = new WeakHashMap<>();

    @Unique
    private final WeakHashMap<ClientShip, boolean[]> vs$shipShouldDraw = new WeakHashMap<>();

    /**
     * The ship sections found by the last {@link #afterIterateChunks}. Sodium 0.9 only builds sections that its own
     * cull graph around the camera visits, which never reaches the shipyard, so their builds are submitted from here
     * (1.20.1 merged the rebuild lists of the ship collectors into Sodium's).
     */
    @Unique
    private final List<RenderSection> vs$shipSections = new ArrayList<>();

    @Override
    public WeakHashMap<ClientShip, SortedRenderLists> vs_getShipRenderLists() {
        return shipRenderLists;
    }

    @Override
    public WeakHashMap<ClientShip, boolean[]> vs_getShipShouldDraw() {
        return vs$shipShouldDraw;
    }

    @Shadow
    @Final
    private ClientLevel level;

    @Shadow
    @Final
    public RenderRegionManager regions;

    @Shadow
    private int frame;

    @Shadow
    private SortedRenderLists renderLists;

    @Shadow
    @Final
    private ChunkRenderer chunkRenderer;

    @Shadow
    protected abstract RenderSection getRenderSection(int x, int y, int z);

    @Shadow
    protected abstract void submitSectionTask(ChunkJobCollector collector, RenderSection section,
        UploadResourceBudget uploadBudget);

    /**
     * 1.20.1 hooked createTerrainRenderList, which became finalizeRenderLists in Sodium 0.9.
     */
    @Inject(at = @At("TAIL"), method = "finalizeRenderLists")
    private void afterIterateChunks(final Camera camera, final Viewport viewport, final FogParameters fogParameters,
        final boolean updateChunksImmediately, final CallbackInfo ci) {
        shipRenderLists.clear();
        vs$shipSections.clear();
        final Frustum frustum = ((ViewportAccessor) (Object) viewport).vs$getFrustum();
        final Vec3 cameraPos = camera.position();

        for (final ClientShip ship : VSGameUtilsKt.getShipObjectWorld(Minecraft.getInstance()).getLoadedShips()) {
            final VisibleChunkCollector collector = new VisibleChunkCollector(this.regions, this.frame);

            ship.getActiveChunksSet().forEach((x, z) -> {
                final LevelChunk levelChunk = level.getChunk(x, z);
                for (int y = level.getMinSectionY(); y <= level.getMaxSectionY(); y++) {
                    // If the chunk section is empty then skip it
                    final LevelChunkSection levelChunkSection =
                        levelChunk.getSection(level.getSectionIndexFromSectionY(y));
                    if (levelChunkSection.hasOnlyAir()) {
                        continue;
                    }
                    // TODO: Add occlusion logic here?

                    final RenderSection section = getRenderSection(x, y, z);

                    if (section == null) {
                        continue;
                    }

                    collector.visit(x, y, z);
                    vs$shipSections.add(section);
                }
            });

            // The render lists are sorted and their cached draw batches are kept relative to the camera, which is the
            // camera position in ship space for ship sections
            final Vector3d cameraInShip =
                ship.getRenderTransform().getWorldToShip().transformPosition(cameraPos.x, cameraPos.y, cameraPos.z,
                    new Vector3d());
            shipRenderLists.put(ship, collector.createRenderLists(new Viewport(frustum, cameraInShip)));
        }
    }

    @Inject(at = @At("TAIL"), method = "submitDeferredSectionTasks")
    private void submitShipSectionTasks(final ChunkJobCollector collector, final UploadResourceBudget uploadBudget,
        final CallbackInfo ci) {
        if (vs$shipSections.isEmpty()) {
            return;
        }
        final Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        final List<RenderSection> pending = new ArrayList<>();
        for (final RenderSection section : vs$shipSections) {
            if (section.getPendingUpdate() != 0 && !section.isDisposed()) {
                pending.add(section);
            }
        }
        // Closest first, the distance includes the ship transform (see MixinRenderSection)
        pending.sort(Comparator.comparingDouble(
            section -> section.getSquaredDistance((float) cam.x, (float) cam.y, (float) cam.z)));
        for (final RenderSection section : pending) {
            if (!collector.hasBudgetRemaining() || !uploadBudget.isAvailable()) {
                break;
            }
            submitSectionTask(collector, section, uploadBudget);
        }
    }

    @WrapMethod(method = "tickVisibleRenders")
    private void tickVisibleShipRenders(final Operation<Void> original) {
        original.call();

        final SortedRenderLists trueRenderLists = renderLists;

        for (final SortedRenderLists currentShipRenderLists : shipRenderLists.values()) {
            renderLists = currentShipRenderLists;
            original.call();
        }

        renderLists = trueRenderLists;
    }

    /**
     * Sodium 0.9 builds the draw commands of the frame before rendering. Build them for the ships too, with the camera
     * in ship space, and keep the world's pass flags in the chunk renderer.
     */
    @Inject(at = @At("TAIL"), method = "prepareChunkRendering")
    private void prepareShipChunkRendering(final ChunkRenderMatrices matrices, final double x, final double y,
        final double z, final boolean indexedRenderingEnabled, final CallbackInfo ci) {
        vs$shipShouldDraw.clear();
        if (shipRenderLists.isEmpty() || !(this.chunkRenderer instanceof final DefaultChunkRenderer renderer)) {
            return;
        }
        final boolean[] shouldDraw = ((DefaultChunkRendererAccessor) renderer).vs$getShouldDraw();
        final boolean[] worldShouldDraw = shouldDraw.clone();
        shipRenderLists.forEach((ship, lists) -> {
            final Vector3d cameraInShip =
                ship.getRenderTransform().getWorldToShip().transformPosition(x, y, z, new Vector3d());
            renderer.prepare(lists, new CameraTransform(cameraInShip.x, cameraInShip.y, cameraInShip.z),
                indexedRenderingEnabled);
            vs$shipShouldDraw.put(ship, shouldDraw.clone());
        });
        System.arraycopy(worldShouldDraw, 0, shouldDraw, 0, shouldDraw.length);
    }

    @Inject(at = @At("TAIL"), method = "destroy")
    private void afterDestroy(final CallbackInfo ci) {
        shipRenderLists.clear();
        vs$shipShouldDraw.clear();
        vs$shipSections.clear();
    }
}
