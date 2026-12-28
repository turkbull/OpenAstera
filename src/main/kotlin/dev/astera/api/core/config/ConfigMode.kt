package dev.astera.api.core.config

import dev.astera.api.core.Configs

enum class ConfigMode {
    ALL,
    SETTINGS,
    KEYBIND,
    COLOR;

    fun accept(setting: Configs<*>): Boolean {
        return when (this) {
            ALL -> true
            SETTINGS -> setting !is dev.astera.api.core.ColorConfigs
            KEYBIND -> false
            COLOR -> setting is dev.astera.api.core.ColorConfigs
        }
    }
}
