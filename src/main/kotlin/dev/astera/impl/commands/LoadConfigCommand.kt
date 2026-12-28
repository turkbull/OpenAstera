package dev.astera.impl.commands

import dev.astera.api.core.Command
import dev.astera.api.core.config.ConfigMode
import dev.astera.api.core.config.ConfigService
import dev.astera.api.utils.client.ChatUtils

class LoadConfigCommand : Command(
    "loadconfig",
    "Load a saved client config",
    "loadconfig <name> [all|settings|keybind|color]",
    emptyArray()
) {
    override fun execute(args: Array<String>) {
        if (args.isEmpty()) {
            ChatUtils.sendMessage("{red}Usage: .loadconfig <name> [all|settings|keybind|color]")
            return
        }

        val name = args[0]
        val mode = if (args.size > 1) {
            runCatching { ConfigMode.valueOf(args[1].uppercase()) }.getOrElse { ConfigMode.ALL }
        } else {
            ConfigMode.ALL
        }

        runCatching {
            ConfigService.loadConfig(name, mode)
            ChatUtils.sendMessage("{green}Loaded config {gray}$name {green}in mode {gray}${mode.name.lowercase()}")
        }.onFailure {
            ChatUtils.sendMessage("{red}Failed to load config: {gray}${it.message}")
        }
    }
}
