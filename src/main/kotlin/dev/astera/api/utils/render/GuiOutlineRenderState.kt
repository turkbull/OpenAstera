package dev.astera.api.utils.render

import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
import org.joml.Matrix3x2f
import org.joml.Matrix3x2fc

class GuiOutlineRenderState(
    pose: Matrix3x2fc,
    private val x0: Int,
    private val y0: Int,
    private val x1: Int,
    private val y1: Int,
    private val thickness: Int,
    private val color: Int
) : GuiElementRenderState {
    private val pose = Matrix3x2f(pose)
    private val bounds = ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformMaxBounds(this.pose)

    override fun buildVertices(consumer: VertexConsumer) {
        val innerX0 = x0 + thickness
        val innerY0 = y0 + thickness
        val innerX1 = x1 - thickness
        val innerY1 = y1 - thickness

        addQuad(consumer, x0, y0, x1, innerY0)
        addQuad(consumer, x0, innerY1, x1, y1)
        addQuad(consumer, x0, innerY0, innerX0, innerY1)
        addQuad(consumer, innerX1, innerY0, x1, innerY1)
    }

    override fun pipeline(): GuiPipeline = GuiPipeline.DEFAULT

    override fun textureSetup(): TextureSetup = TextureSetup.noTexture()

    override fun scissorArea(): ScreenRectangle? = null

    override fun bounds(): ScreenRectangle = bounds

    private fun addQuad(consumer: VertexConsumer, left: Int, top: Int, right: Int, bottom: Int) {
        if (left >= right || top >= bottom) return

        consumer.addVertexWith2DPose(pose, left.toFloat(), top.toFloat()).setColor(color)
        consumer.addVertexWith2DPose(pose, left.toFloat(), bottom.toFloat()).setColor(color)
        consumer.addVertexWith2DPose(pose, right.toFloat(), bottom.toFloat()).setColor(color)
        consumer.addVertexWith2DPose(pose, right.toFloat(), top.toFloat()).setColor(color)
    }
}

