package dev.astera.api.event.impl.client

import dev.astera.api.event.Event

class KeyEvent(val key: Int, val scanCode: Int, val action: Int) : Event()
