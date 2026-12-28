package dev.astera.impl.modules.movement

import dev.astera.api.core.Category
import dev.astera.api.core.Module

object ReverseStepFunction : Module("ReverseStep", "Makes you fall down instantly.", Category.MOVEMENT) {
    override fun onUpdate() {
        val player = mc.player ?: return

        if (player.isInLava || player.isInWater || !player.onGround()) {
            return
        }

        player.push(0.0, -1.0, 0.0)
    }
}
