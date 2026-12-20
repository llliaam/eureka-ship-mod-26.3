package org.valkyrienskies.mod.common.util

import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import org.valkyrienskies.mod.common.ValkyrienSkiesMod

// Blocks, items and entity types have to know their id when they are created

internal fun vsBlockKey(name: String): ResourceKey<Block> =
    ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(ValkyrienSkiesMod.MOD_ID, name))

fun vsItemKey(name: String): ResourceKey<Item> =
    ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ValkyrienSkiesMod.MOD_ID, name))

fun vsEntityTypeKey(name: String): ResourceKey<EntityType<*>> =
    ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(ValkyrienSkiesMod.MOD_ID, name))
