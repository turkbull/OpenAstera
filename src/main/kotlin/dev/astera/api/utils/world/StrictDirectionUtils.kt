package dev.astera.api.utils.world

import dev.astera.impl.modules.core.AntiCheatFunction
import dev.astera.impl.modules.core.AntiCheatFunction.StrictDirection
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.phys.Vec3

object StrictDirectionUtils {
    private val directionOrder = listOf(
        Direction.DOWN, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP
    )

    fun getDirections(position: BlockPos): List<Direction> {
        val mode = AntiCheatFunction.strictDirection.getValue()
        if (!AntiCheatFunction.enabled || mode == StrictDirection.Off) return directionOrder
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return emptyList()
        val level = mc.level ?: return emptyList()
        val eye = player.eyePosition
        val scale = player.getAttributeValue(Attributes.SCALE)
        // Grim accepts the eye heights of standing, sneaking, and swimming players.
        val lowestEye = player.y + 0.4F * scale
        val highestEye = player.y + 1.62F * scale
        return directionOrder.filter { direction ->
            val neighbor = position.relative(direction)
            val state = level.getBlockState(neighbor)
            when {
                direction == Direction.UP && level.isOutsideBuildHeight(position.above()) -> false
                mode == StrictDirection.NCP && !state.canBeReplaced() && state.isSolidRender -> false
                else -> isFaceAllowed(mode, direction, position, eye, lowestEye, highestEye)
            }
        }
    }

    internal fun isFaceAllowed(
        mode: StrictDirection,
        face: Direction,
        position: BlockPos,
        eye: Vec3,
        lowestEye: Double,
        highestEye: Double
    ): Boolean {
        if (mode == StrictDirection.Off) return true
        return when (face) {
            Direction.EAST -> eye.x > position.x + 1.0
            Direction.WEST -> eye.x < position.x
            Direction.SOUTH -> eye.z > position.z + 1.0
            Direction.NORTH -> eye.z < position.z
            Direction.UP -> if (mode == StrictDirection.Grim) highestEye > position.y + 1.0 else eye.y >= position.y
            Direction.DOWN -> if (mode == StrictDirection.Grim) lowestEye < position.y else eye.y <= position.y
        }
    }

    fun canInteract(position: BlockPos, face: Direction): Boolean = face in getDirections(position)

    fun canPlaceAgainst(position: BlockPos, supportDirection: Direction): Boolean =
        canInteract(position.relative(supportDirection), supportDirection.opposite)
}
