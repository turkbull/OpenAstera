package dev.astera.api.utils.player.rotation

import dev.astera.api.manager.RotationManager
import dev.astera.api.utils.client.InteractionUtil
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.Shapes

object RotationUtils {
    private val mc = Minecraft.getInstance()

    fun wrapDegrees(angle: Float): Float {
        var a = angle % 360f
        if (a >= 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    fun yRotDifference(targetYaw: Float, currentYaw: Float): Float {
        var diff = (targetYaw - currentYaw) % 360f
        if (diff >= 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    fun alignYRot(playerYaw: Float, currentYaw: Float): Float {
        val wraps = kotlin.math.round((currentYaw - playerYaw) / 360f)
        return playerYaw + wraps * 360f
    }

    fun getRotationsTo(src: Vec3, dest: Vec3): FloatArray = Rotation.getRotations(src, dest)

    fun lookDistanceTo(yaw: Float, pitch: Float): Double {
        val player = mc.player ?: return 0.0
        val yawChange = kotlin.math.abs(yaw - player.yRot)
        val pitchChange = kotlin.math.abs(pitch - player.xRot)
        return kotlin.math.sqrt(yawChange * yawChange + pitchChange * pitchChange.toDouble())
    }

    fun setRotation(rotation: FloatArray, priority: Int = 100, snap: Boolean = false) {
        RotationManager.rotate(rotation, priority, snap)
    }

    fun setRotation(rotation: Rotation) {
        RotationManager.rotateTo(rotation)
    }

    fun setRotation(yaw: Float, pitch: Float, priority: Int = 100, snap: Boolean = false) {
        RotationManager.rotate(yaw, pitch, priority, snap)
    }

    fun getBlockRotations(pos: BlockPos, facing: Direction? = InteractionUtil.calcSide(pos), from: Entity? = mc.player): FloatArray? {
        val source = from ?: return null
        if (facing == null) {
            return null
        }

        val hitVec = Vec3.atCenterOf(pos).add(
            facing.unitVec3.scale(0.5)
        )
        return getRotationsTo(source.eyePosition, hitVec)
    }

    fun getRotations(x: Double, y: Double, z: Double, from: Entity? = mc.player): FloatArray {
        val source = from ?: return floatArrayOf()
        return getRotationsTo(source.eyePosition, Vec3(x, y, z))
    }

    fun getRotations(pos: BlockPos, facing: Direction?, from: Entity, state: BlockState): FloatArray {
        val level = mc.level
        val shape = if (level != null) state.getCollisionShape(level, pos) else Shapes.empty()
        val bounds: AABB = if (shape.isEmpty) AABB.unitCubeFromLowerCorner(Vec3.ZERO) else shape.bounds()

        var x = pos.x + (bounds.minX + bounds.maxX) / 2.0
        var y = pos.y + (bounds.minY + bounds.maxY) / 2.0
        var z = pos.z + (bounds.minZ + bounds.maxZ) / 2.0

        if (facing != null) {
            x += facing.stepX * ((bounds.minX + bounds.maxX) / 2.0)
            y += facing.stepY * ((bounds.minY + bounds.maxY) / 2.0)
            z += facing.stepZ * ((bounds.minZ + bounds.maxZ) / 2.0)
        }

        return getRotations(x, y, z, from)
    }

    fun fixYaw(yaw: Float): Float {
        var diff = yaw - RotationManager.serverYaw
        if (diff < -180.0f || diff > 180.0f) {
            val round = kotlin.math.round(kotlin.math.abs(diff / 360.0f))
            diff = if (diff < 0.0f) diff + 360.0f * round else diff - 360.0f * round
        }
        return yaw
    }

    fun getRotationVector(yaw: Float, pitch: Float): Vec3 = Vec3.directionFromRotation(pitch, yaw)

    fun getActualYaw(): Float = RotationManager.getRotationYaw()

    fun getActualPitch(): Float = RotationManager.getRotationPitch()

    fun doRotate(pos: BlockPos, strictDirection: Boolean = true) {
        val side = if (strictDirection) InteractionUtil.calcSide(pos) else Direction.DOWN
        val rotations = getBlockRotations(pos, side)
        if (rotations != null) {
            setRotation(rotations)
        }
    }

    fun doSilentRotate(rotation: Rotation) {
        RotationManager.silent(rotation.yaw, rotation.pitch)
    }

    fun doSilentRotate(rotation: FloatArray) {
        doSilentRotate(Rotation(yaw = rotation[0], pitch = rotation[1]))
    }

    fun doSilentRotate(pos: BlockPos, strictDirection: Boolean = true) {
        val side = if (strictDirection) InteractionUtil.calcSide(pos) else Direction.DOWN
        val rotations = getBlockRotations(pos, side)
        if (rotations != null) {
            doSilentRotate(rotations)
        }
    }

    fun silentSync() {
        RotationManager.silent(getActualYaw(), getActualPitch())
    }

    fun packetRotate(yaw: Float, pitch: Float) {
        RotationManager.silent(yaw, pitch)
    }

    fun packetRotate(rots: FloatArray) {
        packetRotate(rots[0], rots[1])
    }
}
