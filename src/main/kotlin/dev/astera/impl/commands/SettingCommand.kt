package dev.astera.impl.commands

import dev.astera.api.core.BindConfigs
import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.Command
import dev.astera.api.core.Configs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.core.StringConfigs
import dev.astera.api.core.config.ConfigService
import dev.astera.api.utils.client.ChatUtils
import dev.astera.impl.manager.ModuleManager
import java.awt.Color

class SettingCommand : Command(
    "Setting",
    "Modify module settings",
    "<module> <setting> <value>",
    arrayOf()
) {
    override fun execute(args: Array<String>) {
        // Module settings are dispatched from CommandManager.
    }

    fun executeModuleSetting(module: Module, args: Array<String>) {
        if (args.isEmpty()) {
            showSettings(module)
            return
        }

        val settingName = args[0]
        if (settingName.equals("reset", ignoreCase = true)) {
            module.configs.forEach { it.reset() }
            ConfigService.saveFeatures()
            ChatUtils.sendMessage("{green}Successfully reset all settings for {gray}${module.name}")
            return
        }

        val setting = findSetting(module, settingName)
        if (setting == null) {
            ChatUtils.sendMessage("{red}Setting '{gray}$settingName{red}' not found for module {gray}${module.name}!")
            return
        }

        if (args.size < 2) {
            ChatUtils.sendMessage("{yellow}${setting.name} current value: {gray}${setting.getValue()}")
            return
        }

        if (!updateSetting(setting, args[1])) return

        ConfigService.saveFeatures()
        ChatUtils.sendMessage("{green}Updated {gray}${module.name} ${setting.name} {green}to {gray}${setting.getValue()}")
    }

    private fun showSettings(module: Module) {
        ChatUtils.sendMessage("{white}${module.name} settings:")
        module.configs.forEach { setting ->
            ChatUtils.sendMessage("{gray}- ${setting.name}: {white}${setting.getValue()}")
        }
    }

    private fun findSetting(module: Module, name: String): Configs<*>? {
        val normalized = normalize(name)
        return module.configs.firstOrNull { normalize(it.name) == normalized }
    }

    private fun updateSetting(setting: Configs<*>, rawValue: String): Boolean {
        when (setting) {
            is BooleanConfigs -> {
                val value = when (rawValue.lowercase()) {
                    "true", "1" -> true
                    "false", "0" -> false
                    else -> {
                        ChatUtils.sendMessage("{red}Invalid boolean value: {gray}$rawValue")
                        return false
                    }
                }
                setting.setValue(value)
            }
            is NumberConfigs -> {
                val value = rawValue.toDoubleOrNull()
                if (value == null) {
                    ChatUtils.sendMessage("{red}Invalid number value: {gray}$rawValue")
                    return false
                }
                setting.setValue(value)
            }
            is EnumConfigs<*> -> {
                val entry = setting.modes.firstOrNull { it.name.equals(rawValue, ignoreCase = true) }
                if (entry == null) {
                    ChatUtils.sendMessage(
                        "{red}Invalid enum value: {gray}$rawValue{red}. Possible values: {gray}" +
                            setting.modes.joinToString(", ") { it.name }
                    )
                    return false
                }
                @Suppress("UNCHECKED_CAST")
                (setting as Configs<Any>).setValue(entry as Any)
            }
            is ColorConfigs -> {
                val parsed = parseColor(rawValue)
                if (parsed == null) {
                    ChatUtils.sendMessage("{red}Invalid color format. Use #RRGGBB or R,G,B[,A]")
                    return false
                }
                setting.setValue(parsed)
            }
            is StringConfigs -> setting.setValue(rawValue)
            is BindConfigs -> {
                val bind = ModuleManager.parseBind(rawValue)
                if (bind == null) {
                    ChatUtils.sendMessage("{red}Invalid keybind: {gray}$rawValue")
                    return false
                }
                setting.setValue(bind)
            }
            else -> {
                ChatUtils.sendMessage("{red}This setting cannot be edited directly.")
                return false
            }
        }
        return true
    }

    private fun parseColor(value: String): Int? {
        if (value.startsWith("#")) {
            return runCatching { Color.decode(value).rgb }.getOrNull()
        }

        val parts = value.split(",").map { it.trim().toIntOrNull() ?: return null }
        if (parts.size !in 3..4 || parts.any { it !in 0..255 }) return null
        return Color(parts[0], parts[1], parts[2], parts.getOrElse(3) { 255 }).rgb
    }

    override fun getSuggestions(args: Array<String>): List<String> {
        if (args.isEmpty()) {
            return ModuleManager.modules.map { it.name.lowercase() }
        }
        if (args.size == 1) {
            val query = args[0].lowercase()
            return ModuleManager.modules.map { it.name.lowercase() }.filter { it.startsWith(query) }
        }

        val module = ModuleManager.getModuleByName(args[0]) ?: return emptyList()
        if (args.size == 2) {
            val query = normalize(args[1])
            val suggestions = module.configs
                .map { normalize(it.name) }
                .filter { it.startsWith(query) }
                .toMutableList()
            if ("reset".startsWith(query)) suggestions.add("reset")
            return suggestions
        }

        val setting = findSetting(module, args[1]) ?: return emptyList()
        val query = args[2].lowercase()
        return when (setting) {
            is BooleanConfigs -> listOf("true", "false").filter { it.startsWith(query) }
            is EnumConfigs<*> -> setting.modes.map { it.name.lowercase() }.filter { it.startsWith(query) }
            else -> emptyList()
        }
    }

    private fun normalize(name: String): String = name.replace(" ", "").lowercase()
}
