package dev.astera.api.utils.client

import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.common.ServerboundPongPacket
import net.minecraft.network.protocol.game.ServerboundInteractPacket
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket
import net.minecraft.network.protocol.game.ServerboundAttackPacket
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket
import net.minecraft.network.protocol.game.ServerboundUseItemPacket

class PacketRateLimiter(private val clock: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private val global = ArrayDeque<Long>()
    private val interactions = ArrayDeque<Long>()

    @Synchronized
    fun clear() {
        global.clear()
        interactions.clear()
    }

    @Synchronized
    fun shouldCancel(packet: Packet<*>): Boolean {
        val now = clock()
        expire(global, now)
        expire(interactions, now)
        val interaction = packet is ServerboundInteractPacket || packet is ServerboundPlayerActionPacket || packet is ServerboundAttackPacket
        val counted = interaction || packet is ServerboundUseItemPacket ||
            packet is ServerboundUseItemOnPacket || packet is ServerboundPongPacket
        if (!counted) return false
        val important = packet is ServerboundPongPacket ||
            (packet is ServerboundPlayerActionPacket && packet.action in IMPORTANT_ACTIONS)
        val globalLimit = if (important) IMPORTANT_GLOBAL_LIMIT else GLOBAL_LIMIT
        val interactionLimit = if (important) IMPORTANT_INTERACTION_LIMIT else INTERACTION_LIMIT
        if (global.size >= globalLimit || (interaction && interactions.size >= interactionLimit)) return true
        global.addLast(now)
        if (interaction) interactions.addLast(now)
        return false
    }

    private fun expire(timestamps: ArrayDeque<Long>, now: Long) {
        while (timestamps.isNotEmpty() && now - timestamps.first() > WINDOW_MILLIS) {
            timestamps.removeFirst()
        }
    }

    private companion object {
        const val WINDOW_MILLIS = 1_000L
        const val GLOBAL_LIMIT = 280
        const val IMPORTANT_GLOBAL_LIMIT = 320
        const val INTERACTION_LIMIT = 90
        const val IMPORTANT_INTERACTION_LIMIT = 100
        val IMPORTANT_ACTIONS = setOf(
            ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
            ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK,
            ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND
        )
    }
}
