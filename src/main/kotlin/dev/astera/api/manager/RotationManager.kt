package dev.astera.api.manager

import dev.astera.api.core.Module
import dev.astera.api.event.EventBus
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.TickEvent
import dev.astera.api.event.impl.player.PositionEvent
import dev.astera.api.utils.client.PacketUtil
import dev.astera.api.utils.player.rotation.Rotation
import net.minecraft.client.Minecraft
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import java.util.concurrent.CopyOnWriteArrayList

object RotationManager {
    private val mc: Minecraft get() = Minecraft.getInstance()

    @JvmStatic var doPost: Boolean = false
    @JvmStatic var rotating: Boolean = false
    @JvmStatic var rotatedThisTick: Boolean = false
    @JvmStatic var renderTime: Long = 0L
    @JvmStatic var renderYaw: Float = 0f
    @JvmStatic var renderPitch: Float = 0f
    @JvmStatic var doYaw: Float = 0f
    @JvmStatic var doPitch: Float = 0f
    @JvmStatic var sentYawThisTick: Float = 0f
    @JvmStatic var sentPitchThisTick: Float = 0f
    @JvmStatic var runnable: Runnable? = null

    val rotations = CopyOnWriteArrayList<Rotation>()

    enum class Prior {
        Phase,
        AutoCrystal,
        Aura,
        Piston,
        Elytra,
        Block,
        SpeedMine;

        companion object {
            @JvmStatic
            fun getPrior(prior: Prior?): Int {
                return when (prior) {
                    Phase -> Int.MAX_VALUE
                    Aura -> Int.MAX_VALUE - 1000
                    AutoCrystal -> Int.MAX_VALUE - 500
                    SpeedMine -> Int.MAX_VALUE - 450
                    Piston -> Int.MAX_VALUE - 700
                    Elytra -> Int.MAX_VALUE - 600
                    Block -> Int.MAX_VALUE - 400
                    null -> 0
                }
            }
        }
    }

    fun init() {
        EventBus.subscribe(this)
    }

    @EventHandler(priority = Int.MAX_VALUE)
    fun onTick(event: TickEvent) {
        rotatedThisTick = false
    }

    @EventHandler(priority = Int.MAX_VALUE - 1)
    fun pre(pre: PositionEvent.Pre) {
        val player = mc.player ?: return
        if (mc.level == null) return

        if (rotations.isEmpty()) {
            rotatedThisTick = false
            return
        }
        if (isRotating()) {
            return
        }

        val first = rotations.maxByOrNull { it.prior } ?: return

        renderYaw = first.yaw
        renderPitch = first.pitch
        renderTime = System.currentTimeMillis()

        runnable = first.runnable
        doYaw = first.yaw
        doPitch = first.pitch
        sentYawThisTick = first.yaw
        sentPitchThisTick = first.pitch

        rotating = true
        rotatedThisTick = true
        doPost = true
    }

    @EventHandler
    fun post(post: PositionEvent.Post) {
        val player = mc.player ?: return
        if (mc.level == null) return

        if (doPost && rotating) {
            try {
                runnable?.run()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                rotations.clear()
            }
        }

        doPost = false
        rotating = false
    }

    @JvmStatic
    fun addList(
        yaw: Float,
        pitch: Float,
        prior: Int,
        runnable: Runnable? = null,
        module: Module? = null,
        kind: RequestKind? = null,
        snap: Boolean = false
    ) {
        if (module != null) {
            rotations.removeIf { it.module == module }
        } else {
            rotations.removeIf { it.prior == prior }
        }
        val rot = Rotation(yaw, pitch, prior, runnable, module, kind)
        rot.snap = snap
        rotations.add(rot)
        val top = rotations.maxByOrNull { it.prior }
        doYaw = top?.yaw ?: yaw
        doPitch = top?.pitch ?: pitch
    }

    @JvmStatic
    fun getRotationVector(): Vec3 {
        val player = mc.player ?: return Vec3.ZERO
        if (mc.level == null) return Vec3.ZERO

        var yaw = player.yRot
        var pitch = player.xRot

        if (rotations.isNotEmpty()) {
            val active = rotations.maxByOrNull { it.prior }
            yaw = active?.yaw ?: doYaw
            pitch = active?.pitch ?: doPitch
        } else if (rotating || rotatedThisTick) {
            yaw = sentYawThisTick
            pitch = sentPitchThisTick
        }

        val f = pitch * (Math.PI.toFloat() / 180f)
        val g = -yaw * (Math.PI.toFloat() / 180f)
        val h = kotlin.math.cos(g)
        val i = kotlin.math.sin(g)
        val j = kotlin.math.cos(f)
        val k = kotlin.math.sin(f)
        return Vec3((i * j).toDouble(), (-k).toDouble(), (h * j).toDouble())
    }

    @JvmStatic
    fun addList(yaw: Float, pitch: Float, prior: Int) {
        addList(yaw, pitch, prior, null, null, null, false)
    }

    @JvmStatic
    fun addList(yaw: Float, pitch: Float, prior: Int, runnable: Runnable? = null) {
        addList(yaw, pitch, prior, runnable, null, null, false)
    }

    @JvmStatic
    fun addList(yaw: Float, pitch: Float, prior: Prior, runnable: Runnable? = null) {
        addList(yaw, pitch, Prior.getPrior(prior), runnable, null, null, false)
    }

    @JvmStatic
    fun addList(yaw: Float, pitch: Float, prior: Prior) {
        addList(yaw, pitch, Prior.getPrior(prior), null, null, null, false)
    }

    @JvmStatic
    fun doPacketRotate(yaw: Float, pitch: Float) {
        val player = mc.player ?: return
        renderTime = System.currentTimeMillis()
        renderYaw = yaw
        renderPitch = pitch
        doYaw = yaw
        doPitch = pitch
        sentYawThisTick = yaw
        sentPitchThisTick = pitch
        rotatedThisTick = true

        PacketUtil.sendPacket(
            ServerboundMovePlayerPacket.PosRot(
                player.x, player.y, player.z,
                yaw, pitch,
                player.onGround(),
                player.horizontalCollision
            )
        )
    }

    @JvmStatic
    fun isRenderTime(): Boolean {
        return System.currentTimeMillis() - renderTime < 200
    }

    @JvmStatic
    fun isRotated(): Boolean {
        return rotations.isNotEmpty()
    }

    @JvmStatic
    fun isRotating(): Boolean {
        return rotating
    }

    @JvmStatic
    fun isApplyingRotationThisTick(): Boolean {
        return rotations.isNotEmpty() || rotating || rotatedThisTick
    }

    @JvmStatic
    fun hasActiveRotation(): Boolean {
        return rotations.isNotEmpty() || rotating
    }

    @JvmStatic
    fun getActiveYaw(): Float {
        if (rotations.isNotEmpty()) {
            return rotations.maxByOrNull { it.prior }?.yaw ?: doYaw
        }
        if (rotating || rotatedThisTick) return sentYawThisTick
        if (isRenderTime()) return renderYaw
        return mc.player?.yRot ?: 0f
    }

    @JvmStatic
    fun getActivePitch(): Float {
        if (rotations.isNotEmpty()) {
            return rotations.maxByOrNull { it.prior }?.pitch ?: doPitch
        }
        if (rotating || rotatedThisTick) return sentPitchThisTick
        if (isRenderTime()) return renderPitch
        return mc.player?.xRot ?: 0f
    }

    @JvmStatic fun doRotate(module: Module?, yaw: Float, pitch: Float, priority: Int = Int.MAX_VALUE) =
        addList(yaw, pitch, priority, null, module, RequestKind.GENERAL, false)

    @JvmStatic fun rotate(yaw: Float, pitch: Float, priority: Int, snap: Boolean = false) =
        addList(yaw, pitch, priority, null, null, null, snap)

    @JvmStatic fun rotate(rotations: FloatArray, priority: Int, snap: Boolean = false) =
        rotate(rotations[0], rotations[1], priority, snap)

    @JvmStatic fun rotate(yaw: Float, pitch: Float, module: Module, snap: Boolean = false) =
        addList(yaw, pitch, 100, null, module, null, snap)

    @JvmStatic fun rotate(rotations: FloatArray, module: Module, snap: Boolean = false) =
        rotate(rotations[0], rotations[1], module, snap)

    @JvmStatic fun rotate(yaw: Float, pitch: Float, module: Module, priority: Int, snap: Boolean = false) =
        addList(yaw, pitch, priority, null, module, null, snap)

    @JvmStatic fun rotate(rotations: FloatArray, module: Module, priority: Int, snap: Boolean = false) =
        rotate(rotations[0], rotations[1], module, priority, snap)

    @JvmStatic fun rotateTo(target: Rotation) =
        addList(target.yaw, target.pitch, target.priority, target.runnable, target.module, target.kind, target.snap)

    @JvmStatic fun request(yaw: Float, pitch: Float, module: Module, kind: RequestKind? = null, snap: Boolean = false) =
        addList(yaw, pitch, 100, null, module, kind, snap)

    @JvmStatic fun request(yaw: Float, pitch: Float, module: Module, kind: RequestKind? = null, priority: Int = 100, snap: Boolean = false) =
        addList(yaw, pitch, priority, null, module, kind, snap)

    @JvmStatic fun request(rotations: FloatArray, module: Module, kind: RequestKind? = null, priority: Int = 100, snap: Boolean = false) =
        addList(rotations[0], rotations[1], priority, null, module, kind, snap)

    @JvmStatic fun request(yaw: Float, pitch: Float, priority: Int, kind: RequestKind? = null, snap: Boolean = false) =
        addList(yaw, pitch, priority, null, null, kind, snap)

    @JvmStatic fun request(rotations: FloatArray, priority: Int, kind: RequestKind? = null, snap: Boolean = false) =
        addList(rotations[0], rotations[1], priority, null, null, kind, snap)

    @JvmStatic fun silent(yaw: Float, pitch: Float, action: Runnable? = null) {
        doPacketRotate(yaw, pitch)
        action?.run()
    }

    @JvmStatic fun clear() { rotations.clear() }
    @JvmStatic fun clear(module: Module) {
        rotations.removeIf { it.module == module }
        if (rotations.isEmpty()) {
            rotating = false
            doPost = false
        }
    }
    @JvmStatic fun clear(priority: Int) {
        rotations.removeIf { it.prior == priority }
        if (rotations.isEmpty()) {
            rotating = false
            doPost = false
        }
    }

    @JvmStatic
    fun shouldApplyToItemUse(player: net.minecraft.world.entity.player.Player?): Boolean {
        if (!isApplyingRotationThisTick()) return false
        val active = rotations.maxByOrNull { it.prior } ?: return false

        // ATTACK and MINE rotations should NEVER redirect player item use (pearls, fireworks, food, shields, potions, etc.)
        if (active.kind == RequestKind.ATTACK || active.kind == RequestKind.MINE) {
            return false
        }

        val p = player ?: mc.player ?: return true
        val hand = if (p.isUsingItem) p.usedItemHand else net.minecraft.world.InteractionHand.MAIN_HAND
        val itemInHand = p.getItemInHand(hand)

        if (itemInHand.`is`(net.minecraft.world.item.Items.ENDER_PEARL)) {
            return active.kind == RequestKind.PEARL
        }

        return true
    }

    @JvmStatic fun getRotationYaw(): Float = if (isRotating()) doYaw else mc.player?.yRot ?: 0f
    @JvmStatic fun getRotationPitch(): Float = if (isRotating()) doPitch else mc.player?.xRot ?: 0f
    @JvmStatic val serverYaw: Float get() = renderYaw
    @JvmStatic val serverPitch: Float get() = renderPitch

    @JvmStatic fun isServerAligned(yaw: Float, pitch: Float, tolerance: Float = 2.0f): Boolean {
        if (!isRenderTime()) return false
        val yDiff = kotlin.math.abs(Mth.wrapDegrees(yaw - renderYaw))
        val xDiff = kotlin.math.abs(pitch - renderPitch)
        return yDiff <= tolerance && xDiff <= tolerance
    }
    @JvmStatic fun isReady(module: Module, kind: RequestKind? = null, yaw: Float = 0f, pitch: Float = 0f, tolerance: Float = 2.0f): Boolean = isServerAligned(yaw, pitch, tolerance)
    @JvmStatic fun isReady(priority: Int, kind: RequestKind? = null, yaw: Float = 0f, pitch: Float = 0f, tolerance: Float = 2.0f): Boolean = isServerAligned(yaw, pitch, tolerance)
    @JvmStatic fun stageNextPacketRequest(module: Module, kind: RequestKind? = null, yaw: Float = 0f, pitch: Float = 0f, priority: Int = 100, snap: Boolean = false) =
        addList(yaw, pitch, priority, null, module, kind, snap)
    @JvmStatic fun stageNextPacketRequest(priority: Int, kind: RequestKind? = null, yaw: Float = 0f, pitch: Float = 0f, snap: Boolean = false) =
        addList(yaw, pitch, priority, null, null, kind, snap)
    @JvmStatic fun shouldVisualizeRotation(): Boolean = isRenderTime()

    enum class RequestKind { PEARL, PLACE, ATTACK, MINE, INTERACT, GENERAL }
}
