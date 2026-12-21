package org.valkyrienskies.mod.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager;
import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkStatus;
import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkTrackerHolder;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.oit.OitStage;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.valkyrienskies.core.api.ships.properties.ShipTransform;
import org.valkyrienskies.mod.common.hooks.VSGameEvents;
import org.valkyrienskies.mod.common.hooks.VSGameEvents.ShipRenderEventSodium;
import org.valkyrienskies.mod.mixin.ValkyrienCommonMixinConfigPlugin;
import org.valkyrienskies.mod.mixin.mod_compat.sodium.DefaultChunkRendererAccessor;
import org.valkyrienskies.mod.mixin.mod_compat.sodium.RenderSectionManagerAccessor;
import org.valkyrienskies.mod.mixin.mod_compat.sodium.SodiumWorldRendererAccessor;
import org.valkyrienskies.mod.mixin.mod_compat.sodium.UniformBufferManagerAccessor;
import org.valkyrienskies.mod.mixinducks.mod_compat.sodium.RenderSectionManagerDuck;

public class SodiumCompat {

    public static void onChunkAdded(final ClientLevel level, final int x, final int z) {
        if (ValkyrienCommonMixinConfigPlugin.getVSRenderer() == VSRenderer.SODIUM) {
            ChunkTrackerHolder.get(level).onChunkStatusAdded(x, z, ChunkStatus.FLAG_HAS_BLOCK_DATA);
        }
    }

    public static void onChunkRemoved(final ClientLevel level, final int x, final int z) {
        if (ValkyrienCommonMixinConfigPlugin.getVSRenderer() == VSRenderer.SODIUM) {
            ChunkTrackerHolder.get(level).onChunkStatusRemoved(x, z, ChunkStatus.FLAG_HAS_BLOCK_DATA);
        }
    }

    /**
     * {@code UniformBufferManager.update}. Sodium 0.9.3 added the camera to it. Both forms are supported, because
     * players need 0.9.2 for some mods (Voxy with Iris 1.11) and Iris 1.12 needs 0.9.3 or newer.
     */
    private static void updateUniforms(final UniformBufferManager manager, final ChunkRenderMatrices matrices,
        final FogParameters fog, final CameraTransform camera) {
        try {
            if (UniformUpdate.TAKES_CAMERA) {
                UniformUpdate.HANDLE.invokeExact(manager, matrices, fog, camera);
            } else {
                UniformUpdate.HANDLE.invokeExact(manager, matrices, fog);
            }
        } catch (final RuntimeException | Error e) {
            throw e;
        } catch (final Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Separate class, so it is only loaded when Sodium is installed.
     */
    private static final class UniformUpdate {
        private static final boolean TAKES_CAMERA;
        private static final MethodHandle HANDLE;

        static {
            final MethodHandles.Lookup lookup = MethodHandles.lookup();
            MethodHandle handle;
            boolean takesCamera = true;
            try {
                try {
                    handle = lookup.findVirtual(UniformBufferManager.class, "update", MethodType.methodType(void.class,
                        ChunkRenderMatrices.class, FogParameters.class, CameraTransform.class));
                } catch (final NoSuchMethodException e) {
                    takesCamera = false;
                    handle = lookup.findVirtual(UniformBufferManager.class, "update", MethodType.methodType(void.class,
                        ChunkRenderMatrices.class, FogParameters.class));
                }
            } catch (final ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
            HANDLE = handle;
            TAKES_CAMERA = takesCamera;
        }
    }

    private static boolean drawingShip = false;

    /**
     * True while Sodium's chunk renderer draws a ship instead of the world. Render thread only.
     */
    public static boolean isDrawingShip() {
        return drawingShip;
    }

    /**
     * Draws the ships for one terrain pass.
     *
     * <p>Sodium 0.9 reads the matrices from a uniform buffer that is written once per frame, so each ship gets its own
     * uniform data (written through Sodium's own update, with the world's data put back afterwards). The draw
     * commands of the ships were built in prepareChunkRendering (see MixinRenderSectionManager).
     */
    public static void vsRenderLayer(final SodiumWorldRenderer worldRenderer,
        final RenderSectionManager renderSectionManager, final ChunkRenderMatrices matrices,
        final TerrainRenderPass pass, final double x, final double y, final double z, final RenderPass renderPass,
        final GpuSampler terrainSampler, final @Nullable OitStage stage) {

        VSGameEvents.INSTANCE.getShipsStartRenderingSodium().emit(new VSGameEvents.ShipStartRenderEventSodium(
            pass, matrices, x, y, z
        ));

        final SodiumWorldRendererAccessor worldRendererAccessor = (SodiumWorldRendererAccessor) worldRenderer;
        final UniformBufferManager uniformBufferManager = worldRendererAccessor.vs$getUniformBufferManager();
        final UniformBufferManagerAccessor uniformAccessor = (UniformBufferManagerAccessor) uniformBufferManager;
        final FogParameters fogParameters = worldRendererAccessor.vs$getLastFogParameters();
        final ChunkRenderer chunkRenderer = ((RenderSectionManagerAccessor) renderSectionManager).getChunkRenderer();
        final RenderSectionManagerDuck duck = (RenderSectionManagerDuck) renderSectionManager;

        duck.vs_getShipRenderLists().forEach((ship, renderList) -> {
            VSGameEvents.INSTANCE.getRenderShipSodium().emit(new ShipRenderEventSodium(pass, matrices, x, y, z, ship, renderList));
            final ShipTransform shipTransform = ship.getRenderTransform();

            final float distanceScaling = 1 / (float) shipTransform.getShipToWorldScaling().x();
            FogParameters shipFog = fogParameters;
            if (distanceScaling != 1f) {
                shipFog = new FogParameters(fogParameters.red(), fogParameters.green(), fogParameters.blue(),
                    fogParameters.alpha(),
                    fogParameters.environmentalStart() * distanceScaling,
                    fogParameters.environmentalEnd() * distanceScaling,
                    fogParameters.renderStart() * distanceScaling,
                    fogParameters.renderEnd() * distanceScaling,
                    fogParameters.cullDistance());
            }

            final Vector3dc cameraShipSpace = shipTransform.getWorldToShip().transformPosition(new Vector3d(x, y, z));
            final Matrix4dc s = ship.getRenderTransform().getShipToWorld();
            final Matrix4d newModelView = new Matrix4d(matrices.modelView())
                .translate(-x, -y, -z)
                .mul(s)
                .translate(cameraShipSpace);

            final ChunkRenderMatrices newMatrices =
                new ChunkRenderMatrices(matrices.projection(), new Matrix4f(newModelView));

            final CameraTransform shipCamera =
                new CameraTransform(cameraShipSpace.x(), cameraShipSpace.y(), cameraShipSpace.z());

            // Uniforms of this ship, then the world's back
            final GpuBufferSlice worldUniforms = uniformAccessor.vs$getUniformData();
            uniformAccessor.vs$setHasUpdatedThisFrame(false);
            updateUniforms(uniformBufferManager, newMatrices, shipFog, shipCamera);
            final GpuBufferSlice shipUniforms = uniformBufferManager.getUniformBuffer();
            uniformAccessor.vs$setUniformData(worldUniforms);
            uniformAccessor.vs$setHasUpdatedThisFrame(true);

            // Pass flags of this ship, then the world's back
            final boolean[] shipShouldDraw = duck.vs_getShipShouldDraw().get(ship);
            boolean[] worldShouldDraw = null;
            boolean[] shouldDraw = null;
            if (chunkRenderer instanceof final DefaultChunkRenderer defaultChunkRenderer && shipShouldDraw != null) {
                shouldDraw = ((DefaultChunkRendererAccessor) defaultChunkRenderer).vs$getShouldDraw();
                worldShouldDraw = shouldDraw.clone();
                System.arraycopy(shipShouldDraw, 0, shouldDraw, 0, shouldDraw.length);
            }

            drawingShip = true;
            try {
                chunkRenderer.render(newMatrices, renderList, pass,
                    shipCamera, shipFog,
                    worldRendererAccessor.vs$getUseTranslucencySorting(), renderPass, terrainSampler, shipUniforms,
                    uniformBufferManager.getSectionTimeInfo(), stage);
            } finally {
                drawingShip = false;
                if (worldShouldDraw != null) {
                    System.arraycopy(worldShouldDraw, 0, shouldDraw, 0, shouldDraw.length);
                }
            }

            VSGameEvents.INSTANCE.getPostRenderShipSodium().emit(new ShipRenderEventSodium(pass, matrices, x, y, z, ship, renderList));
        });
    }

    public static void renderShips(final SodiumWorldRenderer worldRenderer,
        final RenderSectionManager renderSectionManager, final ChunkSectionLayerGroup group, final RenderPass renderPass,
        final ChunkRenderMatrices matrices, final double x, final double y, final double z,
        final GpuSampler terrainSampler, final @Nullable OitStage stage) {
        if (renderSectionManager == null) {
            return;
        }
        if (group == ChunkSectionLayerGroup.OPAQUE) {
            vsRenderLayer(worldRenderer, renderSectionManager, matrices, DefaultTerrainRenderPasses.SOLID, x, y, z,
                renderPass, terrainSampler, stage);
            vsRenderLayer(worldRenderer, renderSectionManager, matrices, DefaultTerrainRenderPasses.CUTOUT, x, y, z,
                renderPass, terrainSampler, stage);
        } else if (group == ChunkSectionLayerGroup.TRANSLUCENT) {
            vsRenderLayer(worldRenderer, renderSectionManager, matrices, DefaultTerrainRenderPasses.TRANSLUCENT, x, y,
                z, renderPass, terrainSampler, stage);
        }
    }
}
