package dev.astera.impl.manager

import dev.astera.api.core.Command
import dev.astera.api.utils.client.ChatUtils
import dev.astera.impl.commands.BindCommand
import dev.astera.impl.commands.FriendCommand
import dev.astera.impl.commands.ListConfigCommand
import dev.astera.impl.commands.LoadCommand
import dev.astera.impl.commands.LoadConfigCommand
import dev.astera.impl.commands.SaveCommand
import dev.astera.impl.commands.SaveConfigCommand
import dev.astera.impl.commands.SettingCommand

object CommandManager {
    private val WHITESPACE = Regex("\\s+")

    val commands = mutableListOf<Command>()
    var prefix = "."

    fun init() {
        commands.clear()
        commands.addAll(
            listOf(
                BindCommand(),
                SettingCommand(),
                SaveCommand(),
                LoadCommand(),
                SaveConfigCommand(),
                LoadConfigCommand(),
                ListConfigCommand(),
                FriendCommand()
            )
        )
        rebuildDispatcher()
    }

    fun registerCommand(command: Command) {
        if (commands.any { it.javaClass == command.javaClass }) return
        commands.add(command)
        rebuildDispatcher()
    }

    fun unregisterCommand(command: Command) {
        if (commands.remove(command)) {
            rebuildDispatcher()
        }
    }

    private fun rebuildDispatcher() {
        runCatching { AsteraCommandDispatcher.init() }
            .onFailure { error -> System.err.println("Failed to rebuild command dispatcher: ${error.message}") }
    }

    fun execute(input: String) {
        if (!input.startsWith(prefix)) return

        val trimmed = input.removePrefix(prefix).trim()
        if (trimmed.isEmpty()) return

        val args = trimmed.split(WHITESPACE)
        val commandName = args.first()
        val commandArgs = args.drop(1).toTypedArray()

        val command = findCommand(commandName)
        if (command != null) {
            command.execute(commandArgs)
            return
        }

        val module = ModuleManager.getModuleByName(commandName)
        if (module != null) {
            commands.filterIsInstance<SettingCommand>().firstOrNull()
                ?.executeModuleSetting(module, commandArgs)
            return
        }

        ChatUtils.sendMessage("{red}Command or Module '{gray}$commandName{red}' not found!")
    }

    private fun findCommand(name: String): Command? {
        return commands.firstOrNull { command ->
            command.name.equals(name, ignoreCase = true) ||
                command.aliases.any { it.equals(name, ignoreCase = true) }
        }
    }
}
