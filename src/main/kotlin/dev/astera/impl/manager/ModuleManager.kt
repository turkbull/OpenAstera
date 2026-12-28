package dev.astera.impl.manager

import dev.astera.api.core.BindMode
import dev.astera.api.core.Category
import dev.astera.api.core.Module
import dev.astera.impl.modules.visual.BlockHighlightFunction
import dev.astera.impl.modules.visual.NoRenderFunction
import dev.astera.impl.modules.movement.*
import dev.astera.impl.modules.core.*
import dev.astera.impl.modules.combat.*
import dev.astera.api.event.EventBus
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.TickEvent
import dev.astera.api.event.impl.client.UpdateEvent
import com.mojang.blaze3d.platform.InputConstants
import org.lwjgl.sdl.SDLMouse

object ModuleManager {
    private const val MOUSE_BIND_OFFSET = 1000
    val modules = mutableListOf<Module>()

    @Volatile
    private var cachedEnabledModules: List<Module>? = null

    private val activeModuleHolder = ThreadLocal<Module?>()

    fun init() {
        register(ColorsFunction)
        register(ClickGuiFunction)
        register(HudEditorFunction)
        register(FontFunction)
        register(AntiCheatFunction)
        register(KillAuraFunction)
        register(CriticalsFunction)
        register(VelocityFunction)
        register(StepFunction)
        register(ReverseStepFunction)
        register(KeyPearlFunction)
        register(BlockHighlightFunction)
        register(NoRenderFunction)

        HudManager.elements.forEach { register(it) }
        modules.sortBy { it.name }
        invalidateEnabledCache()
        EventBus.subscribe(this)
    }

    fun registerModule(module: Module) {
        if (!modules.contains(module)) {
            modules.add(module)
            modules.sortBy { it.name }
            invalidateEnabledCache()
        }
    }

    fun unregisterModule(module: Module) {
        if (module.enabled) {
            module.disable()
        }
        modules.remove(module)
        invalidateEnabledCache()
    }

    private fun register(module: Module) {
        registerModule(module)
    }

    fun getModuleByName(name: String): Module? {
        return modules.find { it.name.equals(name, ignoreCase = true) }
    }

    fun <T : Module> getModuleByClass(clazz: Class<T>): T? {
        return modules.firstOrNull { clazz.isInstance(it) }?.let(clazz::cast)
    }

    fun getModulesByCategory(category: Category): List<Module> {
        return modules.filter { it.category == category }
    }

    fun getEnabledModules(): List<Module> {
        return modules.filter { it.enabled }
    }

    fun getEnabledModulesSorted(): List<Module> {
        cachedEnabledModules?.let { return it }
        val sorted = modules.filter { it.enabled }.sortedByDescending { it.executionPriority }
        cachedEnabledModules = sorted
        return sorted
    }

    fun invalidateEnabledCache() {
        cachedEnabledModules = null
    }

    fun parseBind(input: String): Int? {
        val bindName = input.trim().uppercase()
        if (bindName.isEmpty() || bindName == "NONE" || bindName == "0") {
            return 0
        }

        parseMouseBind(bindName)?.let { return it }

        val alias = when (bindName) {
            "ENTER" -> "RETURN"
            "KP_ENTER" -> "NUMPADENTER"
            "ESC" -> "ESCAPE"
            "BACKSPACE" -> "BACKSPACE"
            "DEL" -> "DELETE"
            "LSHIFT" -> "LSHIFT"
            "RSHIFT" -> "RSHIFT"
            "LCTRL" -> "LCONTROL"
            "RCTRL" -> "RCONTROL"
            else -> bindName
        }
        return InputConstants::class.java.fields
            .find { it.name == "KEY_$alias" }
            ?.getInt(null)
    }

    fun formatBind(bind: Int): String {
        if (bind == 0) {
            return "None"
        }

        bindToMouseButton(bind)?.let { button ->
            return when (button) {
                InputConstants.MOUSE_BUTTON_LEFT -> "Mouse Left"
                InputConstants.MOUSE_BUTTON_RIGHT -> "Mouse Right"
                InputConstants.MOUSE_BUTTON_MIDDLE -> "Mouse Middle"
                else -> "Mouse $button"
            }
        }

        return InputConstants.Type.KEYBOARD.getOrCreate(bind).displayName.string.uppercase()
    }

    fun mouseButtonToBind(button: Int): Int {
        return MOUSE_BIND_OFFSET + button
    }

    fun bindToMouseButton(bind: Int): Int? {
        if (bind <= MOUSE_BIND_OFFSET) {
            return null
        }

        return bind - MOUSE_BIND_OFFSET
    }

    fun onKeyPressed(key: Int) {
        if (key <= 0 || modules.isEmpty()) return
        if (net.minecraft.client.Minecraft.getInstance().gui.screen() != null) return

        modules.forEach { module ->
            if (module.keyBind == key && module.bindMode == BindMode.TOGGLE) {
                module.toggle()
            }
        }
    }

    fun onMousePressed(button: Int) {
        if (button <= 0 || modules.isEmpty()) return
        if (net.minecraft.client.Minecraft.getInstance().gui.screen() != null) return

        val bind = mouseButtonToBind(button)
        modules.forEach { module ->
            if (module.keyBind == bind && module.bindMode == BindMode.TOGGLE) {
                module.toggle()
            }
        }
    }

    var activeModule: Module?
        get() = activeModuleHolder.get()
        set(value) {
            if (value == null) {
                activeModuleHolder.remove()
            } else {
                activeModuleHolder.set(value)
            }
        }

    fun isModuleExecuting(): Boolean = activeModule != null

    @EventHandler
    fun onUpdate(event: UpdateEvent) {
        val mc = net.minecraft.client.Minecraft.getInstance()
        val hasOpenScreen = mc.gui.screen() != null

        modules.forEach { module ->
            if (module.bindMode != BindMode.HOLD || module.keyBind <= 0) return@forEach

            if (hasOpenScreen) {
                if (module.enabled) {
                    module.disable()
                }
                return@forEach
            }

            val isDown = bindToMouseButton(module.keyBind)?.let(::isMouseButtonDown)
                ?: InputConstants.isKeyDown(module.keyBind)

            if (isDown && !module.enabled) {
                module.enable()
            } else if (!isDown && module.enabled) {
                module.disable()
            }
        }

        getEnabledModulesSorted().forEach { module ->
            val prevModule = activeModule
            activeModule = module
            try {
                module.onUpdate()
            } finally {
                activeModule = prevModule
            }
        }
    }

    @EventHandler
    fun onTick(event: TickEvent) {
        getEnabledModulesSorted().forEach { module ->
            val prevModule = activeModule
            activeModule = module
            try {
                module.onTick()
            } finally {
                activeModule = prevModule
            }
        }
    }

    private fun isMouseButtonDown(button: Int): Boolean {
        if (button <= 0) return false
        val mask = SDLMouse.SDL_GetMouseState(null, null)
        return (mask and (1 shl (button - 1))) != 0
    }

    private fun parseMouseBind(bindName: String): Int? {
        val normalized = bindName
            .replace("_", "")
            .replace("-", "")
            .replace("BUTTON", "MOUSE")
            .replace("MB", "MOUSE")

        val mouseButton = when (normalized) {
            "MOUSELEFT", "MOUSE1" -> InputConstants.MOUSE_BUTTON_LEFT
            "MOUSERIGHT", "MOUSE2" -> InputConstants.MOUSE_BUTTON_RIGHT
            "MOUSEMIDDLE", "MOUSE3" -> InputConstants.MOUSE_BUTTON_MIDDLE
            else -> {
                if (!normalized.startsWith("MOUSE")) {
                    return null
                }

                val mouseIndex = normalized.removePrefix("MOUSE").toIntOrNull() ?: return null
                if (mouseIndex <= 0) {
                    return null
                }
                mouseIndex
            }
        }

        return mouseButtonToBind(mouseButton)
    }
}
