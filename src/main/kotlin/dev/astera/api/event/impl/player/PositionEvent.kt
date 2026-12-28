package dev.astera.api.event.impl.player

import dev.astera.api.event.Event

open class PositionEvent : Event() {
    class Pre : PositionEvent()
    class Post : PositionEvent()
}
