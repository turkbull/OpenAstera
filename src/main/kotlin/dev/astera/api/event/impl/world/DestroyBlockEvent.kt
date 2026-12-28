package dev.astera.api.event.impl.world

import dev.astera.api.event.Event
import net.minecraft.core.BlockPos

class DestroyBlockEvent(
    val position: BlockPos
) : Event()
