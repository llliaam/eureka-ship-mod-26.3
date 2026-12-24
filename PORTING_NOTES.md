# Porting notes: VS2 + Eureka, Minecraft 1.20.1 -> 26.3 (Fabric)

## Layout

The workspace root is the VS2 clone itself. Eureka is cloned into `Eureka/` (own repository,
ignored through `.git/info/exclude`). Both use a local branch `port/26.3`. Nothing is pushed.

## Source commits

| Mod | Release | Commit | vs-core |
|---|---|---|---|
| VS2 | `release/2.4.11` | `9a09dd2609d482948f261a02c8103c1ba44ba5c1` | `1.1.0+cf208d8b56` |
| Eureka | `release/1.7.0` | `1eb5bc110edc764d9d45a46ed7c542b103008066` | `1.1.0+1d4a7373e9` (compile only) |

Checked 2026-12-20: no official 26.x branch or tag in either repository. Newest is `1.21.1/main`, used only as an API reference.

## vs-core

`api`, `impl`, `util`, `internal` at `1.1.0+cf208d8b56` all resolve (HTTP 200) from https://maven.valkyrienskies.org.

## Target toolchain (official sources, 2026-12-20)

| Component | Version |
|---|---|
| Minecraft | 26.3 |
| Java | 25 (installed: 25.0.3) |
| Gradle | 9.9.4 |
| Fabric Loom (`net.fabricmc.fabric-loom`) | 1.20.2 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.170.0+26.3 |
| Fabric Language Kotlin | 1.14.4+kotlin.2.5.0 |
| Forge Config API Port | 26.3.1 |

## Baseline 1.20.1 build

Run with the cached Gradle 8.12 on JDK 21, because no JDK 17 is installed and the wrapper's Gradle 8.3 cannot run on JDK 21.
Sources and build files are untouched. Result: pending.

## Decisions

- Base is the official VS2 2.4.11, not the 2.4.12 dev commit (default, awaiting confirmation).
- Mod-compat mixins are left out until the list of server mods is known (default, awaiting confirmation).

## Build changes

- Forge module, Architectury, the publishing scripts and all mod-integration dependencies are gone from the build.
- Mod integrations stay in the tree but are skipped by `isModCompat` in `build.gradle` and removed from the mixin configs.
  `mod_compat/vanilla_renderer` and `mod_compat/optifine_vanilla` are core rendering code and are kept.
- Access widener: `Bee$...` moved to `animal/bee`. Entries still to be redone with the renderer port:
  `LevelRenderer$RenderChunkInfo`, `LevelRenderer$RenderChunkStorage`, `ChunkCompileTask`, `ChunkTaskResult`.
  `RebuildTask` is provisionally mapped to `SectionRenderDispatcher$RenderSection$CompileTask`.

## Equivalent replacements to check in game

- `ConnectionCheckerItem`: item ticking is server-only now, so the smoke markers are sent to the holder by the server.
- `getShipMountedToData`: `passengersRidingOffset + myRidingOffset` became the vertical part of the attachment points. Compare seat height with 1.20.1.
- Ship data is stored as `valkyrienskies:vs_ship_data`, so its file path differs from 1.20.1. Old worlds are not migrated.
- Commands: numeric permission levels from the config are mapped to the new permission sets, levels above 4 are never granted.

## Remaining errors

`:common:compileKotlin`: 414 errors after the toolchain switch, 302 after renaming moved classes,
152 after porting permissions, item data, saved data, config, key bindings and command errors.
Java sources and mixins have not been compiled yet (Kotlin runs first), so this is not the full count.

Static check of 2.4.11 against the 26.3 sources (by class/member name only, signatures not checked yet).

Access widener: 8 of 22 entries point at missing classes: `ChunkRenderDispatcher$...` (3) and `animal/Bee$...` (5).

Classes imported by non-compat code that no longer exist under that name in 26.3 include:
- General: `ResourceLocation`, `ChunkStatus` (old package), `RelativeMovement`, `PortalInfo`, `BlockPathTypes`, `ChunkSerializer`, `DimensionDataStorage`, `CommandRuntimeException`, `BlockUtil`
- Entities: `animal.Bee`, `npc.Villager`, `projectile.AbstractArrow`, `projectile.AbstractHurtingProjectile`
- Rendering: `MultiBufferSource`, `ChunkRenderDispatcher`, `RenderType`, `RenderStateShard`, `BlockRenderDispatcher`, `LightTexture`, `GuiGraphics`, `VertexFormat`, `Tesselator`, `BlockAndTintGetter`
- Network: `ClientboundCustomPayloadPacket`, `DebugPackets`

## Server mods (from liam, 2026-12-20)

World generation: Tectonic, Terralith, Terralith: ReStoned (26.2 only), Stream Reflowing, Moog's structure mods. Gameplay: Simple Voice Chat, Olafs Relatively Placed Blocks, Waystones, Trade Cycling, Traveler's Backpack. Performance: Lithium, C2ME, Krypton, FerriteCore, ServerCore, Chunky.

- None of them needs a VS2 compat mixin that was left out of the build.
- C2ME: upstream commit `55992420` moved the empty shipyard chunk logic from `ChunkMap.readChunk` to the chunk generators to fix C2ME. Keep it there.
- Lithium: `lithium:options` in `fabric.mod.json` turns off `mixin.ai.poi`. Check that the option still exists in the 26.3 version.
- Test order: VS2 and Eureka alone, then C2ME and Lithium, then Krypton and ServerCore, then the rest.
- Books of Dragon (1.21.1) is separate, later work.

## Blocks, entities and assembly (compiles, not tested in game)

- `AbstractHurtingProjectile` has no acceleration vector any more, only a length along the movement. Moving a fireball on or off a ship scales that length; the direction follows the rotated movement.
- Assembly and relocation call `affectNeighborsAfterRemoval` explicitly, because vanilla now skips it without `UPDATE_NEIGHBORS` and 1.20.1 always ran it.
- `VSPhysicsEntity` also overrides `teleportSetPosition`, since teleport commands and portals no longer go through `moveTo`/`snapTo`.
- `VSEntityHandler.applyRenderTransform` takes the entity render state. `MixinEntityRenderDispatcher` has to hand over the entity from the extract step.
- `PacketEntityShipMotion` uses vanilla interpolation lengths instead of a fixed 3 steps for non-living entities.

## Client port: state and renderer design (2026-12-21)

Written: packet listeners, Minecraft, LocalPlayer, ClientLevel, sound and weather mixins. Not tested in game.
Baseline caveat: the untouched 1.20.1 builds of VS2 and Eureka compiled, but their final remapped jars were empty (261 bytes, dev jars fine). Cause not investigated.

Still to write: ClientChunkCache, particles (`LevelRenderer.addParticleInternal` is now `ClientLevel.doAddParticle`), ship renderer, entity and block entity rendering, Camera/GameRenderer, HUD, debug renderers.

Ship renderer plan for 26.3:
- Ship `RenderSection`s (index -1, so the occlusion graph ignores them) live in a per-chunk map in `ViewArea`, created when first visible. `getRenderSection*` looks there first.
- `SectionUpdateTracker` keeps ship dirty states. `getDirtyState` creates missing ones as dirty, which replaces the old `allChanged` hook. `hasAllNeighbors` is true in the shipyard.
- `LevelExtractor.extract`: add visible ship sections every frame before `getChunkSource`, after the world sections; force a frustum update when the mounted ship moves.
- `LevelRenderer.extractSectionDrawGroups`: the world pass skips ship sections. Each ship gets its own `prepareChunkRenders(Indirect)` call in the same mode as the world, then its own `renderGroup`/`renderOit` right after the world's.
- Precision: send section origins as `origin - ref + cameraBlockPos` (`ref` = camera block in ship space) and use the model view `view * T(-cam) * shipToWorld * T(ref + cam - cameraBlockPos)`.
- On ship chunk unload also remove its sections from `visibleSections`, or `compileSections` hits a null section.
- Ship sections always have visibility 1 (no chunk fade, which 1.20.1 did not have).
- Compile queue distance: `SectionTask.getRenderOrigin` runs on worker threads, so store the ship on the section instead of looking it up.

## Client mods (decision 2026-12-20)

liam and the other players use Sodium and Iris on the client. So the Sodium ship rendering (`mod_compat/sodium`, `compat/SodiumCompat`, fabric `compat/sodium`) is in scope and gets ported after the vanilla renderer. Iris shaders on ships must be tested in Phase 4. `ValkyrienCommonMixinConfigPlugin` still looks for the old Sodium class `me.jellysquid.mods.sodium.client.SodiumClientMod`; this must be updated to the current Sodium package, or Sodium would be treated as vanilla.

### Vanilla ship renderer: what was merged or moved (2026-12-21)

- `ViewArea.setDirty` no longer exists. Ship dirty flags live in a new `MixinSectionUpdateTracker`; ship `RenderSection`s are created by `MixinViewAreaVanilla` when a ship section becomes visible.
- `optifine_vanilla.MixinLevelRenderer` removed: its F3+A hook is covered by the tracker creating missing ship dirty states as dirty, and its block entity transform moved to `client.renderer.MixinLevelRenderer`.
- `fix_render_chunk_sorting.MixinRenderChunk` split: distance to camera is now `vanilla_renderer.MixinSectionTask` (worker threads, ship stored on the section), `hasAllNeighbors` is in `MixinSectionUpdateTracker`.
- Block damage (fabric `client.render.MixinLevelRenderer`), hit outline (`client.renderer` + `hit_outline`) and block entities are one wrap of `PoseStack.translate` in `submitBlockEntities`, `submitBlockDestroyAnimation`, `submitTransientBlocks` and `submitBlockOutline`. The breaking texture no longer needs its own vertex consumer because 26.3 builds it from the pose.
- `isInShipyardBorder` and the block damage distance constant moved to `client.renderer.MixinLevelExtractor`.
- Mounted ship frustum update: 1.20.1 replaced vanilla's flag while mounted (so updates vanilla asked for were lost). The port ORs both. This is a deliberate small fix, not a gameplay change.
- `VSGameEvents.ShipStartRenderEvent` / `ShipRenderEvent`: `renderType` became `layerGroup: ChunkSectionLayerGroup` because 26.3 draws terrain per layer group. Eureka does not use these events.
- Sodium calls in `MixinClientChunkCache` are kept and do not compile until the Sodium compat is ported (next step after the rest of the client).
- Camera on a mounted ship: 1.20.1 hooked `GameRenderer.renderLevel` before `prepareCullFrustum` and rotated the pose stack. 26.3 builds frustum and view matrix inside `Camera.update` from the camera quaternion, so `client.MixinCamera` replaces `alignWithEntity` while mounted, and the rotation now follows the 26.3 convention (looks down -Z). The far plane hook (`getDepthFar`) moved there too.
- Crosshair picking moved from `GameRenderer.pick` to `LocalPlayer.pick`: new `client.player.MixinLocalPlayerPick`. The range check that was a `distanceToSqr` in 1.20.1 is `closerThan` in `filterHitResult` now.
- Ship render transforms and interpolated entity positions: set at the start of `GameRenderer.update` (before the camera) and restored at the end of `GameRenderer.extract` (after entity render states are built), instead of around `GameRenderer.render`.
- Entity rendering on ships: 1.20.1 applied the ship transform inside `EntityRenderDispatcher.render`. 26.3 splits this into `extractEntity` (entity available, VS2's per-frame entity positions valid) and `submit` (render state only). `shipyard_entities.MixinEntityRenderDispatcher` now runs the same 1.20.1 code at the end of `extractEntity` into a fresh pose stack, stores the pose on the render state (`EntityRenderStateDuck`, camera relative, plus the camera position used), and applies it right before `EntityRenderer.submit` (pop/push + translate correction, or append for passengers of shipyard vehicles). `distanceToSqr(DDD)` no longer exists in 26.3 (no caller to port); `distanceToSqr(Entity)` is ported literally, including its upstream quirk of measuring the entity against its own position.
- Name tags on ships: the translate is now inside `SubmitNodeCollector.submitNameTag`, so the inverse ship rotation is applied before the call and the attachment point is rotated by the ship, which gives the same pose.
- Leashes: `render_leashes.MixinMobRenderer` became `render_leashes.MixinEntityRenderer` (leash extraction and leash-holder culling moved there). Quad leashes (new since 1.20.1) are not ship-aware, same as upstream for anything it did not handle.
- Block entity distance check: `render` → `tryExtractRenderState`, using the dispatcher's `cameraPos` and the block entity's own level.
- Particles: `transform_particles.MixinLevelRenderer` (addParticleInternal) became `transform_particles.MixinClientLevel` (doAddParticle, same distance check and arguments).
- VS2 HUD text: `Gui.renderEffects` → `Hud.extractEffects`. Text color made explicitly opaque (`ARGB.opaque`), because 26.3 treats colors as ARGB while 1.20.1 drew zero-alpha colors opaque.
- F3 lines: `DebugScreenOverlay.getGameInformation/getSystemInformation` are gone. The same lines are now debug screen entries (`client.debug.VSDebugScreenEntries`: ships_loaded, dragged_by, looking_at_ship), registered at the end of `DebugScreenEntries` static init and set to show with the F3 overlay in the default debug profile, so F3 shows them like 1.20.1. They can also be toggled in the 26.3 debug options screen.
- Ship debug boxes (F3+B): 26.3 draws debug lines as gizmos in world coordinates from `DebugRenderer.emitGizmos`. Same boxes, colors and conditions; the 1.20.1 pose transform is applied to the points, xray = `setAlwaysOnTop`, the fading force line is drawn as 8 segments because a gizmo line has one color.
- Pathfinding debug (only active with the upstream JVM flag, off by default): `DebugPackets` is gone; paths now travel through the `ENTITY_PATHS` debug subscription. With renderPathfinding on, the client requests it and the server allows it for that player (1.20.1 sent it to everyone); the pathfinding renderer is added in `refreshRendererList`, so toggling the config applies on the next debug renderer refresh. `PathAccessor` removed (no users).
- `client.renderer.MixinEntityRenderer` culling wrap: `Entity.getBoundingBoxForCulling()` → `EntityRenderer.getBoundingBoxForCulling(Entity, float)` (ordinal 0 in shouldRender).
- mixcheck: 187 mixin files, 4 reported, all checker limitations (JOML target of Matrix4fAccessor, synthetic `this$0` in the bee goal mixins, verified with javap).

## Sodium compat (Sodium 0.9.2 for 26.3, later extended to 0.9.4, see Phase 4)
- Built against `maven.modrinth:sodium:mc26.3-0.9.2-fabric` (compileOnly, Modrinth maven). `fabric.mod.json` breaks `sodium <0.9.2` (was `<0.5.8`), because the mixins target Sodium 0.9 internals. Plugin detects Sodium through `net.caffeinemc.mods.sodium.client.SodiumClientMod`.
- Sodium 0.9 replaced most of the renderer that 1.20.1 hooked. Same behaviour, new hooks:
  - Ship render lists: built at the end of `RenderSectionManager.finalizeRenderLists` (was `createTerrainRenderList`), one `VisibleChunkCollector` per ship over its active chunks, sorted with the camera in ship space.
  - Ship section builds: Sodium 0.9 only builds sections reached by its cull graph around the camera, so pending ship sections are submitted at the end of `submitDeferredSectionTasks`, closest first (1.20.1 merged the ship rebuild lists into Sodium's).
  - Draw commands: Sodium 0.9 prepares them once per frame in `prepareChunkRendering`; ships are prepared there too with their ship-space camera. The per-pass "should draw" flags of the chunk renderer are kept per ship and swapped in while a ship is drawn.
  - Drawing: after `SodiumWorldRenderer.drawChunkLayer` (the 1.20.1 Fabric hook, now in common), per ship and pass, with the same model-view matrix and fog scaling as 1.20.1. The matrices live in a once-per-frame uniform buffer in 0.9, so each ship's uniforms are written through Sodium's own `UniformBufferManager.update` and the world's are put back.
  - Block entities: `extractBlockEntities` runs again for each ship list (1.20.1: `renderBlockEntities`), without repeating global block entities; the crumbling overlay pose is moved with the ship like the vanilla path.
  - `ChunkTracker.updateMerged`, `RenderSection.getSquaredDistance`, `isEntityVisible` ported with the same logic.
  - The Fabric-only `compat/sodium/MixinSodiumWorldRenderer` was merged into the common one.
- Not covered, same as 1.20.1: occlusion culling of ship sections, translucency sorting relative to the ship camera.

## First runtime start (dev client)
- Final jar: 26.3 has no remapJar, so the Fabric `jar` task now takes the shadow jar's content (vs-core etc.) and Loom nests the included jars into it (the jar was empty before; see Phase 1 note).
- Dev runtime: the common source set is grouped into the `valkyrienskies` mod (`loom.mods`), as Architectury did, so the access widener and common mixin config are found.
- Every VS2 mixin target was force-loaded once in the dev client (vanilla and with Sodium 0.9.2) with no apply errors. Fixed on the way:
  - `Entity.calculateViewVector`/`calculateUpVector` are static in 26.3. The ship rotation is applied at the same call sites that called them in 1.20.1 (`getViewVector`, `getLookAngle`, `getHandHoldingItemAngle`, `getUpVector`), checked against the 1.20.1 bytecode. New 26.3 callers (`getHeadLookAngle`, `Item`, `LivingEntity`, nautilus) are not wrapped, same as 1.20.1 where they did not exist or did their own math.
  - `ConduitBlockEntity.updateDestroyTarget`, `PlayerList.placeNewPlayer`, `LandRandomPos.generateRandomPosTowardDirection`: handler arguments updated to the 26.3 signatures.
- `ClipContext(Vec3, Vec3, Block, Fluid, Entity)` now delegates to `this(..., CollisionContext.of(entity))`, so the Fabric explosion `ClipContextMixin` handler is static (it runs before the object exists). Same behaviour.

## First in-game test (dev client, singleplayer), 2026-12-21
Automated with a temporary dev-only driver (not committed): create a world, assemble a 5x5 plank ship with glass, chest, torch and water in the air, log server and client ship positions, save and quit, reopen.
- Vanilla renderer: ship assembles, falls with physics, lands on terrain (server and client positions agree), renders with block entity (chest) and water. After reopening, the ship is still there at the same spot and loads on the client.
- With Sodium 0.9.2: same results, ship renders through the Sodium path.
- Note (unchanged vs-core behaviour, not a port issue): ships only load on a client within vs-core's ship load range of the player; a ship ~130 blocks away loaded once the player came closer.

## Dedicated server test, 2026-12-21
Run on a copy of the private server's setup (same mods and config, new world, localhost only), with a client that has the same mods.
- Server starts and stops normally with VS2 next to all 26 server mods (Lithium 0.26.6, Krypton, ServerCore, FerriteCore, Terralith, Tectonic, Simple Voice Chat, Waystones, Traveler's Backpack, ...). The 94 mixin targets that exist on a dedicated server all load without errors.
- Ship assembled on the server, fell, landed in sync with the client. After a server restart it was at the same place with all 28 blocks. The client of the second round also had Sodium 0.9.2.
- Fixed: Kotlin 2.5 targeting JVM 25 compiles `when (x) { is A -> ... }` to an invokedynamic type switch that loads every listed class. `VsApiImpl.getShipWorld` names `ClientLevel`, which crashed the dedicated server on the first ship packet. The build now uses `-Xwhen-expressions=inline` (instanceof chains, as in 1.20.1). Eureka needs the same option.
- `VSTester moved while colliding with unloaded ships!` is logged for a few ticks right after assembly; it is an existing VS2 message.
- `/stop` typed before the first tick ends fails with an NPE in `Commands`. Same without VS2, so it is not from the port.
- Not tested yet: C2ME (not installed on the server), two players, Iris.

## Eureka port (Phase 3), 2026-12-21
Source: Eureka release/1.7.0 `1eb5bc11`, built against the VS2 jar of this port. Every Eureka feature is ported except the Ponder scenes: Ponder comes with Create, which has no 26.3 release. Their sources stay in the repo, uncompiled.
- `onRemove`: its vanilla successor `affectNeighborsAfterRemoval` only runs when the block type changes and neighbours are updated, while `onPlace` still runs for property changes. The balloon, floater, anchor and helm counters of a ship would drift. A small mixin (`LevelChunkMixin`) calls Eureka's blocks at the place where 1.20.1 called `onRemove`.
- Fuel: burn times are data driven in 26.3 (`COOKING_FUEL` component). They are read as a plain furnace would, on the server. Coal 1600, stick 100, lava bucket 20000, as in 1.20.1. Client-side checks only ask whether the item is a fuel.
- Engine contents: vanilla now drops the contents of any removed container. The engine opts out, because Eureka drops its fuel itself and only when a player breaks it.
- Engine and helm screens: no darkened background and no item tooltips, because the 1.20.1 screens did not call either. 26.3 does both by default.
- Helm wheel: drawn without ambient occlusion with the light and shading of its position. The wheel models are looked up on every frame instead of once, so a resource reload no longer leaves stale models.
- Standing at the helm: set in the player's render state (`AvatarRendererMixin`), because 26.3 models no longer see the entity.
- `assemble_blacklist`: `#tall_flowers` is gone and `#flowers` now contains the spore blossom. Flowers that no other listed tag covers are listed by name, so the same 1.20.1 blocks are excluded. New 26.3 blocks follow the listed vanilla tags.
- Recipe advancements: their item conditions use a key that 1.20.1 already ignored ("item", "tag" instead of "items"), so they unlock on the first item picked up. Kept as is.
- Dev runs load the VS2 jar through `fabric.addMods`; on the classpath its bundled log4j hides the game's.
- VS2 fix found here: since 1.20.2 entities are only sent when their chunk is in the player's view, which never holds in the shipyard. Seats never reached the client, so helms could not be used. `MixinChunkMap$TrackedEntity` skips that check for entities on ships.

### Eureka in-game test on the server copy
Dedicated server with all server mods, one client with Sodium 0.9.2, temporary driver (not committed).
- 32 recipes, 6 advancements, 29 blocks with loot tables, tags and flammability loaded; no model or texture warnings from Eureka.
- Helm assembles the ship. The player sits at the helm, rises with the balloons, sails and turns with the engine burning coal. Helm and engine screens draw correctly.
- Redstone on the anchor and floater, and removing a balloon, change the counters correctly.
- After a server restart: same ship, position, counters and fuel; steering works; disassembly puts all 54 blocks back in the world and removes the ship.
- The rest was tested in Phase 4, see below.

## Full test (Phase 4), 2026-12-21
Copy of the real server with all its mods plus C2ME 0.4.2-alpha.0.126, two clients, temporary driver (not committed).

Passed:
- Crafting: all 32 recipes through the real crafting menu, 29 item kinds.
- Player actions: helm placed by hand, engine fuelled, Assemble, Align and Disassemble clicked in the helm screen.
- Controls: up, down, forward, reverse, turn, cruise, align.
- Two players: passenger is carried along, driver change, blocks broken on the ship are seen by both, both rejoin on the deck after a server restart.
- Restart: ship, position and blocks persist; disassembly returns every block.
- Rendering: `retro_helms` pack; Complementary Unbound with both client sets below.

Client mod sets tested: a copy of liam's Lunar Client folder (Sodium 0.9.2, Iris 1.11.7, Voxy 0.2.20 and the rest), and Sodium 0.9.4 with Iris 1.12.3. Voxy 0.2.20 needs Sodium 0.9.2 or 0.9.3 and breaks with Iris 1.12+. Lunar Client itself was not tested.

Fixed during this phase:
- Riders sat 0.175 too low: 26.3 has a different default vehicle attachment for players, so `ShipMountingEntity` corrects it.
- Sodium 0.9.3 added the camera to `UniformBufferManager.update`. `SodiumCompat` looks up either form, so 0.9.2 to 0.9.4 work. Built against 0.9.2.
- JOML and log4j are no longer bundled. The old JOML in the jar crashed Iris (`Vector3f.set(Vector4fc)`).
- C2ME overwrites `PersistentEntitySectionManager.processUnloads` at priority 1100, so the VS2 mixins for that class use priority 1200, and the Fabric guard wraps the method instead of its `removeIf` call.
- Voxy hooks Sodium's chunk renderer and drew its terrain again for every ship from the shipyard. `mod_compat/voxy/MixinVoxyRenderSystem` skips it while a ship is drawn. This is new compared to 1.20.1.

Known behaviour, same as 1.20.1 (not changed):
- Disassembly rounds the ship to whole blocks. If that moves the deck up, players standing on it are inside the blocks and fall through. The assembler code is unchanged and `VoxelShape.collideX` has the same bytecode in 1.20.1 and 26.3. Not compared by playing 1.20.1.
- While Align is on, a ship without a driver coasts.
- Wing and flap models log missing textures.

Not tested: Lunar Client, ServerCore and Chunky with ships specifically, long sessions with many players.

## Lunar Client crash (Jackson), 2026-12-21
- Joining crashed with `NoSuchFieldError: StreamReadCapability.EXACT_FLOATS`. Lunar has an older Jackson on its class path that wins over the one bundled in the VS2 jar. Its SnakeYAML is a different version too.
- `gradle/relocate-jackson.gradle` moves both libraries in the finished jar to `org.valkyrienskies.libs`. Eureka has a copy, because its ship attachment uses Jackson annotations. Other addons need the same.
- Shadow's `relocate` must not be used here: on Windows it mixed up 1220 vs-core classes whose names only differ in case.
- The dev client runs Eureka's classes without relocation, so ship saving has to be tested with the built jars.
- Reproduced with Jackson 2.13.4 loaded before VS2 (same error), then passed with the new jars under the same conditions: ship from an old save, new ship, save and restart. Confirmed in Lunar on the real server the same day.

## Lunar Client stops in the main menu, 2026-12-21
- Lunar creates a `ClientLevel` in its main menu to show the player. `MixinClientLevel.postInit` then called `addDimension` on the dummy ship world, which throws `NotImplementedError`. Depending on where Lunar creates the level, the error is either caught or stops the render thread. The 1.20.1 code has the same problem.
- `Minecraft.hasShipObjectWorld` now guards the three places that can run without a joined world. Nothing changes inside a world.
- Reproduced by creating a level and a player in the main menu: fails with the old jar, passes with the new one. A two client round with a saved ship passed as well.
- "Requested getShipObjectWorld() but failed returning dummy world" is still logged in the menu. It is only a warning.

## Changes to gameplay asked for by liam (not in 1.20.1)

- 2026-12-21: assembling something that stands in water no longer leaves a hole in the water. `ShipAssembler.moveBlocksFromTo` fills the assembled blocks below the water surface, and the air they kept dry (inside of a hull), with water sources. The rules are in `AssemblyWaterFill`. Only when assembling from the world, not when a ship is split. Disassembly is unchanged.
  - Tested on a server without players, same spots with the old and new jar. Water blocks missing after assembly, old -> new: Moog's `long_ship` 356 -> 0, `hauling_ship_1` 141 -> 0, `ship_small` 91 -> 0, `rare_travel_ship` 103 -> 0. Also a sealed house and a single block under water, a house on dry land below sea level (stays dry) and a tank with water in the air (no spill).
  - Not tested with a client. Because the sea is back, it is also inside the hull below the waterline, like for every ship that sails.

## Blurry ship textures with Voxy and a shader pack on Lunar Client

- Voxy unbinds the texture samplers and Lunar skips binding them again, so ships were drawn without the block sampler. `MixinVoxyRenderSystem` puts them back. Confirmed by liam that turning Voxy rendering off fixes it; the fix itself is not tested in game yet.

## Bug round, 2026-12-23

- Cushions (new in 26.x) had no `vs_entities` entry, so VS moved them out of the shipyard and they broke at their next survival check (every 5 s). `data/minecraft/vs_entities/cushion.json` handles them like item frames. Tested: a cushion placed on a ship stayed for 440+ ticks.
- Reconnecting on a moving ship: in 26.3 the client shows a loading screen after the server placed the player, and the ship moves on meanwhile. `MixinServerPlayer` (teleport_reconnected_player_to_ship) now keeps the player on its spot of the ship until the client reports it has loaded (`MixinServerGamePacketListenerImpl.markClientLoaded`), then sends the client there, and again whenever it is more than 3 blocks off, until it has stood on the ship for 20 ticks (200 ticks at most). The resend is needed because the client's first ticks drag it by the whole distance the ship moved during loading. Tested with two clients, ship at 9 blocks/s: the player came back within 2.5 blocks of its spot and stayed on the ship.
- Not reproduced locally: other players lagging behind on a moving ship (offset under 0.3 blocks in a smooth run; it grows to many blocks when ship updates arrive in bursts, as with a slow connection), a ship disappearing in third person (24 angles tried), a ladder carrying a player up on a moving ship.
- Moog's ocean ships: liam's server logs show ~5,850 block assemblies that worked; the water fix was not installed there yet.
- Branch `port/26.3-dry-waterlogged` (pushed as `vs2/port-26.3-dry-waterlogged`, not merged): waterlogged blocks assembled from the world lose their water. Waiting for liam's choice. Tested on four Moog's ships: 0 waterlogged blocks on the ships, sea intact.
- Seen in liam's server log, not VS: `Failed to save chunk ... ArrayIndexOutOfBoundsException` in the light engine's section map (concurrent access, most likely C2ME/ScalableLux).

## Bug round, 2026-12-24

Reported by liam: scaffolding on a ship acts like a full block, closing a trapdoor over your head on a ship does not
make you crawl, and the compass resets while steering. The code behind all three is the same in VS2 2.4.11 for 1.20.1 (not
tried there); they are fixed
here as port fixes, each marked "Not in 1.20.1" in the code.

- Scaffolding: ship block shapes were asked for with the entity's world height, compared against the block's
  shipyard height. `EntityShipCollisionUtils.shipCollisionContext` now gives the entity's height in the ship.
  Sneaking down from the top was then still held up by VS2's own sneak edge back-off (`entity_collision.MixinPlayer`),
  which now only runs while the player is on the ground, as vanilla does. Sneaking down inside the column needs the
  scaffolding check in `LivingEntity.handleOnClimbable` to see ship blocks (`ladders.MixinLivingEntity`).
- Crawling: `player_pose.MixinPlayer` also checks ship blocks in `canPlayerFitWithinBlocksAndEntitiesWhen`, and
  updates the pose before the move when a ship block overlaps the player, so the ship collision does not push the
  player into the deck first.
- Compass: `compass.MixinCompassAngleState` uses the world position and turn of a player seated on a ship (or of an
  item frame on a ship).
- Tested with a client on a ship that was raised and turned 50 degrees: walking into scaffolding, climbing it,
  standing on top, sneaking down to the deck; sneak walking to the deck edge still stops there; crawling under a
  closed trapdoor and standing up after it is removed; the compass needle matches the expected angle standing,
  seated, and seated while the ship turns.
