package dev.astera.api.manager

import dev.astera.impl.manager.ModuleManager

object Manager {
    @JvmField
    val rotationManager: RotationManager = RotationManager

    @JvmField
    val playerManager: PlayerManager = PlayerManager

    @JvmField
    val moduleManager: ModuleManager = ModuleManager
}


