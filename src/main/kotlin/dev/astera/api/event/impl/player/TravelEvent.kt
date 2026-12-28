package dev.astera.api.event.impl.player

import dev.astera.api.event.Event
import net.minecraft.world.phys.Vec3

class TravelEvent(
    val stage: Int = 0,
    val movementInput: Vec3? = null
) : Event()
