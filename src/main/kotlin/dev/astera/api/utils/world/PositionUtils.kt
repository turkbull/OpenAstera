package dev.astera.api.utils.world

import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.util.Mth
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import kotlin.math.abs

object PositionUtils {
    private val mc = Minecraft.getInstance()
    //wtf?
    private const val MIN_HORIZONTAL_SPEED_SQ = 0.001
    private const val GROUND_DRAG = 0.6
    private const val AIR_DRAG = 0.91
    private const val GRAVITY = 0.08
    private const val VERTICAL_DRAG = 0.98
    private const val STEP_HEIGHT = 0.6

    fun extrapolate(player: Player, ticks: Int): AABB {
        return predict(player, ticks).lastOrNull()?.box ?: player.boundingBox
    }

    fun predictFeetPositions(player: Player, ticks: Int): List<BlockPos> {
        val currentFeet = getFlooredPosition(Vec3(player.x, player.y, player.z))
        if (ticks <= 0) return listOf(currentFeet)

        val positions = linkedSetOf(currentFeet)
        predict(player, ticks)
            .asSequence()
            .map { getFlooredPosition(it.position) }
            .filterTo(positions) { it != currentFeet }

        return positions.toList()
    }

    fun predict(player: Player, ticks: Int): List<PredictionStep> {
        mc.level ?: return emptyList()
        if (ticks <= 0) return emptyList()

        var box = player.boundingBox
        var position = Vec3(player.x, player.y, player.z)
        var velocity = getReliableVelocity(player)
        val results = mutableListOf<PredictionStep>()

        for (tick in 1..ticks) {
            val movement = resolveMovement(player, box, velocity)
            if (movement.lengthSqr() < 1.0E-7) break

            box = box.move(movement)
            position = position.add(movement)
            results.add(PredictionStep(tick, position, box, movement))

            val onGround = isGrounded(player, box)
            val horizontalDrag = if (onGround) GROUND_DRAG else AIR_DRAG
            val nextY = if (onGround && velocity.y < 0.0) 0.0 else (velocity.y - GRAVITY) * VERTICAL_DRAG
            velocity = Vec3(velocity.x * horizontalDrag, nextY, velocity.z * horizontalDrag)

            if (abs(velocity.x) < 1.0E-4 && abs(velocity.y) < 1.0E-4 && abs(velocity.z) < 1.0E-4) break
        }

        return results
    }

    private fun getReliableVelocity(player: Player): Vec3 {
        val velocity = player.deltaMovement
        val lastTickDelta = Vec3(player.x - player.xo, player.y - player.yo, player.z - player.zo)

        if (horizontalSpeedSqr(velocity) >= MIN_HORIZONTAL_SPEED_SQ || abs(velocity.y) > 1.0E-4) {
            return velocity
        }

        return lastTickDelta
    }

    private fun resolveMovement(player: Player, box: AABB, requested: Vec3): Vec3 {
        mc.level ?: return Vec3.ZERO

        if (canMove(player, box, requested)) {
            return requested
        }

        val horizontal = Vec3(requested.x, 0.0, requested.z)
        if (horizontal.lengthSqr() > 1.0E-7) {
            val stepped = Vec3(horizontal.x, STEP_HEIGHT, horizontal.z)
            if (canMove(player, box, stepped) && isGrounded(player, box.move(stepped))) {
                return stepped
            }
        }

        val xOnly = Vec3(requested.x, requested.y, 0.0)
        val zOnly = Vec3(0.0, requested.y, requested.z)

        return when {
            canMove(player, box, xOnly) -> xOnly
            canMove(player, box, zOnly) -> zOnly
            requested.y != 0.0 && canMove(player, box, Vec3(0.0, requested.y, 0.0)) -> Vec3(0.0, requested.y, 0.0)
            else -> Vec3.ZERO
        }
    }

    private fun canMove(player: Player, box: AABB, movement: Vec3): Boolean {
        val level = mc.level ?: return false
        return !level.collidesWithSuffocatingBlock(player, box.move(movement))
    }

    private fun isGrounded(player: Player, box: AABB): Boolean {
        val level = mc.level ?: return false
        return player.onGround() || level.collidesWithSuffocatingBlock(player, box.move(0.0, -0.05, 0.0))
    }

    private fun horizontalSpeedSqr(velocity: Vec3): Double {
        return velocity.x * velocity.x + velocity.z * velocity.z
    }

    private fun getFlooredPosition(position: Vec3): BlockPos {
        val flooredY = if ((position.y - kotlin.math.floor(position.y)) > 0.8) {
            kotlin.math.floor(position.y) + 1.0
        } else {
            kotlin.math.floor(position.y)
        }

        return BlockPos(Mth.floor(position.x), Mth.floor(flooredY), Mth.floor(position.z))
    }

    data class PredictionStep(
        val tick: Int,
        val position: Vec3,
        val box: AABB,
        val movement: Vec3
    )
}
