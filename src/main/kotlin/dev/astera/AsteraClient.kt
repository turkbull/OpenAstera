package dev.astera

import dev.astera.api.manager.FriendManager
import dev.astera.api.manager.RotationManager
import dev.astera.impl.manager.*
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.api.ModInitializer
import org.slf4j.LoggerFactory

object AsteraClient : ModInitializer, ClientModInitializer {
    @JvmField
    val CLIENT_NAME = "OpenAstera"
    val CLIENT_VER = "26.4.1"
    val CLIENT_ACCESS = ""
    private val logger = LoggerFactory.getLogger("OpenAstera")

    lateinit var MODULE_MANAGER: ModuleManager
    lateinit var COMMAND_MANAGER: CommandManager
    lateinit var CONFIG_MANAGER: ConfigManager
    lateinit var HUD_MANAGER: HudManager
    lateinit var FRIEND_MANAGER: FriendManager
    lateinit var ROTATE_MANAGER: RotationManager

    override fun onInitialize() {
        logger.info("Initializing {}...", CLIENT_NAME)

        MODULE_MANAGER = ModuleManager
        COMMAND_MANAGER = CommandManager
        CONFIG_MANAGER = ConfigManager
        HUD_MANAGER = HudManager
        FRIEND_MANAGER = FriendManager
        ROTATE_MANAGER = RotationManager

        MODULE_MANAGER.init()
        COMMAND_MANAGER.init()
        FRIEND_MANAGER.init()
        CONFIG_MANAGER.init()
        RotationManager.init()

        Runtime.getRuntime().addShutdownHook(Thread {
            CONFIG_MANAGER.saveConfig()
        })
    }

    override fun onInitializeClient() {
        logger.info("{} client-side initialized!", CLIENT_NAME)
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES)
            .registerReloadListener(object : net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener {
                override fun getFabricId(): net.minecraft.resources.Identifier = net.minecraft.resources.Identifier.fromNamespaceAndPath("astera", "immediate_reload")
                override fun onResourceManagerReload(resourceManager: net.minecraft.server.packs.resources.ResourceManager) {
                    dev.astera.api.utils.render.AsteraImmediateRenderer.resetAll()
                }
            })
    }
}
