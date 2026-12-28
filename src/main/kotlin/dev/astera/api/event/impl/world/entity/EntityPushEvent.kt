package dev.astera.api.event.impl.world.entity

import dev.astera.api.event.Event
import net.minecraft.world.entity.Entity

class EntityPushEvent(
    val target: Entity,
    val source: Entity? = null
) : Event()
