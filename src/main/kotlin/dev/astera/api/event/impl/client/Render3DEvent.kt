package dev.astera.api.event.impl.client

import com.mojang.blaze3d.vertex.PoseStack
import dev.astera.api.event.Event
import org.joml.Matrix4f

class Render3DEvent(
    val matrix: PoseStack,
    val delta: Float,
    val projectionMatrix: Matrix4f
) : Event() {
    companion object {
        private val startTime = System.nanoTime()

        fun getTime(): Float {
            return (System.nanoTime() - startTime) / 1_000_000_000.0f
        }
    }
}
