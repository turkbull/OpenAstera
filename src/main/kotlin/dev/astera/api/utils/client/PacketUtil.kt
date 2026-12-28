package dev.astera.api.utils.client

import net.minecraft.client.Minecraft
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ServerboundInteractPacketFactory
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.component.SwingAnimation
import net.minecraft.world.entity.Entity
import net.minecraft.world.phys.BlockHitResult

object PacketUtil {
    private val mc: Minecraft get() = Minecraft.getInstance()

    @JvmStatic
    fun sendPacket(packet: Packet<*>) {
        mc.connection?.send(packet)
    }

    @JvmStatic
    fun attackPacket(entity: Entity) {
        val player = mc.player ?: return
        sendPacket(ServerboundInteractPacketFactory.attack(entity, player.isShiftKeyDown))
    }

    @JvmStatic
    fun sendSwing(hand: InteractionHand) {
        mc.player?.swing(hand, SwingAnimation.DEFAULT, false)
    }

    @JvmStatic
    fun useItemOnPacket(hand: InteractionHand, hitResult: BlockHitResult) {
        val player = mc.player ?: return
        val level = mc.level ?: return
        PacketUtils.sendSequencedPacket { sequence ->
            ServerboundUseItemOnPacket(hand, hitResult, sequence)
        }
    }
}
