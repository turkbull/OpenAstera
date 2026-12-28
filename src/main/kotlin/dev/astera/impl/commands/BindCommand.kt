package dev.astera.impl.commands

import dev.astera.AsteraClient
import dev.astera.api.core.BindMode
import dev.astera.api.core.Command
import dev.astera.api.utils.client.ChatUtils

class BindCommand : Command(
    "Bind", "Change a module's keybind", "bind <module> <key> [toggle|hold]", arrayOf("key", "setbind")) {
    override fun execute(args: Array<String>) {
        if (args.size < 2) {
            ChatUtils.sendMessage("{red}Usage: .bind <module> <key|mouse1> [toggle|hold]")
            return
        }

        val module = AsteraClient.MODULE_MANAGER.getModuleByName(args[0])
        if (module == null) {
            ChatUtils.sendMessage("{red}Module '{gray}${args[0]}{red}' not found!")
            return
        }

        val requestedBind = args[1]
        val key = AsteraClient.MODULE_MANAGER.parseBind(requestedBind)
        if (key == null) {
            ChatUtils.sendMessage("{red}Invalid key: {gray}${requestedBind.uppercase()}")
            return
        }

        val bindMode = if (args.size >= 3) {
            when (args[2].uppercase()) {
                "HOLD" -> BindMode.HOLD
                "TOGGLE" -> BindMode.TOGGLE
                else -> {
                    ChatUtils.sendMessage("{red}Invalid bind mode: {gray}${args[2]}{red}. Use toggle or hold.")
                    return
                }
            }
        } else {
            module.bindMode
        }

        module.keyBind = key
        module.bindMode = bindMode
        val modeName = bindMode.name.lowercase()
        ChatUtils.sendMessage("{green}Bound {gray}${module.name}{green} to {gray}${AsteraClient.MODULE_MANAGER.formatBind(key).uppercase()}{green} (${modeName})")
    }
    override fun getSuggestions(args: Array<String>): List<String> {
        if (args.size == 1) {
            return AsteraClient.MODULE_MANAGER.modules.map { it.name.lowercase() }.filter { it.startsWith(args[0].lowercase()) }
        } else if (args.size == 3) {
            return listOf("toggle", "hold").filter { it.startsWith(args[2].lowercase()) }
        }
        return emptyList()
    }
}
