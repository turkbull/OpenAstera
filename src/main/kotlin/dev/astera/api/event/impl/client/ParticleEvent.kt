package dev.astera.api.event.impl.client

import dev.astera.api.event.Event
import net.minecraft.core.particles.ParticleOptions

class ParticleEvent(
    val particle: ParticleOptions
) : Event()
