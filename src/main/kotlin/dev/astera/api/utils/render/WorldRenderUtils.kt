package dev.astera.api.utils.render

import com.mojang.blaze3d.vertex.PoseStack
import dev.astera.impl.modules.core.ColorsFunction
import net.minecraft.client.Minecraft
import net.minecraft.world.phys.AABB
import org.joml.Matrix4f
import org.joml.Vector3f
import java.awt.Color

object WorldRenderUtils {
    private val mc = Minecraft.getInstance()

    fun drawBoxFilled(stack: PoseStack, box: AABB, color: Color) {
        val (bottomColor, topColor) = stepColors(box, color)
        drawBoxFilled(stack, box, bottomColor, topColor)
    }

    fun drawBoxFilled(stack: PoseStack, box: AABB, bottomColor: Color, topColor: Color) {
        val camera = mc.entityRenderDispatcher.camera?.position() ?: return
        val minX = (box.minX - camera.x()).toFloat()
        val minY = (box.minY - camera.y()).toFloat()
        val minZ = (box.minZ - camera.z()).toFloat()
        val maxX = (box.maxX - camera.x()).toFloat()
        val maxY = (box.maxY - camera.y()).toFloat()
        val maxZ = (box.maxZ - camera.z()).toFloat()

        val builder = AsteraImmediateRenderer.beginPosColorQuads(Pipelines.GLOBAL_QUADS_PIPELINE)
        val pose = stack.last().pose()
        val bottomArgb = bottomColor.rgb
        val topArgb = topColor.rgb

        // Bottom and top faces
        quad(builder, pose, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, bottomArgb)
        quad(builder, pose, minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, topArgb)
        // Side faces
        quadGradient(builder, pose, minX, minY, minZ, bottomArgb, minX, maxY, minZ, topArgb, maxX, maxY, minZ, topArgb, maxX, minY, minZ, bottomArgb)
        quadGradient(builder, pose, minX, minY, maxZ, bottomArgb, maxX, minY, maxZ, bottomArgb, maxX, maxY, maxZ, topArgb, minX, maxY, maxZ, topArgb)
        quadGradient(builder, pose, minX, minY, minZ, bottomArgb, minX, minY, maxZ, bottomArgb, minX, maxY, maxZ, topArgb, minX, maxY, minZ, topArgb)
        quadGradient(builder, pose, maxX, minY, minZ, bottomArgb, maxX, maxY, minZ, topArgb, maxX, maxY, maxZ, topArgb, maxX, minY, maxZ, bottomArgb)
        builder.end()
    }

    fun drawBox(stack: PoseStack, box: AABB, color: Color, lineWidth: Double) {
        val (bottomColor, topColor) = stepColors(box, color)
        drawBox(stack, box, bottomColor, topColor, lineWidth)
    }

    fun drawBox(stack: PoseStack, box: AABB, bottomColor: Color, topColor: Color, lineWidth: Double) {
        if (box.minX == box.maxX && box.minY == box.maxY && box.minZ == box.maxZ) return

        val camera = mc.entityRenderDispatcher.camera?.position() ?: return
        val minX = (box.minX - camera.x()).toFloat()
        val minY = (box.minY - camera.y()).toFloat()
        val minZ = (box.minZ - camera.z()).toFloat()
        val maxX = (box.maxX - camera.x()).toFloat()
        val maxY = (box.maxY - camera.y()).toFloat()
        val maxZ = (box.maxZ - camera.z()).toFloat()

        val pose = stack.last()
        val builder = AsteraImmediateRenderer.beginLines(Pipelines.GLOBAL_LINES_PIPELINE)

        // Bottom edges
        addLine(builder, pose, minX, minY, minZ, maxX, minY, minZ, bottomColor, lineWidth)
        addLine(builder, pose, maxX, minY, minZ, maxX, minY, maxZ, bottomColor, lineWidth)
        addLine(builder, pose, maxX, minY, maxZ, minX, minY, maxZ, bottomColor, lineWidth)
        addLine(builder, pose, minX, minY, maxZ, minX, minY, minZ, bottomColor, lineWidth)
        // Top edges
        addLine(builder, pose, minX, maxY, minZ, maxX, maxY, minZ, topColor, lineWidth)
        addLine(builder, pose, maxX, maxY, minZ, maxX, maxY, maxZ, topColor, lineWidth)
        addLine(builder, pose, maxX, maxY, maxZ, minX, maxY, maxZ, topColor, lineWidth)
        addLine(builder, pose, minX, maxY, maxZ, minX, maxY, minZ, topColor, lineWidth)
        // Vertical edges
        addLineGradient(builder, pose, minX, minY, minZ, minX, maxY, minZ, bottomColor, topColor, lineWidth)
        addLineGradient(builder, pose, maxX, minY, minZ, maxX, maxY, minZ, bottomColor, topColor, lineWidth)
        addLineGradient(builder, pose, maxX, minY, maxZ, maxX, maxY, maxZ, bottomColor, topColor, lineWidth)
        addLineGradient(builder, pose, minX, minY, maxZ, minX, maxY, maxZ, bottomColor, topColor, lineWidth)
        builder.end()
    }

    private fun stepColors(box: AABB, color: Color): Pair<Color, Color> {
        if (!ColorsFunction.isStep()) return color to color

        val alpha = color.alpha
        val baseOffset = (box.minY * 100.0).toFloat()
        val bottom = Color(ColorsFunction.getColor(baseOffset, alpha), true)
        val top = Color(ColorsFunction.getColor(baseOffset + 150f, alpha), true)
        return bottom to top
    }

    private fun addLineGradient(
        builder: AsteraImmediateRenderer.Lines,
        poseEntry: PoseStack.Pose,
        x1: Float,
        y1: Float,
        z1: Float,
        x2: Float,
        y2: Float,
        z2: Float,
        c1: Color,
        c2: Color,
        lineWidth: Double
    ) {
        val normal = lineNormal(x1, y1, z1, x2, y2, z2) ?: return
        val width = lineWidth.toFloat()
        builder.vertex(poseEntry.pose(), poseEntry, x1, y1, z1, c1.rgb, normal.x, normal.y, normal.z, width)
        builder.vertex(poseEntry.pose(), poseEntry, x2, y2, z2, c2.rgb, normal.x, normal.y, normal.z, width)
    }

    private fun addLine(
        builder: AsteraImmediateRenderer.Lines,
        poseEntry: PoseStack.Pose,
        x1: Float,
        y1: Float,
        z1: Float,
        x2: Float,
        y2: Float,
        z2: Float,
        color: Color,
        lineWidth: Double
    ) {
        val normal = lineNormal(x1, y1, z1, x2, y2, z2) ?: return
        val width = lineWidth.toFloat()
        builder.vertex(poseEntry.pose(), poseEntry, x1, y1, z1, color.rgb, normal.x, normal.y, normal.z, width)
        builder.vertex(poseEntry.pose(), poseEntry, x2, y2, z2, color.rgb, normal.x, normal.y, normal.z, width)
    }

    private fun lineNormal(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Vector3f? {
        val normal = Vector3f(x2 - x1, y2 - y1, z2 - z1)
        if (normal.lengthSquared() <= 0.0f) return null
        normal.normalize()
        return normal
    }

    private fun quad(
        builder: AsteraImmediateRenderer.PosColorQuads,
        pose: Matrix4f,
        x1: Float,
        y1: Float,
        z1: Float,
        x2: Float,
        y2: Float,
        z2: Float,
        x3: Float,
        y3: Float,
        z3: Float,
        x4: Float,
        y4: Float,
        z4: Float,
        color: Int
    ) {
        builder.vertex(pose, x1, y1, z1, color)
        builder.vertex(pose, x2, y2, z2, color)
        builder.vertex(pose, x3, y3, z3, color)
        builder.vertex(pose, x4, y4, z4, color)
    }

    private fun quadGradient(
        builder: AsteraImmediateRenderer.PosColorQuads,
        pose: Matrix4f,
        x1: Float,
        y1: Float,
        z1: Float,
        c1: Int,
        x2: Float,
        y2: Float,
        z2: Float,
        c2: Int,
        x3: Float,
        y3: Float,
        z3: Float,
        c3: Int,
        x4: Float,
        y4: Float,
        z4: Float,
        c4: Int
    ) {
        builder.vertex(pose, x1, y1, z1, c1)
        builder.vertex(pose, x2, y2, z2, c2)
        builder.vertex(pose, x3, y3, z3, c3)
        builder.vertex(pose, x4, y4, z4, c4)
    }
}
