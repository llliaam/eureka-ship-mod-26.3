package org.valkyrienskies.eureka.util

import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import org.valkyrienskies.eureka.EurekaMod

// Blocks and items have to know their registry key before they are constructed

fun eurekaId(name: String): Identifier = Identifier.fromNamespaceAndPath(EurekaMod.MOD_ID, name)

fun eurekaBlockKey(name: String): ResourceKey<Block> = ResourceKey.create(Registries.BLOCK, eurekaId(name))

fun eurekaItemKey(name: String): ResourceKey<Item> = ResourceKey.create(Registries.ITEM, eurekaId(name))
