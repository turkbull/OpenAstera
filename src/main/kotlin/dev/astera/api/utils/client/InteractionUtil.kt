package dev.astera.api.utils.client

import dev.astera.api.utils.world.WorldUtils
import dev.astera.api.utils.world.StrictDirectionUtils
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket
import net.minecraft.tags.FluidTags
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.component.SwingAnimation
import net.minecraft.world.effect.MobEffectUtil
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.Shapes

object InteractionUtil {
    private val mc = Minecraft.getInstance()

    fun canBreak(blockPos: BlockPos, state: BlockState): Boolean {
        if (!mc.player!!.isCreative && state.getDestroySpeed(mc.level!!, blockPos) < 0f) return false
        return state.getShape(mc.level!!, blockPos) != Shapes.empty()
    }

    fun isPlaceable(pos: BlockPos, entityCheck: Boolean): Boolean {
        if (!mc.level!!.getBlockState(pos).canBeReplaced()) return false
        for (e in mc.level!!.getEntitiesOfClass(Entity::class.java, AABB(pos)) { it !is ThrownExperienceBottle && it !is ItemEntity && it !is ExperienceOrb }) {
            if (e is Player) return false
            return !entityCheck
        }
        return true
    }

    fun breakBlock(pos: BlockPos): Boolean {
        if (!canBreak(pos, mc.level!!.getBlockState(pos))) return false
        val bp = pos.immutable()

        val direction = StrictDirectionUtils.getDirections(bp).minByOrNull {
            mc.player!!.eyePosition.distanceToSqr(WorldUtils.getHitVector(bp, it))
        } ?: return false
        mc.connection?.send(ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, bp, direction))
        mc.player?.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false)
        mc.connection?.send(ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, bp, direction))

        mc.player?.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false)

        return true
    }

    fun useItem(pos: BlockPos) {
        useItem(pos, InteractionHand.MAIN_HAND)
    }

    fun useItem(pos: BlockPos, hand: InteractionHand) {
        val player = mc.player ?: return
        val level = mc.level ?: return
        val gameMode = mc.gameMode ?: return
        val directions = StrictDirectionUtils.getDirections(pos)
        val direction = (mc.hitResult as? BlockHitResult)?.takeIf { it.blockPos == pos && it.direction in directions }?.direction
            ?: directions.minByOrNull { player.eyePosition.distanceToSqr(WorldUtils.getHitVector(pos, it)) }
            ?: return
        val result = gameMode.useItemOn(player, hand, BlockHitResult(
            WorldUtils.getHitVector(pos, direction), direction, pos, false
        ))
        if (result is InteractionResult.Success && result.shouldSwing()) {
            player.swing(hand, SwingAnimation.DEFAULT, false)
        }
    }

    fun place(pos: BlockPos, airPlace: Boolean): Boolean {
        return place(pos, airPlace, InteractionHand.MAIN_HAND)
    }

    fun place(pos: BlockPos, airPlace: Boolean, hand: InteractionHand): Boolean {
        val player = mc.player ?: return false
        val level = mc.level ?: return false
        val gameMode = mc.gameMode ?: return false
        if (!isPlaceable(pos, false)) return false
        var direction = calcSide(pos)
        val placingInAir = direction == null && airPlace
        if (direction == null) {
            if (airPlace) {
                direction = StrictDirectionUtils.getDirections(pos).firstOrNull() ?: return false
            } else return false
        }
        val placeDirection = direction
        val bp = if (placingInAir) pos else pos.relative(placeDirection)
        val result = gameMode.useItemOn(player, hand, BlockHitResult(
            if (placingInAir) WorldUtils.getHitVector(pos, placeDirection) else Vec3.atCenterOf(bp).relative(placeDirection.opposite, 0.5),
            if (placingInAir) placeDirection else placeDirection.opposite, bp, false
        ))
        if (result is InteractionResult.Success && result.shouldSwing()) {
            player.swing(hand, SwingAnimation.DEFAULT, false)
        }
        return true
    }

    fun calcSide(pos: BlockPos): Direction? {
        val level = mc.level ?: return null
        for (d in Direction.values()) {
            if (!level.getBlockState(pos.relative(d)).canBeReplaced() && StrictDirectionUtils.canPlaceAgainst(pos, d)) return d
        }
        return null
    }

    fun getBlockBreakingSpeed(slot: Int, pos: BlockPos): Double {
        return getBlockBreakingSpeed(slot, mc.level!!.getBlockState(pos))
    }

    fun getBlockBreakingSpeed(slot: Int, block: BlockState): Double {
        val player = mc.player ?: return 0.0
        val level = mc.level ?: return 0.0
        var speed = player.inventory.getItem(slot).getDestroySpeed(block).toDouble()

        if (speed > 1) {
            val tool = player.inventory.getItem(slot)

            val efficiency = 0

            if (efficiency > 0 && !tool.isEmpty) speed += efficiency * efficiency + 1
        }

        if (MobEffectUtil.hasDigSpeed(player)) {
            speed *= 1 + (MobEffectUtil.getDigSpeedAmplification(player) + 1) * 0.2f
        }

        if (player.hasEffect(MobEffects.MINING_FATIGUE)) {
            val k = when (player.getEffect(MobEffects.MINING_FATIGUE)?.amplifier) {
                0 -> 0.3f
                1 -> 0.09f
                2 -> 0.0027f
                else -> 8.1E-4f
            }
            speed *= k
        }

        if (player.isEyeInFluid(FluidTags.WATER)) {
            speed /= 5.0f
        }

        if (!player.onGround()) {
            speed /= 5.0f
        }

        val hardness = block.getDestroySpeed(level, BlockPos.ZERO)
        if (hardness == -1f) return 0.0

        speed /= hardness / (if (!block.requiresCorrectToolForDrops() || player.inventory.getItem(slot).isCorrectToolForDrops(block)) 30 else 100).toDouble()

        val ticks = Math.floor(1.0 / speed).toFloat() + 1.0f

        return (ticks / 20.0f * 1000).toLong().toDouble()
    }

    fun right(direction: Direction): Direction {
        return when (direction) {
            Direction.EAST -> Direction.SOUTH
            Direction.SOUTH -> Direction.WEST
            Direction.WEST -> Direction.NORTH
            Direction.NORTH -> Direction.EAST
            else -> throw IllegalStateException("Unexpected value: $direction")
        }
    }

    fun left(direction: Direction): Direction {
        return when (direction) {
            Direction.EAST -> Direction.NORTH
            Direction.NORTH -> Direction.WEST
            Direction.WEST -> Direction.SOUTH
            Direction.SOUTH -> Direction.EAST
            else -> throw IllegalStateException("Unexpected value: $direction")
        }
    }
}
