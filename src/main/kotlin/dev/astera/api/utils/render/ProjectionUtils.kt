package dev.astera.api.utils.render

import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.PlayerInfo
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.GameType
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector4f

object ProjectionUtils {
    private val mc = Minecraft.getInstance()
    private const val NEAR_CLIP_EPSILON = 0.0001f

    val projectionMatrix: Matrix4f = Matrix4f()
    val modelViewMatrix: Matrix4f = Matrix4f()
    val positionMatrix: Matrix4f = Matrix4f()
    private var cameraPosition: Vec3 = Vec3.ZERO

    @JvmStatic
    fun captureCamera(position: Vec3) {
        cameraPosition = position
    }

    fun project(position: Vec3): Vec3 {
        val displayWidth = mc.window.width
        val displayHeight = mc.window.height
        val relativePosition = Vector4f(
            (position.x - cameraPosition.x).toFloat(),
            (position.y - cameraPosition.y).toFloat(),
            (position.z - cameraPosition.z).toFloat(),
            1.0f
        ).mul(positionMatrix)

        val clipPosition = Matrix4f(projectionMatrix)
            .mul(modelViewMatrix)
            .transform(relativePosition)

        if (clipPosition.w <= NEAR_CLIP_EPSILON) {
            return Vec3(-9999.0, -9999.0, -2.0) //note: if this causes problem use this: return Vec3(0.0, 0.0, -1.0) this is a hacky solution to prevent rendering of things behind the camera, but it may cause issues with some things like nametags and other things that use projection.
        }

        val normalizedX = clipPosition.x / clipPosition.w
        val normalizedY = clipPosition.y / clipPosition.w
        val normalizedZ = clipPosition.z / clipPosition.w
        val screenX = (normalizedX * 0.5f + 0.5f) * displayWidth
        val screenY = (0.5f - normalizedY * 0.5f) * displayHeight

        val scaleFactor = mc.window.guiScale
        return Vec3(
            screenX.toDouble() / scaleFactor,
            screenY.toDouble() / scaleFactor,
            normalizedZ.toDouble()
        )
    }

    fun projectionVisible(position: Vec3): Boolean = position.z >= -1.0 && position.z <= 1.0 && position.x > -5000.0

    fun getRenderPos(entity: Entity, tickDelta: Float): Vec3 {
        val x = Mth.lerp(tickDelta.toDouble(), entity.xOld, entity.x)
        val y = Mth.lerp(tickDelta.toDouble(), entity.yOld, entity.y)
        val z = Mth.lerp(tickDelta.toDouble(), entity.zOld, entity.z)
        return Vec3(x, y, z)
    }

    fun getGameMode(player: Player): GameType {
        val info: PlayerInfo = mc.connection?.getPlayerInfo(player.uuid) ?: return GameType.SURVIVAL
        return info.gameMode
    }

    fun getGameModeName(gameMode: GameType): String {
        return when (gameMode) {
            GameType.CREATIVE -> "C"
            GameType.ADVENTURE -> "A"
            GameType.SPECTATOR -> "SP"
            else -> "S"
        }
    }

    fun getLatency(player: Player): Int {
        val info = mc.connection?.getPlayerInfo(player.uuid) ?: return 0
        return info.latency
    }
}
