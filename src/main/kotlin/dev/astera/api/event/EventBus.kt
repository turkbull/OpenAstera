package dev.astera.api.event

import dev.astera.api.core.Module
import dev.astera.impl.manager.ModuleManager
import dev.astera.impl.modules.core.AntiCheatFunction
import org.slf4j.LoggerFactory
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

object EventBus {
    private val logger = LoggerFactory.getLogger(EventBus::class.java)
    private val listeners = ConcurrentHashMap<Class<*>, CopyOnWriteArrayList<Handler>>()

    @Synchronized
    fun subscribe(subscriber: Any) {
        val additions = mutableMapOf<Class<*>, MutableList<Handler>>()
        for (method in subscriber.javaClass.declaredMethods) {
            val annotation = method.getAnnotation(EventHandler::class.java) ?: continue
            val eventClass = method.parameterTypes.firstOrNull() ?: continue
            method.trySetAccessible()
            additions.getOrPut(eventClass) { mutableListOf() }
                .add(Handler(subscriber, method, annotation.priority))
        }

        for ((eventClass, newHandlers) in additions) {
            val existing = listeners[eventClass].orEmpty()
            val merged = existing.filterNot { old ->
                newHandlers.any { it.subscriber === old.subscriber && it.method == old.method }
            } + newHandlers
            listeners[eventClass] = CopyOnWriteArrayList(merged.sortedByDescending { it.priority })
        }
    }

    @Synchronized
    fun unsubscribe(subscriber: Any) {
        for ((eventClass, handlers) in listeners) {
            if (handlers.none { it.subscriber === subscriber }) continue
            val remaining = handlers.filterNot { it.subscriber === subscriber }
            if (remaining.isEmpty()) {
                listeners.remove(eventClass)
            } else {
                listeners[eventClass] = CopyOnWriteArrayList(remaining)
            }
        }
    }

    fun post(event: Any) {
        val handlers = listeners[event.javaClass] ?: return
        for (handler in handlers) {
            // AntiCheat is always subscribed and must not mark itself as the executing module.
            val isModuleSubscriber = handler.subscriber is Module && handler.subscriber !is AntiCheatFunction
            val prevModule = ModuleManager.activeModule
            if (isModuleSubscriber) {
                ModuleManager.activeModule = handler.subscriber
            }
            try {
                handler.method.invoke(handler.subscriber, event)
            } catch (e: Exception) {
                val cause = if (e is InvocationTargetException) e.targetException ?: e else e
                logger.error(
                    "EventBus handler failed: {}#{} for {}: {}: {}",
                    handler.subscriber.javaClass.name,
                    handler.method.name,
                    event.javaClass.name,
                    cause.javaClass.name,
                    cause.message,
                    cause
                )
            } finally {
                if (isModuleSubscriber) {
                    ModuleManager.activeModule = prevModule
                }
            }
        }
    }

    private data class Handler(val subscriber: Any, val method: Method, val priority: Int)
}

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class EventHandler(val priority: Int = 0)

open class Event {
    var cancelled: Boolean = false

    fun cancel() {
        cancelled = true
    }
}
