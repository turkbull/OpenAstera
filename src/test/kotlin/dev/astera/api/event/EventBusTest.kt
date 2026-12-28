package dev.astera.api.event

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EventBusTest {
    private class TestEvent(val value: Int) : Event()

    private class Listener(private val events: MutableList<Int>) {
        @EventHandler
        fun onEvent(event: TestEvent) {
            events.add(event.value)
        }
    }

    @Test
    fun `subscribing twice does not duplicate handler calls`() {
        val events = mutableListOf<Int>()
        val listener = Listener(events)

        EventBus.subscribe(listener)
        EventBus.subscribe(listener)
        EventBus.post(TestEvent(7))

        assertEquals(listOf(7), events)
        EventBus.unsubscribe(listener)
    }

    @Test
    fun `unsubscribe stops handler and allows re-subscribe`() {
        val events = mutableListOf<Int>()
        val listener = Listener(events)

        EventBus.subscribe(listener)
        EventBus.unsubscribe(listener)
        EventBus.post(TestEvent(1))
        assertEquals(emptyList<Int>(), events)

        EventBus.subscribe(listener)
        EventBus.post(TestEvent(2))
        assertEquals(listOf(2), events)
        EventBus.unsubscribe(listener)
    }

    @Test
    fun `higher priority handlers run first`() {
        val order = mutableListOf<String>()

        class Low {
            @EventHandler(priority = 0)
            fun onEvent(event: PriorityEvent) {
                order.add("low")
            }
        }

        class High {
            @EventHandler(priority = 10)
            fun onEvent(event: PriorityEvent) {
                order.add("high")
            }
        }

        val low = Low()
        val high = High()
        EventBus.subscribe(low)
        EventBus.subscribe(high)
        EventBus.post(PriorityEvent())

        assertEquals(listOf("high", "low"), order)
        EventBus.unsubscribe(low)
        EventBus.unsubscribe(high)
    }

    private class PriorityEvent : Event()
}
