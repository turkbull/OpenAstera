package dev.astera.api.event.impl.client

import dev.astera.api.event.Event

open class ChatEvent(var message: String) : Event() {
    class Receive(message: String) : ChatEvent(message)
    class Send(message: String) : ChatEvent(message)
}