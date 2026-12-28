package dev.astera.impl.modules.movement

import dev.astera.api.core.Category
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.player.UpdateWalkingPlayerEvent
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket
import net.minecraft.world.entity.ai.attributes.Attributes

object StepFunction : Module("Step", "Allows you to step up blocks instantly.", Category.MOVEMENT) {
    enum class Mode {
        Vanilla,
        NCP
    }

    val mode = EnumConfigs("Mode", "Step mode", Mode.Vanilla)
    val height = NumberConfigs("Height", "Step height", 2.0, 0.5, 12.0, 1)

    init {
        registerSettings(mode, height)
    }

    override fun onDisable() {
        mc.player?.getAttribute(Attributes.STEP_HEIGHT)?.baseValue = 0.6
    }

    override fun onUpdate() {
        mc.player?.getAttribute(Attributes.STEP_HEIGHT)?.baseValue = height.getValue()
    }

    @EventHandler
    fun onUpdateWalkingPlayer(event: UpdateWalkingPlayerEvent) {
        if (event.stage != 0 || mode.getValue() != Mode.NCP) return

        val player = mc.player ?: return
        val connection = mc.connection ?: return
        if (player.isFallFlying) return

        val stepHeight = player.y - player.yOld
        if (stepHeight <= 0.75 || stepHeight > height.getValue()) return

        val offsets = stepOffsets(stepHeight) ?: return
        offsets.forEach { offset ->
            connection.send(
                ServerboundMovePlayerPacket.Pos(
                    player.xOld,
                    player.yOld + offset,
                    player.zOld,
                    false,
                    player.horizontalCollision
                )
            )
        }
    }

    private fun stepOffsets(height: Double): DoubleArray? {
        return when ((height * 100).toInt()) {
            75, 100 -> doubleArrayOf(0.42, 0.753)
            81, 87, 88 -> doubleArrayOf(0.39, 0.7)
            150 -> doubleArrayOf(0.42, 0.75, 1.0, 1.16, 1.23, 1.2)
            200 -> doubleArrayOf(0.42, 0.78, 0.63, 0.51, 0.9, 1.21, 1.45, 1.43)
            250 -> doubleArrayOf(0.425, 0.821, 0.699, 0.599, 1.022, 1.372, 1.652, 1.869, 2.019, 1.907)
            else -> null
        }
    }
}
