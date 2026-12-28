package dev.astera.impl.commands

import dev.astera.api.core.Command
import dev.astera.api.core.config.ConfigService
import dev.astera.api.utils.client.ChatUtils

class ListConfigCommand : Command(
    "listconfig",
    "List saved client configs",
    "listconfig",
    emptyArray()
) {
    override fun execute(args: Array<String>) {
        val configs = ConfigService.listConfigs()
        if (configs.isEmpty()) {
            ChatUtils.sendMessage("{gray}No configs found.")
            return
        }
        ChatUtils.sendMessage("{white}Configs: {gray}${configs.joinToString(", ")}")
    }
}
