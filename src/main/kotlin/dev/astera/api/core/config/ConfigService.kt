package dev.astera.api.core.config

import dev.astera.impl.manager.ConfigManager

object ConfigService {
    fun saveFeatures() {
        ConfigManager.saveConfig()
    }

    fun loadFeatures() {
        ConfigManager.loadConfig()
    }

    fun saveConfig(name: String, mode: ConfigMode) {
        when (mode) {
            ConfigMode.ALL -> ConfigManager.saveConfig(name)
            ConfigMode.SETTINGS -> ConfigManager.saveModulesOnly(name)
            ConfigMode.KEYBIND -> ConfigManager.saveBindsOnly(name)
            ConfigMode.COLOR -> ConfigManager.saveColorsOnly(name)
        }
    }

    fun loadConfig(name: String, mode: ConfigMode) {
        when (mode) {
            ConfigMode.ALL -> ConfigManager.loadConfig(name)
            ConfigMode.SETTINGS -> ConfigManager.loadModulesOnly(name)
            ConfigMode.KEYBIND -> ConfigManager.loadBindsOnly(name)
            ConfigMode.COLOR -> ConfigManager.loadColorsOnly(name)
        }
    }

    fun listConfigs(): List<String> {
        return ConfigManager.listConfigs("all")
    }
}
