package dev.astera.impl.gui.components.impl.command_ui

import dev.astera.AsteraClient
import dev.astera.impl.commands.SettingCommand

object CommandHUD {

    fun getSuggestions(text: String): List<String> {
        val prefix = AsteraClient.COMMAND_MANAGER.prefix
        if (!text.startsWith(prefix)) return emptyList()

        val rawInput = text.substring(prefix.length)
        
        // Split input by space
        val parts = rawInput.split(" ")
        val suggestions = mutableListOf<String>()

        if (parts.size <= 1) {
            // Typing command or module name (first word)
            val query = parts[0].lowercase()
            
            AsteraClient.COMMAND_MANAGER.commands.forEach { cmd ->
                if (cmd.name.lowercase().startsWith(query)) suggestions.add(cmd.name.lowercase())
                cmd.aliases.forEach { if (it.lowercase().startsWith(query)) suggestions.add(it.lowercase()) }
            }
            AsteraClient.MODULE_MANAGER.modules.forEach { mod ->
                if (mod.name.lowercase().startsWith(query)) suggestions.add(mod.name.lowercase())
            }
        } else {
            // Typing arguments after command or module name
            val cmdName = parts[0].lowercase()
            val command = AsteraClient.COMMAND_MANAGER.commands.find {
                it.name.equals(cmdName, ignoreCase = true) || it.aliases.any { a -> a.equals(cmdName, ignoreCase = true) }
            }

            val currentArgQuery = parts.last().lowercase()

            if (command != null) {
                // Command argument suggestions
                val argsSoFar = parts.subList(1, parts.size).toTypedArray()
                val cmdSuggestions = command.getSuggestions(argsSoFar)
                cmdSuggestions.forEach { s ->
                    if (s.lowercase().startsWith(currentArgQuery)) {
                        suggestions.add(s)
                    }
                }
            } else {
                val module = AsteraClient.MODULE_MANAGER.getModuleByName(cmdName)
                if (module != null) {
                    val setter = AsteraClient.COMMAND_MANAGER.commands.find { it is SettingCommand } as? SettingCommand
                    if (setter != null) {
                        val modSuggestions = setter.getSuggestions(parts.subList(1, parts.size).toTypedArray())
                        modSuggestions.forEach { s ->
                            if (s.lowercase().startsWith(currentArgQuery)) {
                                suggestions.add(s)
                            }
                        }
                    }
                }
            }
        }

        return suggestions.distinct().sorted()
    }
}