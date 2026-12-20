package org.valkyrienskies.mod.util

import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

private val KEYS = listOf("firstPosX", "firstPosY", "firstPosZ")

/**
 * The first position selected with a two-click item, kept in the stack's custom data.
 */
var ItemStack.firstSelectedPos: BlockPos?
    get() {
        val tag = get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return null
        if (!tag.contains(KEYS[0])) return null
        return BlockPos(tag.getIntOr(KEYS[0], 0), tag.getIntOr(KEYS[1], 0), tag.getIntOr(KEYS[2], 0))
    }
    set(pos) = CustomData.update(DataComponents.CUSTOM_DATA, this) { tag ->
        if (pos == null) {
            KEYS.forEach { tag.remove(it) }
        } else {
            tag.putInt(KEYS[0], pos.x)
            tag.putInt(KEYS[1], pos.y)
            tag.putInt(KEYS[2], pos.z)
        }
    }
