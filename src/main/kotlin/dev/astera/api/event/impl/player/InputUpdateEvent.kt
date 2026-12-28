package dev.astera.api.event.impl.player

import dev.astera.api.event.Event
import net.minecraft.client.player.ClientInput

class InputUpdateEvent(val input: ClientInput) : Event()
