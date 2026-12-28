package dev.astera.api.event.impl.player

import dev.astera.api.event.Event
import net.minecraft.world.phys.Vec3

sealed class LookEvent : Event() {
    class LookVelocityEvent(
        val movementInput: Vec3,
        val speed: Float,
        val yaw: Float,
        var velocity: Vec3
    ) : LookEvent()
}
