package dev.astera.api.utils.math

import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.phys.Vec3
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.LinkedHashMap
import java.util.LinkedList
import java.util.Random

object MathUtils {
    private val random = Random()
    private val mc = Minecraft.getInstance()

    fun getRandom(min: Int, max: Int): Int {
        return min + random.nextInt(max - min + 1)
    }

    fun getRandom(min: Double, max: Double): Double {
        return Math.clamp(min + random.nextDouble() * max, min, max)
    }

    fun getRandom(min: Float, max: Float): Float {
        return Math.clamp(min + random.nextFloat() * max, min, max)
    }

    fun clamp(num: Int, min: Int, max: Int): Int {
        return if (num < min) min else Math.min(num, max)
    }

    fun clamp(num: Float, min: Float, max: Float): Float {
        return if (num < min) min else Math.min(num, max)
    }

    fun clamp(num: Double, min: Double, max: Double): Double {
        return if (num < min) min else Math.min(num, max)
    }

    fun sin(value: Float): Float {
        return Math.sin(value.toDouble()).toFloat()
    }

    fun cos(value: Float): Float {
        return Math.cos(value.toDouble()).toFloat()
    }

    fun wrapDegrees(value: Float): Float {
        return Mth.wrapDegrees(value)
    }

    fun wrapDegrees(value: Double): Double {
        return Mth.wrapDegrees(value)
    }

    fun roundVec(vec3d: Vec3, places: Int): Vec3 {
        return Vec3(round(vec3d.x, places), round(vec3d.y, places), round(vec3d.z, places))
    }

    fun square(input: Double): Double {
        return input * input
    }

    fun round(value: Double, places: Int): Double {
        require(places >= 0)
        var bd = BigDecimal.valueOf(value)
        bd = bd.setScale(places, RoundingMode.FLOOR)
        return bd.toDouble()
    }

    fun wrap(valI: Float): Float {
        var value = valI % 360.0f
        if (value >= 180.0f) {
            value -= 360.0f
        }
        if (value < -180.0f) {
            value += 360.0f
        }
        return value
    }

    fun direction(yaw: Float): Vec3 {
        return Vec3(Math.cos(degToRad(yaw + 90.0)), 0.0, Math.sin(degToRad(yaw + 90.0)))
    }

    fun round(value: Float, places: Int): Float {
        require(places >= 0)
        var bd = BigDecimal.valueOf(value.toDouble())
        bd = bd.setScale(places, RoundingMode.FLOOR)
        return bd.toFloat()
    }

    fun <K, V : Comparable<V>> sortByValue(map: Map<K, V>, descending: Boolean): Map<K, V> {
        val list = LinkedList(map.entries)
        if (descending) {
            list.sortByDescending { it.value }
        } else {
            list.sortBy { it.value }
        }
        val result = LinkedHashMap<K, V>()
        for (entry in list) {
            result[entry.key] = entry.value
        }
        return result
    }

    fun getTimeOfDay(): String {
        val c = Calendar.getInstance()
        val timeOfDay = c.get(Calendar.HOUR_OF_DAY)
        if (timeOfDay < 12) {
            return "Good Morning "
        }
        if (timeOfDay < 16) {
            return "Good Afternoon "
        }
        if (timeOfDay < 21) {
            return "Good Evening "
        }
        return "Good Night "
    }

    fun radToDeg(rad: Double): Double {
        return rad * 57.29578
    }

    fun degToRad(deg: Double): Double {
        return deg * 0.01745329238474369
    }

    fun getIncremental(value: Double, inc: Double): Double {
        val one = 1.0 / inc
        return Math.round(value * one) / one
    }

    fun directionSpeed(speed: Double): DoubleArray {
        val player = mc.player ?: return doubleArrayOf(0.0, 0.0)
        var forward = player.input.moveVector.y
        var side = player.input.moveVector.x
        var yaw = player.yRotO + (player.yRot - player.yRotO) * mc.deltaTracker.getGameTimeDeltaPartialTick(false)
        if (forward != 0.0f) {
            if (side > 0.0f) {
                yaw += if (forward > 0.0f) -45f else 45f
            } else if (side < 0.0f) {
                yaw += if (forward > 0.0f) 45f else -45f
            }
            side = 0.0f
            if (forward > 0.0f) {
                forward = 1.0f
            } else if (forward < 0.0f) {
                forward = -1.0f
            }
        }
        val sin = Math.sin(Math.toRadians((yaw + 90.0f).toDouble()))
        val cos = Math.cos(Math.toRadians((yaw + 90.0f).toDouble()))
        val posX = forward.toDouble() * speed * cos + side.toDouble() * speed * sin
        val posZ = forward.toDouble() * speed * sin - side.toDouble() * speed * cos
        return doubleArrayOf(posX, posZ)
    }

    fun getBlockBlocks(entity: Entity): List<Vec3> {
        val vec3ds = ArrayList<Vec3>()
        val bb = entity.boundingBox
        val y = entity.y
        val minX = round(bb.minX, 0)
        val minZ = round(bb.minZ, 0)
        val maxX = round(bb.maxX, 0)
        val maxZ = round(bb.maxZ, 0)
        if (minX != maxX) {
            vec3ds.add(Vec3(minX, y, minZ))
            vec3ds.add(Vec3(maxX, y, minZ))
            if (minZ != maxZ) {
                vec3ds.add(Vec3(minX, y, maxZ))
                vec3ds.add(Vec3(maxX, y, maxZ))
                return vec3ds
            }
        } else if (minZ != maxZ) {
            vec3ds.add(Vec3(minX, y, minZ))
            vec3ds.add(Vec3(minX, y, maxZ))
            return vec3ds
        }
        vec3ds.add(entity.position())
        return vec3ds
    }

    fun areVec3dsAligned(vec3d1: Vec3, vec3d2: Vec3): Boolean {
        return areVec3dsAlignedRetarded(vec3d1, vec3d2)
    }

    fun areVec3dsAlignedRetarded(vec3d1: Vec3, vec3d2: Vec3): Boolean {
        val pos1 = BlockPos.containing(vec3d1)
        val pos2 = BlockPos.containing(vec3d2.x, vec3d1.y, vec3d2.z)
        return pos1 == pos2
    }

    fun calcAngle(from: Vec3, to: Vec3): FloatArray {
        val difX = to.x - from.x
        val difY = (to.y - from.y) * -1.0
        val difZ = to.z - from.z
        val dist = Math.sqrt(difX * difX + difZ * difZ)
        return floatArrayOf(
            Mth.wrapDegrees(Math.toDegrees(Math.atan2(difZ, difX)).toFloat() - 90.0f),
            Mth.wrapDegrees(Math.toDegrees(Math.atan2(difY, dist)).toFloat())
        )
    }
}
