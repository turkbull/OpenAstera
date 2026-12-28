package dev.astera.api.core

import java.awt.Color

open class Configs<T>(
    val name: String,
    val description: String,
    val defaultValue: T,
    var isLegit: Boolean = false,
    private val visibility: () -> Boolean = { true }
) {
    private var value: T = defaultValue
    private val valueChangeListeners = mutableListOf<() -> Unit>()

    fun getValue(): T = value
    fun setValue(newValue: T) {
        if (value == newValue) return

        value = newValue
        valueChangeListeners.forEach { it.invoke() }
        onValueChange?.invoke()
    }

    fun reset() {
        setValue(defaultValue)
    }

    fun onChanged(listener: () -> Unit) {
        valueChangeListeners.add(listener)
    }

    companion object {
        var onValueChange: (() -> Unit)? = null
    }

    fun isVisible(): Boolean = visibility()
}

class GroupConfigs(
    name: String,
    description: String,
    visibility: () -> Boolean = { true }
) : Configs<Unit>(name, description, Unit, false, visibility) {
    val configs = mutableListOf<Configs<*>>()

    fun registerSettings(vararg settings: Configs<*>) {
        configs.addAll(settings)
    }
}

class BooleanConfigs(
    name: String,
    description: String,
    defaultValue: Boolean,
    visibility: () -> Boolean = { true }
) : Configs<Boolean>(name, description, defaultValue, false, visibility)

class NumberConfigs(
    name: String,
    description: String,
    defaultValue: Double,
    val min: Double,
    val max: Double,
    val precision: Int = 1,
    visibility: () -> Boolean = { true }
) : Configs<Double>(name, description, defaultValue, false, visibility)
 
class EnumConfigs<T : Enum<T>>(
    name: String,
    description: String,
    defaultValue: T,
    var legitModes: List<T>? = null,
    visibility: () -> Boolean = { true }
) : Configs<T>(name, description, defaultValue, false, visibility) {
    val modes: Array<out T> = defaultValue.declaringJavaClass.enumConstants

    fun nextMode() {
        val allModes = modes.toList()
        if (allModes.isEmpty()) return

        val currentIndex = allModes.indexOf(getValue())
        val nextIndex = (currentIndex + 1) % allModes.size
        setValue(allModes[nextIndex])
    }
}

class ColorConfigs(
    name: String,
    description: String,
    defaultValue: Int,
    val hasAlpha: Boolean = true,
    var isRainbow: Boolean = false,
    var isSync: Boolean = true,
    visibility: () -> Boolean = { true }
) : Configs<Int>(name, description, defaultValue, false, visibility) {
    val savedColors: MutableList<Int?> = MutableList(5) { null }

    var savedColor: Int?
        get() = savedColors.firstOrNull { it != null }
        set(value) {
            if (value != null) {
                val emptyIndex = savedColors.indexOfFirst { it == null }
                if (emptyIndex != -1) {
                    savedColors[emptyIndex] = value
                } else {
                    savedColors[0] = value
                }
            }
        }

    @JvmOverloads
    fun getColor(offset: Float = 0f): Int {
        if (isSync) {
            val mainColor = dev.astera.impl.modules.core.ColorsFunction.getColor(offset)
            if (hasAlpha) {
                val alphaChannel = (getValue() ushr 24) and 0xFF
                return (mainColor and 0x00FFFFFF) or (alphaChannel shl 24)
            }
            return mainColor
        }
        if (isRainbow) {
            val speed = 2000L
            val hue = (System.currentTimeMillis() % speed).toFloat() / speed
            val color = Color.getHSBColor(hue, 0.7f, 1.0f)
            return Color(color.red, color.green, color.blue, (getValue() shr 24) and 0xFF).rgb
        }
        return getValue()
    }

    fun getColor(offset: Int): Int = getColor(offset.toFloat())

    fun getStaticColor(): Int {
        if (isSync) {
            val alphaChannel = if (hasAlpha) (getValue() ushr 24) and 0xFF else 255
            return dev.astera.impl.modules.core.ColorsFunction.getStaticColor(alphaChannel)
        }
        return getValue()
    }
}

class StringConfigs(
    name: String,
    description: String,
    defaultValue: String,
    visibility: () -> Boolean = { true }
) : Configs<String>(name, description, defaultValue, false, visibility)

class BindConfigs(
    name: String,
    description: String,
    defaultValue: Int = 0,
    visibility: () -> Boolean = { true }
) : Configs<Int>(name, description, defaultValue, false, visibility)

