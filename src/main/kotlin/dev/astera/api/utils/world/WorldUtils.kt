package dev.astera.api.utils.world

import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.boss.enderdragon.EndCrystal
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3

object WorldUtils {
    private val mc = Minecraft.getInstance()

    fun isPlaceable(position: BlockPos, excludeSelf: Boolean = false): Boolean {
        val level = mc.level ?: return false
        val player = mc.player ?: return false

        if (!level.getBlockState(position).canBeReplaced()) {
            return false
        }

        return level.getEntities(null, AABB(position)).none { entity ->
            entity !is EndCrystal &&
                entity !is ExperienceOrb &&
                entity !is ItemEntity &&
                !(entity == player && excludeSelf)
        }
    }

    fun canSee(entity: Entity): Boolean = canSee(entity.x, entity.y, entity.z)

    fun canSee(position: BlockPos): Boolean = canSee(position.x + 0.5, position.y + 0.5, position.z + 0.5)

    fun canSee(vec: Vec3): Boolean = canSee(vec.x, vec.y, vec.z)

    fun canSee(x: Double, y: Double, z: Double): Boolean {
        val level = mc.level ?: return false
        val player = mc.player ?: return false
        return level.clip(
            ClipContext(
                Vec3(player.x, player.eyeY, player.z),
                Vec3(x, y, z),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
            )
        ).type == HitResult.Type.MISS
    }

    fun getHitVector(position: BlockPos, direction: Direction): Vec3 {
        return Vec3.atCenterOf(position).add(direction.stepX / 2.0, direction.stepY / 2.0, direction.stepZ / 2.0)
    }

    fun getClosestDirection(position: BlockPos, strictDirection: Boolean): Direction {
        val level = mc.level ?: return Direction.UP
        val player = mc.player ?: return Direction.UP
        val directions = StrictDirectionUtils.getDirections(position)

        if (strictDirection) {
            if (player.y >= position.y && Direction.UP in directions) return Direction.UP

            val result = level.clip(
                ClipContext(
                    player.eyePosition,
                    Vec3.atCenterOf(position),
                    ClipContext.Block.OUTLINE,
                    ClipContext.Fluid.NONE,
                    player
                )
            )

            if (result.type == HitResult.Type.BLOCK && result.blockPos == position && result.direction in directions) {
                return result.direction
            }
        }

        var closest = Direction.UP
        var bestDistance = Double.MAX_VALUE
        for (direction in directions) {
            val hit = getHitVector(position, direction)
            val distance = player.distanceToSqr(hit)
            if (distance < bestDistance) {
                bestDistance = distance
                closest = direction
            }
        }

        return closest
    }
}
