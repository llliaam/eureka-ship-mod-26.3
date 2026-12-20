package org.valkyrienskies.mod.util

import com.mojang.serialization.MapCodec
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.util.ProblemReporter
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.storage.TagValueInput
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

private val COMPOUND_MAP_CODEC: MapCodec<CompoundTag> = MapCodec.assumeMapUnsafe(CompoundTag.CODEC)

/** Writes every entry of [tag] directly into this output, keeping the NBT layout used before 1.21.6 */
@Suppress("DEPRECATION")
fun ValueOutput.putAllFrom(tag: CompoundTag) = store(COMPOUND_MAP_CODEC, tag)

/** Reads this input back as a plain [CompoundTag] */
@Suppress("DEPRECATION")
fun ValueInput.toCompoundTag(): CompoundTag = read(COMPOUND_MAP_CODEC).orElseGet(::CompoundTag)

/** Equivalent of the old `BlockEntity.load(CompoundTag)` */
fun BlockEntity.loadFromTag(tag: CompoundTag, registries: HolderLookup.Provider) =
    loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag))
