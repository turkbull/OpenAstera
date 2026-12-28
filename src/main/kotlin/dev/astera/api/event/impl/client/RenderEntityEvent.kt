package dev.astera.api.event.impl.client

import dev.astera.api.event.Event
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.world.entity.Entity

class RenderEntityEvent(
    val entity: Entity,
    var renderQueue: SubmitNodeCollector
) : Event() {
    class Post : Event()
}
