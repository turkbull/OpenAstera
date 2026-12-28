package dev.astera.api.utils.render

import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
import org.joml.Matrix3x2f
import org.joml.Matrix3x2fc
import kotlin.math.ceil
import kotlin.math.floor

class GuiGradientRenderState(
    pose: Matrix3x2fc,
    private val left: Float,
    private val top: Float,
    private val right: Float,
    private val bottom: Float,
    private val topLeftColor: Int,
    private val topRightColor: Int,
    private val bottomRightColor: Int,
    private val bottomLeftColor: Int,
    private val scissor: ScreenRectangle?
) : GuiElementRenderState {
    private val pose = Matrix3x2f(pose)
    private val bounds = ScreenRectangle(
        floor(left).toInt(), floor(top).toInt(),
        ceil(right).toInt() - floor(left).toInt(),
        ceil(bottom).toInt() - floor(top).toInt()
    ).transformMaxBounds(this.pose).let { transformed ->
        if (scissor == null) transformed else transformed.intersection(scissor)
    }

    override fun buildVertices(consumer: VertexConsumer) {
        consumer.addVertexWith2DPose(pose, left, bottom).setColor(bottomLeftColor)
        consumer.addVertexWith2DPose(pose, right, bottom).setColor(bottomRightColor)
        consumer.addVertexWith2DPose(pose, right, top).setColor(topRightColor)
        consumer.addVertexWith2DPose(pose, left, top).setColor(topLeftColor)
    }

    override fun pipeline() = GuiPipeline.DEFAULT
    override fun textureSetup() = TextureSetup.noTexture()
    override fun scissorArea() = scissor
    override fun bounds(): ScreenRectangle? = bounds
}
