package dev.astera.api.manager

object PlayerManager {
    @JvmStatic
    val serverYaw: Float
        get() = RotationManager.serverYaw

    @JvmStatic
    val serverPitch: Float
        get() = RotationManager.serverPitch
}
