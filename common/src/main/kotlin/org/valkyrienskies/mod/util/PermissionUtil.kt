package org.valkyrienskies.mod.util

import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.permissions.Permission
import net.minecraft.server.permissions.PermissionLevel
import net.minecraft.server.permissions.PermissionSet
import net.minecraft.world.entity.player.Player

/**
 * Numeric permission levels, as used by the VS2 config. Levels above 4 are never granted.
 */
private fun PermissionSet.hasLevel(level: Int): Boolean = when {
    level <= 0 -> true
    level > PermissionLevel.OWNERS.id() -> false
    else -> hasPermission(Permission.HasCommandLevel(PermissionLevel.byId(level)))
}

fun CommandSourceStack.hasPermission(level: Int): Boolean = permissions().hasLevel(level)

fun Player.hasPermissions(level: Int): Boolean = permissions().hasLevel(level)
