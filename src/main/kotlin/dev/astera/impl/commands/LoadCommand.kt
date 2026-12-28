package dev.astera.impl.commands

import dev.astera.api.core.Command
import dev.astera.api.core.config.ConfigService
import dev.astera.api.utils.client.ChatUtils

class LoadCommand : Command(
    "load",
    "Load the saved config state",
    "load",
    emptyArray()
) {
    override fun execute(args: Array<String>) {
        runCatching {
            ConfigService.loadFeatures()
            ChatUtils.sendMessage("{green}Config has been loaded.")
        }.onFailure {
            ChatUtils.sendMessage("{red}Config has not been loaded: {gray}${it.message}")
        }
    }
}
