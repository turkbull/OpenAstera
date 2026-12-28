package dev.astera.api.utils.player.rotation

import dev.astera.api.core.Module
import dev.astera.api.manager.RotationManager
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3

class Rotation(
    val yaw: Float,
    val pitch: Float,
    val priority: Int = 0,
    val runnable: Runnable? = null,
    val module: Module? = null,
    val kind: RotationManager.RequestKind? = null
) {
    val prior: Int get() = priority
    val time: Long = System.currentTimeMillis()
    var snap: Boolean = false

    constructor(priority: Int, yaw: Float, pitch: Float, snap: Boolean = false) : this(yaw, pitch, priority, null, null, null) {
        this.snap = snap
    }

    constructor(yaw: Float, pitch: Float) : this(yaw, pitch, 0, null, null, null)

    constructor(yaw: Float, pitch: Float, priority: Int, runnable: Runnable?) : this(yaw, pitch, priority, runnable, null, null)

    companion object {
        fun getRotations(from: Vec3, to: Vec3): FloatArray {
            val delta = to.subtract(from)
            val yaw = Math.toDegrees(kotlin.math.atan2(delta.z, delta.x)).toFloat() - 90f
            val pitch = Math.toDegrees(-kotlin.math.atan2(delta.y, kotlin.math.hypot(delta.x, delta.z))).toFloat()
            return floatArrayOf(Mth.wrapDegrees(yaw), Mth.wrapDegrees(pitch))
        }
    }
}
