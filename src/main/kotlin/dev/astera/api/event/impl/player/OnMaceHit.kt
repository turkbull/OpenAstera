package dev.astera.api.event.impl.player

import dev.astera.api.event.Event
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player

class OnMaceHit(val player: Player, val target: Entity? = null) : Event()
