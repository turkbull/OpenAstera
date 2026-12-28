package dev.astera.api.utils.render

import kotlin.math.abs
import kotlin.math.pow

object AnimationUtils {

    fun linear(t: Float): Float = t
    fun easeInQuad(t: Float): Float = t * t
    fun easeOutQuad(t: Float): Float = 1 - (1 - t) * (1 - t)
    fun easeInOutQuad(t: Float): Float = if (t < 0.5f) 2 * t * t else 1 - (-2 * t + 2).pow(2) / 2
    
    private fun frameRate(): Float = RenderUtils.mc.fps.takeIf { it > 0 }?.toFloat() ?: 60f

    fun frameFactor(speed: Float): Float {
        return (speed * 60f / frameRate()).coerceIn(0f, 1f)
    }

    fun animate(current: Float, target: Float, speed: Float, threshold: Float = 0.01f): Float {
        val diff = target - current
        if (abs(diff) <= threshold) return target
        return current + diff * frameFactor(speed)
    }

    fun animate(current: Double, target: Double, speed: Float, threshold: Double = 0.01): Double {
        val diff = target - current
        if (abs(diff) <= threshold) return target
        return current + diff * frameFactor(speed)
    }

    class ScrollAnimation(initial: Float = 0f) {
        var value = initial
        var velocity = 0f

        fun impulse(amount: Float) {
            velocity += amount
        }

        fun update(min: Float, max: Float, damping: Float = 0.85f) {
            value += velocity
            velocity *= damping.pow(60f / frameRate())

            if (value < min) {
                value = min
                velocity = 0f
            }

            if (value > max) {
                value = max
                velocity = 0f
            }
        }
    }

    class Animation(var value: Float, var target: Float, var speed: Float) {
        fun update() {
            value = animate(value, target, speed)
        }
        
        fun set(target: Float) {
            this.target = target
        }
    }
}
