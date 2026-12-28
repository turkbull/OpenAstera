package dev.astera.api.utils.client

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action
import net.minecraft.network.protocol.game.ServerboundAttackPacket
import net.minecraft.network.protocol.game.ServerboundUseItemPacket
import net.minecraft.world.InteractionHand
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PacketRateLimiterTest {
    @Test
    fun `interaction limit reserves capacity for mining starts and expires after one second`() {
        var now = 0L
        val limiter = PacketRateLimiter { now }
        val normal = ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, BlockPos.ZERO, Direction.UP)
        val important = ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, BlockPos.ZERO, Direction.UP)
        repeat(90) { assertFalse(limiter.shouldCancel(normal)) }
        assertTrue(limiter.shouldCancel(normal))
        assertTrue(limiter.shouldCancel(ServerboundAttackPacket(0)))
        repeat(10) { assertFalse(limiter.shouldCancel(important)) }
        assertTrue(limiter.shouldCancel(important))
        now = 1_000L
        assertTrue(limiter.shouldCancel(normal))
        now++
        assertFalse(limiter.shouldCancel(normal))
    }

    @Test
    fun `global limit includes item use and never blocks keep alive`() {
        val limiter = PacketRateLimiter { 0L }
        val use = ServerboundUseItemPacket(InteractionHand.MAIN_HAND, 0, 0f, 0f)
        repeat(280) { assertFalse(limiter.shouldCancel(use)) }
        assertTrue(limiter.shouldCancel(use))
        repeat(400) { assertFalse(limiter.shouldCancel(ServerboundKeepAlivePacket(1L))) }
        limiter.clear()
        assertFalse(limiter.shouldCancel(use))
    }
}
