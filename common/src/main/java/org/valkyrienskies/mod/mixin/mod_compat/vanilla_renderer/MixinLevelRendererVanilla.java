package org.valkyrienskies.mod.mixin.mod_compat.vanilla_renderer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.oit.OitRenderPassProvider;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3d;
import org.joml.primitives.AABBd;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.core.api.ships.properties.ShipTransform;
import org.valkyrienskies.mod.client.ShipSectionsToRender;
import org.valkyrienskies.mod.common.VSClientGameUtils;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.config.ShipRenderer;
import org.valkyrienskies.mod.common.config.ShipRendererKt;
import org.valkyrienskies.mod.common.hooks.VSGameEvents;
import org.valkyrienskies.mod.common.util.VectorConversionsMCKt;
import org.valkyrienskies.mod.mixin.accessors.client.render.LevelExtractorAccessor;
import org.valkyrienskies.mod.mixin.accessors.client.render.SectionOcclusionGraphAccessor;
import org.valkyrienskies.mod.mixinducks.client.render.IVSViewAreaMethods;
import org.valkyrienskies.mod.mixinducks.client.render.LevelRendererVanillaDuck;
import org.valkyrienskies.mod.mixinducks.client.render.SectionUpdateTrackerDuck;
import org.valkyrienskies.mod.mixinducks.mod_compat.vanilla_renderer.LevelRendererDuck;

/**
 * Renders ship chunks with the vanilla renderer.
 *
 * <p>The visible sections of ships are appended to the end of {@link LevelRenderer#visibleSections()}, so vanilla
 * keeps compiling them and extracts their block entities. When terrain is drawn, the world pass skips them and every
 * ship is drawn with its own transform right after the world.
 */
@Mixin(value = LevelRenderer.class, priority = 999)
public abstract class MixinLevelRendererVanilla implements LevelRendererDuck, LevelRendererVanillaDuck {

    @Unique
    private final WeakHashMap<ClientShip, ObjectArrayList<RenderSection>> vs$shipRenderSections = new WeakHashMap<>();
    @Unique
    private final LongOpenHashSet vs$visibleShipSections = new LongOpenHashSet();
    // Number of ship sections at the end of [visibleSections]
    @Unique
    private int vs$shipSectionCount = 0;
    @Unique
    private final List<ShipSectionsToRender> vs$shipSectionsToRender = new ArrayList<>();

    // Set while the draws of one ship are prepared
    @Unique
    private @Nullable ObjectArrayList<RenderSection> vs$preparingShipSections = null;
    @Unique
    private int vs$originOffsetX;
    @Unique
    private int vs$originOffsetY;
    @Unique
    private int vs$originOffsetZ;

    @Shadow
    @Final
    private ObjectArrayList<RenderSection> visibleSections;
    @Shadow
    private @Nullable ViewArea viewArea;
    @Shadow
    @Final
    private SectionOcclusionGraph sectionOcclusionGraph;
    @Shadow
    @Final
    private LevelRenderState levelRenderState;

    @Override
    public void vs$setNeedsFrustumUpdate() {
        ((SectionOcclusionGraphAccessor) this.sectionOcclusionGraph).getNeedsFrustumUpdate().set(true);
    }

    /**
     * Add ship render sections to [visibleSections]. Called every frame, like the 1.20.1 setupRender hook.
     */
    @Override
    public void vs$addShipVisibleChunks(final Frustum frustum) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null || this.viewArea == null) {
            return;
        }
        final IVSViewAreaMethods viewAreaMethods = (IVSViewAreaMethods) this.viewArea;
        for (final ClientShip shipObject : VSGameUtilsKt.getShipObjectWorld(level).getLoadedShips()) {
            if (ShipRendererKt.getShipRenderer(shipObject) != ShipRenderer.VANILLA) {
                continue;
            }

            // Don't bother rendering the ship if its AABB isn't visible to the frustum
            if (!frustum.isVisible(VectorConversionsMCKt.toMinecraft(shipObject.getRenderAABB()))) {
                continue;
            }

            shipObject.getActiveChunksSet().forEach((x, z) -> {
                final LevelChunk levelChunk = level.getChunk(x, z);
                for (int y = level.getMinSectionY(); y <= level.getMaxSectionY(); y++) {
                    // Don't add ship sections more than once
                    final long sectionNode = SectionPos.asLong(x, y, z);
                    if (vs$visibleShipSections.contains(sectionNode)) {
                        continue;
                    }
                    // If the chunk section is empty then skip it
                    final LevelChunkSection levelChunkSection =
                        levelChunk.getSection(level.getSectionIndexFromSectionY(y));
                    if (levelChunkSection.hasOnlyAir()) {
                        continue;
                    }

                    // If the chunk isn't in the frustum then skip it
                    final AABBd b2 = new AABBd((x << 4) - 6e-1, (y << 4) - 6e-1, (z << 4) - 6e-1,
                        (x << 4) + 15.6, (y << 4) + 15.6, (z << 4) + 15.6)
                        .transform(shipObject.getRenderTransform().getShipToWorld());
                    if (!frustum.isVisible(VectorConversionsMCKt.toMinecraft(b2))) {
                        continue;
                    }

                    final RenderSection section = viewAreaMethods.vs$getOrCreateShipSection(x, y, z, shipObject);
                    if (section == null) {
                        continue;
                    }
                    vs$shipRenderSections.computeIfAbsent(shipObject, k -> new ObjectArrayList<>()).add(section);
                    vs$visibleShipSections.add(sectionNode);
                    this.visibleSections.add(section);
                    vs$shipSectionCount++;
                }
            });
        }
    }

    @Inject(method = "clearVisibleSections", at = @At("HEAD"))
    private void clearShipSections(final CallbackInfo ci) {
        vs$shipRenderSections.forEach((ship, sections) -> sections.clear());
        vs$visibleShipSections.clear();
        vs$shipSectionCount = 0;
    }

    @Override
    public void vs$unloadShipChunk(final int chunkX, final int chunkZ) {
        if (this.viewArea != null) {
            ((IVSViewAreaMethods) this.viewArea).unloadChunk(chunkX, chunkZ);
        }
        final SectionUpdateTracker tracker =
            ((LevelExtractorAccessor) Minecraft.getInstance().levelExtractor).getSectionUpdateTracker();
        if (tracker != null) {
            ((SectionUpdateTrackerDuck) tracker).vs$unloadShipChunk(chunkX, chunkZ);
        }
        // Forget the sections of this chunk, otherwise vanilla would try to compile or draw sections that are gone
        final int firstShipSection = this.visibleSections.size() - vs$shipSectionCount;
        for (int i = this.visibleSections.size() - 1; i >= firstShipSection; i--) {
            final long sectionNode = this.visibleSections.get(i).getSectionNode();
            if (SectionPos.x(sectionNode) == chunkX && SectionPos.z(sectionNode) == chunkZ) {
                this.visibleSections.remove(i);
                vs$shipSectionCount--;
                vs$visibleShipSections.remove(sectionNode);
            }
        }
        vs$shipRenderSections.forEach((ship, sections) -> sections.removeIf(section ->
            SectionPos.x(section.getSectionNode()) == chunkX && SectionPos.z(section.getSectionNode()) == chunkZ));
        vs$setNeedsFrustumUpdate();
    }

    /**
     * Fix the distance to render sections, so that MC doesn't think ship sections are too far away
     */
    @WrapOperation(
        method = "compileSections",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"
        )
    )
    private double includeShipSectionsInNearSections(final BlockPos b, final Vec3i v,
        final Operation<Double> distSqr) {
        return VSGameUtilsKt.squaredDistanceBetweenInclShips(
            Minecraft.getInstance().level, b.getX(), b.getY(), b.getZ(), v.getX(), v.getY(), v.getZ()
        );
    }

    // region Drawing

    @WrapOperation(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;prepareChunkRenders(Lorg/joml/Matrix4fc;Z)Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;"
        )
    )
    private ChunkSectionsToRender prepareShipChunkRenders(final LevelRenderer instance, final Matrix4fc modelView,
        final boolean respectTranslucentOrder, final Operation<ChunkSectionsToRender> prepareChunkRenders) {
        return vs$prepareWorldAndShips(instance, modelView, respectTranslucentOrder, prepareChunkRenders);
    }

    @WrapOperation(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;prepareChunkRendersIndirect(Lorg/joml/Matrix4fc;Z)Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;"
        )
    )
    private ChunkSectionsToRender prepareShipChunkRendersIndirect(final LevelRenderer instance,
        final Matrix4fc modelView, final boolean respectTranslucentOrder,
        final Operation<ChunkSectionsToRender> prepareChunkRendersIndirect) {
        return vs$prepareWorldAndShips(instance, modelView, respectTranslucentOrder, prepareChunkRendersIndirect);
    }

    /**
     * Prepares the world draws, then the draws of every ship with the same method, so all of them use the same buffer
     * layout. Each ship gets its own model view matrix.
     *
     * <p>The terrain shader computes {@code Position + (ChunkPosition - CameraBlockPos) + CameraOffset}, where
     * CameraBlockPos is the camera block and CameraOffset is {@code CameraBlockPos - camera}. For a ship, ChunkPosition
     * is set to {@code origin - ref + CameraBlockPos}, where {@code ref} is the block closest to
     * {@code cameraInShip + CameraOffset}. Then the model view matrix
     * {@code view * T(-camera) * shipToWorld * T(ref - CameraOffset)} maps the vertices to the right place, and all
     * large numbers cancel out in double precision.
     */
    @Unique
    private ChunkSectionsToRender vs$prepareWorldAndShips(final LevelRenderer instance, final Matrix4fc modelView,
        final boolean respectTranslucentOrder, final Operation<ChunkSectionsToRender> prepare) {
        vs$shipSectionsToRender.clear();
        final ChunkSectionsToRender worldSections = prepare.call(instance, modelView, respectTranslucentOrder);

        final CameraRenderState camera = this.levelRenderState.cameraRenderState;
        final Vec3 cam = camera.pos;
        final int cameraBlockX = Mth.floor(cam.x);
        final int cameraBlockY = Mth.floor(cam.y);
        final int cameraBlockZ = Mth.floor(cam.z);
        final double cameraOffsetX = cameraBlockX - cam.x;
        final double cameraOffsetY = cameraBlockY - cam.y;
        final double cameraOffsetZ = cameraBlockZ - cam.z;

        for (final Map.Entry<ClientShip, ObjectArrayList<RenderSection>> entry : vs$shipRenderSections.entrySet()) {
            final ObjectArrayList<RenderSection> sections = entry.getValue();
            if (sections.isEmpty()) {
                continue;
            }
            final ClientShip ship = entry.getKey();
            final ShipTransform shipTransform = ship.getRenderTransform();
            final Vector3d cameraShipSpace =
                shipTransform.getWorldToShip().transformPosition(new Vector3d(cam.x, cam.y, cam.z));
            final int refX = (int) Math.floor(cameraShipSpace.x + cameraOffsetX + 0.5);
            final int refY = (int) Math.floor(cameraShipSpace.y + cameraOffsetY + 0.5);
            final int refZ = (int) Math.floor(cameraShipSpace.z + cameraOffsetZ + 0.5);

            final Matrix4d shipModelView = new Matrix4d()
                .translation(-cam.x, -cam.y, -cam.z)
                .mul(shipTransform.getShipToWorld())
                .translate(refX - cameraOffsetX, refY - cameraOffsetY, refZ - cameraOffsetZ);
            final Matrix4f modelViewWithShip = new Matrix4f(modelView).mul(new Matrix4f(shipModelView));

            vs$preparingShipSections = sections;
            vs$originOffsetX = cameraBlockX - refX;
            vs$originOffsetY = cameraBlockY - refY;
            vs$originOffsetZ = cameraBlockZ - refZ;
            final ChunkSectionsToRender shipSections;
            try {
                shipSections = prepare.call(instance, modelViewWithShip, respectTranslucentOrder);
            } finally {
                vs$preparingShipSections = null;
            }

            final PoseStack poseStack = new PoseStack();
            poseStack.mulPose(camera.viewRotationMatrix);
            VSClientGameUtils.transformRenderWithShip(shipTransform, poseStack,
                cameraShipSpace.x(), cameraShipSpace.y(), cameraShipSpace.z(), cam.x, cam.y, cam.z);
            vs$shipSectionsToRender.add(new ShipSectionsToRender(ship, sections, shipSections, poseStack));
        }
        return worldSections;
    }

    /**
     * The world pass only draws the world sections at the start of [visibleSections], a ship pass only the sections of
     * that ship.
     */
    @WrapOperation(
        method = "extractSectionDrawGroups",
        at = @At(
            value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;iterator()Lit/unimi/dsi/fastutil/objects/ObjectListIterator;"
        )
    )
    private ObjectListIterator<RenderSection> iterateWorldOrShipSections(final ObjectArrayList<RenderSection> list,
        final Operation<ObjectListIterator<RenderSection>> iterator) {
        if (vs$preparingShipSections != null) {
            return iterator.call(vs$preparingShipSections);
        }
        if (list == this.visibleSections && vs$shipSectionCount > 0) {
            return list.subList(0, list.size() - vs$shipSectionCount).iterator();
        }
        return iterator.call(list);
    }

    @WrapOperation(
        method = "extractSectionDrawGroups",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;getRenderOrigin()Lnet/minecraft/core/BlockPos;"
        )
    )
    private BlockPos shipSectionOriginNearCamera(final RenderSection section, final Operation<BlockPos> getRenderOrigin) {
        final BlockPos origin = getRenderOrigin.call(section);
        if (vs$preparingShipSections == null) {
            return origin;
        }
        return origin.offset(vs$originOffsetX, vs$originOffsetY, vs$originOffsetZ);
    }

    /**
     * Draw the ships right after the world terrain of the same layers, like 1.20.1 did after renderChunkLayer.
     */
    @WrapOperation(
        method = {"executeSolid", "executeClassicTransparency"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/textures/GpuSampler;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Z)V"
        )
    )
    private void renderShipsAfterWorld(final ChunkSectionsToRender worldSections, final ChunkSectionLayerGroup group,
        final RenderPass renderPass, final GpuSampler sampler, final GpuTextureView atlas,
        final boolean renderWireframeTerrain, final Operation<Void> renderGroup) {
        renderGroup.call(worldSections, group, renderPass, sampler, atlas, renderWireframeTerrain);
        vs$renderShips(group, ship -> renderGroup.call(
            ship.chunkSectionsToRender(), group, renderPass, sampler, atlas, renderWireframeTerrain));
    }

    @WrapOperation(
        method = "executeOit",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderOit(Lcom/mojang/renderpearl/api/textures/GpuSampler;Lnet/minecraft/client/renderer/oit/OitStage;Lnet/minecraft/client/renderer/oit/OitRenderPassProvider$Parameters;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V"
        )
    )
    private void renderShipsAfterWorldOit(final ChunkSectionsToRender worldSections, final GpuSampler sampler,
        final OitStage stage, final OitRenderPassProvider.Parameters params, final GpuTextureView atlas,
        final GpuTextureView lightmap, final Operation<Void> renderOit) {
        renderOit.call(worldSections, sampler, stage, params, atlas, lightmap);
        vs$renderShips(ChunkSectionLayerGroup.TRANSLUCENT, ship -> renderOit.call(
            ship.chunkSectionsToRender(), sampler, stage, params, atlas, lightmap));
    }

    @Unique
    private void vs$renderShips(final ChunkSectionLayerGroup group,
        final java.util.function.Consumer<ShipSectionsToRender> draw) {
        final LevelRenderer self = LevelRenderer.class.cast(this);
        final CameraRenderState camera = this.levelRenderState.cameraRenderState;
        final PoseStack poseStack = new PoseStack();
        poseStack.mulPose(camera.viewRotationMatrix);

        VSGameEvents.INSTANCE.getShipsStartRendering().emit(new VSGameEvents.ShipStartRenderEvent(
            self, group, poseStack, camera.pos.x, camera.pos.y, camera.pos.z, camera.projectionMatrix
        ));

        for (final ShipSectionsToRender ship : vs$shipSectionsToRender) {
            final var event = new VSGameEvents.ShipRenderEvent(
                self, group, ship.poseStack(), camera.pos.x, camera.pos.y, camera.pos.z, camera.projectionMatrix,
                ship.ship(), ship.sections()
            );
            VSGameEvents.INSTANCE.getRenderShip().emit(event);
            draw.accept(ship);
            VSGameEvents.INSTANCE.getPostRenderShip().emit(event);
        }
    }
    // endregion
}
