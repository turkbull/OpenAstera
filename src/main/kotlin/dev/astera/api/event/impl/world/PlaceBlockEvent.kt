package dev.astera.api.event.impl.world

import dev.astera.api.event.Event
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.BlockHitResult

class PlaceBlockEvent(val player: Player, val hand: InteractionHand, val hitResult: BlockHitResult) : Event()