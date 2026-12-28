package dev.astera.impl.commands

import dev.astera.api.core.Command
import dev.astera.api.manager.FriendManager
import dev.astera.api.utils.client.ChatUtils

class FriendCommand : Command(
    "Friend",
    "Manage friends",
    "friend <add|remove|list|clear> [name]",
    arrayOf("friends", "fr")
) {
    override fun execute(args: Array<String>) {
        if (args.isEmpty()) {
            ChatUtils.sendMessage("{red}Usage: $syntax")
            return
        }

        val action = args[0].lowercase()

        when (action) {
            "add" -> {
                if (args.size < 2) {
                    ChatUtils.sendMessage("{red}Usage: .friend add <name>")
                    return
                }
                val name = args[1]
                if (FriendManager.isFriend(name)) {
                    ChatUtils.sendMessage("{gray}$name{red} is already your friend!")
                } else {
                    FriendManager.addFriend(name)
                    ChatUtils.sendMessage("{green}Added {gray}$name{green} as a friend.")
                }
            }
            "remove" -> {
                if (args.size < 2) {
                    ChatUtils.sendMessage("{red}Usage: .friend remove <name>")
                    return
                }
                val name = args[1]
                if (!FriendManager.isFriend(name)) {
                    ChatUtils.sendMessage("{gray}$name{red} is not your friend!")
                } else {
                    FriendManager.removeFriend(name)
                    ChatUtils.sendMessage("{yellow}Removed {gray}$name{yellow} from friends.")
                }
            }
            "list" -> {
                if (FriendManager.friends.isEmpty()) {
                    ChatUtils.sendMessage("{gray}You have no friends.")
                } else {
                    ChatUtils.sendMessage("{white}Friends: {gray}${FriendManager.friends.joinToString(", ")}")
                }
            }
            "clear" -> {
                FriendManager.clearFriends()
                ChatUtils.sendMessage("{red}Cleared all friends.")
            }
            else -> ChatUtils.sendMessage("{red}Unknown action. Use add, remove, list, or clear.")
        }
    }
    override fun getSuggestions(args: Array<String>): List<String> {
        if (args.size == 1) {
            return listOf("add", "remove", "list", "clear").filter { it.startsWith(args[0].lowercase()) }
        } else if (args.size == 2 && args[0].lowercase() == "remove") {
            return FriendManager.friends.filter { it.lowercase().startsWith(args[1].lowercase()) }
        }
        return emptyList()
    }
}
