@file:Suppress("CAST_NEVER_SUCCEEDS")

package dev.astera.impl.modules.movement

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.Category
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.PacketEvent
import dev.astera.api.event.impl.client.TickEvent
import dev.astera.api.event.impl.world.BlockPushEvent
import dev.astera.api.event.impl.world.entity.EntityPushEvent
import dev.astera.api.event.impl.world.entity.LiquidPushEvent
import dev.astera.api.manager.RotationManager
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientboundBundlePacket
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityEvent
import net.minecraft.world.entity.projectile.FishingHook
import net.minecraft.world.phys.Vec3
import net.sledge.mixin.injectors.IClientboundBundlePacket
import net.sledge.mixin.injectors.IClientboundAddEntityMotionPacket
import net.sledge.mixin.injectors.IClientboundSetEntityMotionPacket

object VelocityFunction : Module(
    "Velocity",
    "Reduces incoming velocity effects.",
    Category.MOVEMENT
) {
    enum class Mode {
        Vanilla,
        Walls,
        Grim
    }

    val mode = EnumConfigs("Mode", "Velocity bypass mode", Mode.Walls)
    val horizontal = NumberConfigs("Horizontal", "Horizontal velocity percentage", 0.0, 0.0, 100.0, 1) {
        !cancel.getValue()
    }
    val vertical = NumberConfigs("Vertical", "Vertical velocity percentage", 0.0, 0.0, 100.0, 1) {
        !cancel.getValue()
    }
    val concealMotion = BooleanConfigs("Conceal", "Ignore zeroed follow-up motion after a position setback", false)
    val cancel = BooleanConfigs("Cancel", "Cancel velocity packets instead of scaling them", false)
    val onlyOnGround = BooleanConfigs("OnlyOnGround", "Only apply in Walls mode while grounded", false)
    val entityPush = BooleanConfigs("Entity", "Prevent entity push collisions", true)
    val blockPush = BooleanConfigs("Block", "Prevent block push correction", true)
    val liquidPush = BooleanConfigs("Liquid", "Prevent liquid push", true)
    val fishingRod = BooleanConfigs("FishingRod", "Cancel fishing rod reel velocity", false)
    val onlyPhased = BooleanConfigs("OnlyPhased", "Only apply Grim while phased", false) {
        mode.getValue() == Mode.Grim
    }
    val onlyWhenHeadCovered = BooleanConfigs("OnlyCoveredHead", "Only apply Grim while head is covered", false) {
        mode.getValue() == Mode.Grim
    }

    private var pendingConcealment = false
    private var pendingVelocity = false
    private var lastSetbackTime = Long.MIN_VALUE
    private var passIncomingVelocityUntil = Long.MIN_VALUE

    init {
        registerSettings(
            mode,
            horizontal,
            vertical,
            concealMotion,
            cancel,
            onlyOnGround,
            entityPush,
            blockPush,
            liquidPush,
            fishingRod,
            onlyPhased,
            onlyWhenHeadCovered
        )
    }

    override fun onEnable() {
        pendingConcealment = false
        pendingVelocity = false
        lastSetbackTime = Long.MIN_VALUE
        passIncomingVelocityUntil = Long.MIN_VALUE
    }

    override fun onDisable() {
        if (pendingVelocity && mode.getValue() == Mode.Grim) {
            sendRotationFix()
        }

        pendingConcealment = false
        pendingVelocity = false
        passIncomingVelocityUntil = Long.MIN_VALUE
    }

    fun passIncomingVelocityFor(durationMs: Long) {
        passIncomingVelocityUntil = System.currentTimeMillis() + durationMs
    }

    @EventHandler(priority = -100)
    fun onTick(event: TickEvent) {
        if (!pendingVelocity) {
            return
        }

        if (mode.getValue() == Mode.Grim) {
            sendRotationFix()
        }

        pendingVelocity = false
        pendingConcealment = false
    }

    @EventHandler
    fun onPacketReceive(event: PacketEvent.Receive) {
        val player = mc.player ?: return
        if (mc.level == null) return

        when (val packet = event.packet) {
            is ClientboundPlayerPositionPacket -> {
                lastSetbackTime = System.currentTimeMillis()
                if (concealMotion.getValue()) {
                    pendingConcealment = true
                }
            }

            is ClientboundSetEntityMotionPacket -> handleVelocityPacket(event, packet, player.id)
            is ClientboundAddEntityMotionPacket -> {
                if (packet.id() == player.id) {
                    handleEntityMotionPacket(event, packet)
                }
            }
            is ClientboundBundlePacket -> handleBundlePacket(event, packet, player.id)
            is ClientboundEntityEventPacket -> {
                if (packet.eventId == EntityEvent.FISHING_ROD_REEL_IN && fishingRod.getValue()) {
                    handleFishingRodPacket(event, packet)
                }
            }
        }
    }

    @EventHandler
    fun onEntityPush(event: EntityPushEvent) {
        val player = mc.player ?: return
        if (entityPush.getValue() && event.target == player) {
            event.cancel()
        }
    }

    @EventHandler
    fun onBlockPush(event: BlockPushEvent) {
        if (blockPush.getValue()) {
            event.cancel()
        }
    }

    @EventHandler
    fun onLiquidPush(event: LiquidPushEvent) {
        if (liquidPush.getValue()) {
            event.cancel()
        }
    }

    private fun handleVelocityPacket(event: PacketEvent.Receive, packet: ClientboundSetEntityMotionPacket, playerId: Int) {
        if (packet.id != playerId) {
            return
        }
        if (shouldPassIncomingVelocity()) {
            return
        }

        if (pendingConcealment) {
            val movement = packet.movement
            if (movement.x == 0.0 && movement.y == 0.0 && movement.z == 0.0) {
                pendingConcealment = false
                return
            }
        }

        when (mode.getValue()) {
            Mode.Vanilla -> processVelocityVanilla(event, packet)
            Mode.Walls -> processVelocityWalls(event, packet)
            Mode.Grim -> processVelocityGrim(event, packet)
        }
    }

    private fun handleEntityMotionPacket(event: PacketEvent.Receive, packet: ClientboundAddEntityMotionPacket) {
        when (mode.getValue()) {
            Mode.Vanilla -> processEntityMotionVanilla(event, packet)
            Mode.Walls -> processEntityMotionWalls(event, packet)
            Mode.Grim -> processEntityMotionGrim(event, packet)
        }
    }

    private fun handleBundlePacket(event: PacketEvent.Receive, bundle: ClientboundBundlePacket, playerId: Int) {
        val filtered = mutableListOf<Packet<*>>()

        for (packet in bundle.subPackets()) {
            when (packet) {
                is ClientboundAddEntityMotionPacket -> {
                    if (packet.id() == playerId) {
                        processBundleEntityMotion(filtered, packet, event)
                    } else {
                        filtered.add(packet)
                    }
                }
                is ClientboundSetEntityMotionPacket -> processBundleVelocity(filtered, packet, event, playerId)
                else -> filtered.add(packet)
            }

            if (event.cancelled) {
                return
            }
        }

        (bundle as IClientboundBundlePacket).setPackets(filtered)
    }

    private fun handleFishingRodPacket(event: PacketEvent.Receive, packet: ClientboundEntityEventPacket) {
        val level = mc.level ?: return
        val player = mc.player ?: return
        val entity = packet.getEntity(level)
        if (entity is FishingHook && entity.hookedIn == player) {
            event.cancel()
        }
    }

    private fun processVelocityVanilla(event: PacketEvent.Receive, packet: ClientboundSetEntityMotionPacket) {
        if (cancel.getValue()) {
            event.cancel()
            return
        }

        scaleVelocityPacket(packet)
    }

    private fun processVelocityWalls(event: PacketEvent.Receive, packet: ClientboundSetEntityMotionPacket) {
        val player = mc.player ?: return
        if (!isPhased(player) || (onlyOnGround.getValue() && !player.onGround())) {
            return
        }

        processVelocityVanilla(event, packet)
    }

    private fun processVelocityGrim(event: PacketEvent.Receive, packet: ClientboundSetEntityMotionPacket) {
        val player = mc.player ?: return
        if (!hasElapsedSinceSetback(100L)) {
            return
        }
        if (onlyPhased.getValue() && !isPhased(player)) {
            return
        }
        if (onlyWhenHeadCovered.getValue() && !isHeadCovered(player)) {
            return
        }

        processVelocityVanilla(event, packet)
        pendingVelocity = true
    }

    private fun processEntityMotionVanilla(event: PacketEvent.Receive, packet: ClientboundAddEntityMotionPacket) {
        if (cancel.getValue()) {
            event.cancel()
            return
        }

        scaleEntityMotionPacket(packet)
    }

    private fun processEntityMotionWalls(event: PacketEvent.Receive, packet: ClientboundAddEntityMotionPacket) {
        val player = mc.player ?: return
        if (!isPhased(player)) {
            return
        }

        processEntityMotionVanilla(event, packet)
    }

    private fun processEntityMotionGrim(event: PacketEvent.Receive, packet: ClientboundAddEntityMotionPacket) {
        val player = mc.player ?: return
        if (!hasElapsedSinceSetback(100L)) {
            return
        }
        if (onlyPhased.getValue() && !isPhased(player)) {
            return
        }
        if (onlyWhenHeadCovered.getValue() && !isHeadCovered(player)) {
            return
        }

        processEntityMotionVanilla(event, packet)
        pendingVelocity = true
    }

    private fun processBundleEntityMotion(
        filtered: MutableList<Packet<*>>,
        packet: ClientboundAddEntityMotionPacket,
        event: PacketEvent.Receive
    ) {
        val player = mc.player ?: return
        val applies = when (mode.getValue()) {
            Mode.Vanilla -> true
            Mode.Walls -> isPhased(player)
            Mode.Grim -> hasElapsedSinceSetback(100L) &&
                (!onlyPhased.getValue() || isPhased(player)) &&
                (!onlyWhenHeadCovered.getValue() || isHeadCovered(player))
        }

        if (!applies) {
            filtered.add(packet)
            return
        }
        if (cancel.getValue()) {
            event.cancel()
            return
        }

        scaleEntityMotionPacket(packet)
        if (mode.getValue() == Mode.Grim) {
            pendingVelocity = true
        }
        filtered.add(packet)
    }

    private fun processBundleVelocity(
        filtered: MutableList<Packet<*>>,
        packet: ClientboundSetEntityMotionPacket,
        event: PacketEvent.Receive,
        playerId: Int
    ) {
        if (packet.id != playerId) {
            filtered.add(packet)
            return
        }
        if (shouldPassIncomingVelocity()) {
            filtered.add(packet)
            return
        }

        when (mode.getValue()) {
            Mode.Vanilla -> {
                if (cancel.getValue()) {
                    event.cancel()
                    return
                }

                scaleVelocityPacket(packet)
            }

            Mode.Walls -> {
                val player = mc.player ?: return
                if (!isPhased(player) || (onlyOnGround.getValue() && !player.onGround())) {
                    filtered.add(packet)
                    return
                }
                if (cancel.getValue()) {
                    event.cancel()
                    return
                }

                scaleVelocityPacket(packet)
            }

            Mode.Grim -> {
                val player = mc.player ?: return
                if (!hasElapsedSinceSetback(100L)) {
                    filtered.add(packet)
                    return
                }
                if (onlyPhased.getValue() && !isPhased(player)) {
                    filtered.add(packet)
                    return
                }
                if (onlyWhenHeadCovered.getValue() && !isHeadCovered(player)) {
                    filtered.add(packet)
                    return
                }
                if (cancel.getValue()) {
                    event.cancel()
                    return
                }

                pendingVelocity = true
                return
            }
        }

        filtered.add(packet)
    }

    private fun sendRotationFix() {
        val player = mc.player ?: return
        val connection = mc.connection ?: return

        val yaw = RotationManager.serverYaw
        val pitch = RotationManager.serverPitch
        val offset = ((Math.random() * 2.0) - 1.0).toFloat() * 0.001f
        val fixedPitch = Math.clamp(pitch + offset, -90.0f, 90.0f)

        connection.send(
            ServerboundMovePlayerPacket.PosRot(
                player.x,
                player.y,
                player.z,
                yaw,
                fixedPitch,
                player.onGround(),
                player.horizontalCollision
            )
        )
    }

    private fun scaleVelocityPacket(packet: ClientboundSetEntityMotionPacket) {
        val velocity = packet.movement
        val horizontalScale = horizontal.getValue() / 100.0
        val verticalScale = vertical.getValue() / 100.0

        (packet as IClientboundSetEntityMotionPacket).movement = Vec3(
            velocity.x * horizontalScale,
            velocity.y * verticalScale,
            velocity.z * horizontalScale
        )
    }

    private fun scaleEntityMotionPacket(packet: ClientboundAddEntityMotionPacket) {
        val original = packet.impulse()
        val horizontalScale = horizontal.getValue() / 100.0
        val verticalScale = vertical.getValue() / 100.0
        (packet as IClientboundAddEntityMotionPacket).setImpulse(
            Vec3(
                original.x * horizontalScale,
                original.y * verticalScale,
                original.z * horizontalScale
            )
        )
    }

    private fun isHeadCovered(entity: Entity): Boolean {
        val level = mc.level ?: return false
        val pos = entity.blockPosition()
        val target = if (entity.isVisuallyCrawling) pos.above(1) else pos.above(2)
        return !level.getBlockState(target).isAir
    }

    private fun isPhased(entity: Entity): Boolean {
        val level = mc.level ?: return false
        val box = entity.boundingBox.deflate(0.0625)
        return level.getBlockCollisions(entity, box).iterator().hasNext()
    }

    private fun hasElapsedSinceSetback(delayMs: Long): Boolean {
        if (lastSetbackTime == Long.MIN_VALUE) {
            return true
        }

        return System.currentTimeMillis() - lastSetbackTime >= delayMs
    }

    private fun shouldPassIncomingVelocity(): Boolean {
        return System.currentTimeMillis() <= passIncomingVelocityUntil
    }
}
