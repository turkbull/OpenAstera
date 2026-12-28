package dev.astera.impl.commands

import dev.astera.api.core.Command
import dev.astera.api.core.config.ConfigService
import dev.astera.api.utils.client.ChatUtils

class SaveCommand : Command(
    "save",
    "Save the current config state",
    "save",
    emptyArray()
) {
    override fun execute(args: Array<String>) {
        runCatching {
            ConfigService.saveFeatures()
            ChatUtils.sendMessage("{green}Config has been saved.")
        }.onFailure {
            ChatUtils.sendMessage("{red}Config has not been saved: {gray}${it.message}")
        }
    }
}
