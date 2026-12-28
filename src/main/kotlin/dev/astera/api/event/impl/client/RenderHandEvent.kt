package dev.astera.api.event.impl.client

import dev.astera.api.event.Event
import net.minecraft.client.renderer.SubmitNodeCollector

class RenderHandEvent(
    var renderQueue: SubmitNodeCollector
) : Event() {
    class Post : Event()
}
