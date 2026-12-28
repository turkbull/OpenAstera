package dev.astera.api.manager

import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import net.minecraft.client.Minecraft
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import org.slf4j.LoggerFactory
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

object FriendManager {
    val friends = CopyOnWriteArrayList<String>()

    private val logger = LoggerFactory.getLogger(FriendManager::class.java)
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val listType = object : TypeToken<List<String>>() {}.type
    private val friendsFile: File get() = File(File(Minecraft.getInstance().gameDirectory, "astera"), "friends.json")

    fun init() {
        friendsFile.parentFile.mkdirs()
        loadFriends()
    }

    fun loadFriends() {
        if (!friendsFile.exists()) return

        runCatching {
            val loaded: List<String> = gson.fromJson(friendsFile.readText(), listType) ?: emptyList()
            val cleaned = loaded
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            friends.clear()
            friends.addAll(cleaned)
        }.onFailure { error ->
            logger.error("Failed to load friends from {}", friendsFile, error)
        }
    }

    fun saveFriends() {
        runCatching {
            friendsFile.parentFile.mkdirs()
            friendsFile.writeText(gson.toJson(friends.toList()))
        }.onFailure { error ->
            logger.error("Failed to save friends to {}", friendsFile, error)
        }
    }

    fun isFriend(name: String): Boolean {
        return friends.any { it.equals(name, ignoreCase = true) }
    }

    fun isFriend(entity: Entity): Boolean {
        if (entity is Player) {
            return isFriend(entity.scoreboardName) || isFriend(entity.name.string)
        }
        return isFriend(entity.name.string)
    }

    fun addFriend(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || isFriend(trimmed)) return

        friends.add(trimmed)
        saveFriends()
    }

    fun removeFriend(name: String) {
        val existing = friends.firstOrNull { it.equals(name, ignoreCase = true) } ?: return
        friends.remove(existing)
        saveFriends()
    }

    fun clearFriends() {
        if (friends.isEmpty()) return
        friends.clear()
        saveFriends()
    }
}
