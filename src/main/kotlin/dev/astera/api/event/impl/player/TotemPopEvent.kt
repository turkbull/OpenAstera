package dev.astera.api.event.impl.player

import dev.astera.api.event.Event
import net.minecraft.world.entity.player.Player

class TotemPopEvent(val player: Player, val popCount: Int) : Event()
