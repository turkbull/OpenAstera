package dev.astera.api.event.impl.player

import dev.astera.api.event.Event
import net.minecraft.world.entity.MoverType
import net.minecraft.world.phys.Vec3

class PlayerMoveEvent(
    val movementType: MoverType,
    var movement: Vec3
) : Event()