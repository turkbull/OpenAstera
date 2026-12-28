package dev.astera.api.core

import dev.astera.api.event.EventBus
import dev.astera.api.utils.client.ChatUtils
import dev.astera.api.utils.client.CoreUtils
import dev.astera.impl.manager.ConfigManager
import dev.astera.impl.manager.ModuleManager
import net.minecraft.client.Minecraft

open class Module(
    name: String,
    description: String,
    val category: Category,
    var keyBind: Int = 0,
    var enabled: Boolean = false,
    var expanded: Boolean = false,
    var arrayListVisible: Boolean = false,
    var isMandatory: Boolean = false,
    var bindMode: BindMode = BindMode.TOGGLE,
    var isLegit: Boolean = false,
    var executionPriority: Int = PRIORITY_COMBAT
) : CoreUtils(name, description) {

    companion object {
        const val PRIORITY_SAFETY = 1000
        const val PRIORITY_CONSUMABLES = 800
        const val PRIORITY_MOVEMENT = 500
        const val PRIORITY_COMBAT = 100
    }

    protected val mc: Minecraft get() = Minecraft.getInstance()

    fun toggle() {
        if (enabled) {
            if (!isMandatory) disable()
        } else {
            enable()
        }
    }

    fun enable() {
        if (enabled) {
            EventBus.subscribe(this)
            return
        }

        enabled = true
        ModuleManager.invalidateEnabledCache()
        onEnable()
        EventBus.subscribe(this)

        ChatUtils.sendToggleMessage(name, true, bindMode)
        ConfigManager.autosave()
    }

    fun disable() {
        if (isMandatory) return
        if (!enabled) {
            EventBus.unsubscribe(this)
            return
        }

        enabled = false
        ModuleManager.invalidateEnabledCache()
        onDisable()
        EventBus.unsubscribe(this)

        ChatUtils.sendToggleMessage(name, false, bindMode)
        ConfigManager.autosave()
    }

    fun restoreEnabledStateSilently(shouldEnable: Boolean) {
        if (!shouldEnable && isMandatory) return
        if (enabled == shouldEnable) {
            if (shouldEnable) {
                EventBus.subscribe(this)
            } else {
                EventBus.unsubscribe(this)
            }
            return
        }

        val wasEnabled = enabled
        enabled = shouldEnable
        ModuleManager.invalidateEnabledCache()
        if (shouldEnable) {
            EventBus.unsubscribe(this)
            EventBus.subscribe(this)
        } else {
            EventBus.unsubscribe(this)
            // Run teardown for modules restored from an enabled config (e.g. Step must reset
            // the step-height attribute). Enabling stays silent to avoid early-init side effects.
            if (wasEnabled) onDisable()
        }
    }

    open fun onEnable() {}
    open fun onDisable() {}
    open fun onUpdate() {}
    open fun onTick() {}
    open fun getDisplayName(): String = name
}

enum class BindMode {
    TOGGLE,
    HOLD
}

enum class Category {
    COMBAT,
    MISC,
    VISUAL,
    MOVEMENT,
    PLAYER,
    HUD,
    CORE
}
