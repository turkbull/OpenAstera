package dev.astera.api.event.impl.client

import dev.astera.api.event.Event
import net.minecraft.network.protocol.Packet

open class PacketEvent(val packet: Packet<*>) : Event() {
    open class Receive(packet: Packet<*>) : PacketEvent(packet) {
        class Post(packet: Packet<*>) : Receive(packet)
    }
    open class Send(packet: Packet<*>) : PacketEvent(packet) {
        class Post(packet: Packet<*>) : Send(packet)
    }
}