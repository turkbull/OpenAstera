package dev.astera.impl.modules.core

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.Category
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.GroupConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.event.EventBus
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.PacketEvent
import dev.astera.api.event.impl.player.InputUpdateEvent
import dev.astera.api.manager.RotationManager
import dev.astera.api.utils.client.PacketRateLimiter
import dev.astera.impl.manager.ModuleManager
import net.minecraft.core.component.DataComponents
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket
import net.minecraft.world.entity.player.Input
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUseAnimation
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.Vec2
import net.sledge.mixin.accessors.ClientInputAccessor

object AntiCheatFunction : Module(
    "AntiCheat", "Client rotation engine and anticheat synchronization", Category.CORE, 0, enabled = true, isMandatory = true
) {
    enum class RotationMode { Motion, Silent }
    enum class Placements { Modern, Legacy }
    enum class StrictDirection { Off, NCP, Grim }

    val strictDirection = EnumConfigs("StrictDirection", "Allowed block interaction faces.", StrictDirection.NCP)
    private val packetLimiter = PacketRateLimiter()

    val packetThrottle = BooleanConfigs("PacketThrottle", "Throttle excessive outgoing interaction and action packets.", false)
    private val packetControlGroup = GroupConfigs("PacketControl", "Outgoing packet rate-limit settings.").apply {
        registerSettings(packetThrottle)
    }

    fun shouldPauseOnEat(pauseEatSetting: BooleanConfigs, player: Player? = mc.player): Boolean {
        return pauseEatSetting.getValue() && isEating(player)
    }

    fun isEating(player: Player? = mc.player): Boolean {
        player ?: return false
        if (!player.isUsingItem) return false
        val stack = player.useItem.takeIf { !it.isEmpty } ?: player.getItemInHand(player.usedItemHand)
        return isConsumable(stack)
    }

    private fun isConsumable(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        val animation = stack.useAnimation
        return animation == ItemUseAnimation.EAT ||
            animation == ItemUseAnimation.DRINK ||
            stack.has(DataComponents.FOOD) ||
            stack.has(DataComponents.CONSUMABLE)
    }

    val rotationMode = EnumConfigs("Mode", "Rotation execution mechanism.", RotationMode.Motion)
    val movementFix = BooleanConfigs("MoveFix", "Movefix", true)
    val placements = EnumConfigs("ProtocolRules", "Block placement protocol ruleset.", Placements.Legacy)
    val noInteraction = BooleanConfigs("NoInteraction", "Prevents modules from interacting with container blocks (chests, shulkers, etc.).", true)

    init {
        registerSettings(
            strictDirection,
            rotationMode,
            movementFix,
            placements,
            noInteraction,
            packetControlGroup
        )

        packetThrottle.onChanged { packetLimiter.clear() }

        EventBus.subscribe(this)
    }

    override fun onUpdate() {
        if (mc.level == null) packetLimiter.clear()
    }

    @Volatile
    private var isBypassingSneakCheck = false

    @Volatile
    private var serverSneaking = false

    @Volatile
    private var lastModuleInteractTime = 0L

    @Volatile
    private var pendingUnsneak = false

    @EventHandler
    fun onPacketSend(event: PacketEvent.Send) {
        if (event.cancelled) return
        val packet = event.packet

        if (isBypassingSneakCheck) {
            trackSneakState(packet)
            return
        }
        if (enabled && packetThrottle.getValue() && packetLimiter.shouldCancel(packet)) {
            event.cancel()
            return
        }
        if (packet is ServerboundPlayerInputPacket) {
            serverSneaking = packet.input().shift()
            return
        }
        if (!enabled || !noInteraction.getValue()) return

        val useItemPacket = packet as? ServerboundUseItemOnPacket ?: return
        val player = mc.player ?: return
        val world = mc.level ?: return
        val connection = mc.connection ?: return

        if (!isContainerBlock(world.getBlockState(useItemPacket.hitResult.blockPos).block)) return

        if (!ModuleManager.isModuleExecuting()) {
            lastModuleInteractTime = 0L
            return
        }
        lastModuleInteractTime = System.currentTimeMillis()

        val isSneaking = serverSneaking || player.isShiftKeyDown
        if (isSneaking) return

        // Container interactions must be sneaked server-side, so spoof input before the use packet.
        isBypassingSneakCheck = true
        try {
            connection.send(ServerboundPlayerInputPacket(player.input.keyPresses.withShift(true)))
        } finally {
            isBypassingSneakCheck = false
        }
        pendingUnsneak = true
    }

    @EventHandler
    fun onPacketSendPost(event: PacketEvent.Send.Post) {
        if (!enabled || !noInteraction.getValue()) return
        if (!pendingUnsneak || event.packet !is ServerboundUseItemOnPacket) return

        pendingUnsneak = false
        val player = mc.player ?: return
        val connection = mc.connection ?: return

        isBypassingSneakCheck = true
        try {
            connection.send(ServerboundPlayerInputPacket(player.input.keyPresses))
        } finally {
            isBypassingSneakCheck = false
        }
    }

    private fun trackSneakState(packet: Any) {
        if (packet is ServerboundPlayerInputPacket) {
            serverSneaking = packet.input().shift()
        }
    }

    @EventHandler
    fun onPacketReceive(event: PacketEvent.Receive) {
        if (!enabled || !noInteraction.getValue()) return
        val packet = event.packet as? ClientboundOpenScreenPacket ?: return
        if (System.currentTimeMillis() - lastModuleInteractTime >= CONTAINER_GUARD_WINDOW_MS) return

        event.cancel()
        mc.connection?.send(ServerboundContainerClosePacket(packet.containerId))
    }

    private fun isContainerBlock(block: Block): Boolean = block in containerBlocks

    private val containerBlocks: Set<Block> by lazy {
        buildSet {
            addAll(
                listOf(
                    Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.ENDER_CHEST, Blocks.BARREL,
                    Blocks.DISPENSER, Blocks.DROPPER, Blocks.HOPPER,
                    Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER,
                    Blocks.BREWING_STAND, Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL,
                    Blocks.CRAFTING_TABLE, Blocks.BEACON
                )
            )
            addAll(Blocks.DYED_SHULKER_BOX.asList())
        }
    }

    @EventHandler(priority = Int.MAX_VALUE - 100)
    fun onInputUpdate(event: InputUpdateEvent) {
        if (!enabled || !movementFix.getValue()) return
        val player = mc.player ?: return
        if (!RotationManager.hasActiveRotation()) return

        val move = event.input.moveVector
        val strafe = move.x
        val forward = move.y
        if (forward == 0.0f && strafe == 0.0f) return

        val yawDiff = Math.toRadians((player.yRot - RotationManager.getActiveYaw()).toDouble()).toFloat()
        val cos = kotlin.math.cos(yawDiff)
        val sin = kotlin.math.sin(yawDiff)
        val newForward = forward * cos - strafe * sin
        val newStrafe = forward * sin + strafe * cos

        (event.input as ClientInputAccessor).setMoveVector(Vec2(newStrafe, newForward))
    }

    private fun Input.withShift(shift: Boolean) = Input(forward(), backward(), left(), right(), jump(), shift, sprint())

    private const val CONTAINER_GUARD_WINDOW_MS = 500L
}

typealias RotationsFunction = AntiCheatFunction
