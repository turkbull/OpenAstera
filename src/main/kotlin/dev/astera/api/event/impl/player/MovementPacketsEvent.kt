package dev.astera.api.event.impl.player

import dev.astera.api.event.Event

class MovementPacketsEvent(
    var x: Double,
    var y: Double,
    var z: Double,
    var yaw: Float,
    var pitch: Float,
    var onGround: Boolean
) : Event()
