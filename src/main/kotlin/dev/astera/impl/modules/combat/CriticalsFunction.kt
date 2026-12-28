package dev.astera.impl.modules.combat

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.Category
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.PacketEvent
import net.minecraft.network.protocol.game.ServerboundAttackPacket
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Items
import net.minecraft.world.phys.Vec3

object CriticalsFunction : Module(
    "Criticals",
    "Automatically performs critical hits.",
    Category.COMBAT
) {
    enum class Mode { Packet, Grim, GrimNew, Jump }
    val mode = EnumConfigs("Mode", "Criticals mode", Mode.Packet)
    val height = NumberConfigs("Height", "Jump height in blocks", 0.42, 0.1, 1.0, 2) { mode.getValue() == Mode.Jump }
    val onlyPhased = BooleanConfigs("OnlyPhased", "Only perform jump criticals while phased inside blocks", false) { mode.getValue() == Mode.Jump }

    private var lastJumpTime = 0L

    init {
        registerSettings(mode, height, onlyPhased)
    }

    @EventHandler
    fun onPacketSend(event: PacketEvent.Send) {
        val packet = event.packet
        if (packet is ServerboundAttackPacket) {
            val player = mc.player ?: return
            val entity = mc.level?.getEntity(packet.entityId())
            if (entity is LivingEntity &&
                !player.isInWater &&
                !player.isInLava &&
                !player.isFallFlying &&
                !player.onClimbable() &&
                !player.isPassenger &&
                !player.mainHandItem.`is`(Items.MACE) &&
                player.onGround() &&
                player.fallDistance <= 0.0
            ) {
                doCrits()
            }
        }
    }

    private fun doCrits() {
        val player = mc.player ?: return
        val connection = mc.connection ?: return
        val x = player.x
        val y = player.y
        val z = player.z

        fun sendY(offset: Double) {
            connection.send(ServerboundMovePlayerPacket.Pos(x, y + offset, z, false, false))
        }

        when (mode.getValue()) {
            Mode.Packet -> {
                sendY(0.0625)
                sendY(0.0)
                sendY(1.1E-5)
                sendY(0.0)
            }
            Mode.Grim, Mode.GrimNew -> {
                sendY(0.0001)
                sendY(0.0)
            }
            Mode.Jump -> {
                if (onlyPhased.getValue() && !isPhased(player)) return

                sendY(height.getValue().coerceAtLeast(0.01))
                sendY(0.0)
                if (player.onGround()) triggerJump(player)
            }
        }
    }

    fun shouldWaitJump(player: Player): Boolean {
        if (!enabled || mode.getValue() != Mode.Jump) return false
        if (player.isInWater || player.isInLava || player.onClimbable() || player.isPassenger) return false
        if (onlyPhased.getValue() && !isPhased(player)) return false

        if (!player.onGround()) return false
        if (System.currentTimeMillis() - lastJumpTime > 250L) {
            triggerJump(player)
        }
        return true
    }

    fun triggerJump(player: Player) {
        if (!player.onGround()) return
        player.jumpFromGround()
        val motion = player.deltaMovement
        player.deltaMovement = Vec3(motion.x, height.getValue().coerceAtLeast(0.01), motion.z)
        player.fallDistance = 0.1
        lastJumpTime = System.currentTimeMillis()
    }

    fun isPhased(entity: Entity): Boolean {
        val level = mc.level ?: return false
        val box = entity.boundingBox.deflate(0.0625)
        return level.getBlockCollisions(entity, box).iterator().hasNext() || entity.isVisuallyCrawling
    }
}




