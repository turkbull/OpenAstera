package dev.astera.impl.modules.visual

import dev.astera.api.core.Category
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.Render3DEvent
import dev.astera.api.utils.render.WorldRenderUtils
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import java.awt.Color

object BlockHighlightFunction : Module(
    "BlockHighlight",
    "Highlights the block you are looking at.",
    Category.VISUAL
) {
    enum class Mode { Fill, Outline, Both }
    enum class AnimationMode { NONE, SLIDE, FADE }

    private val mode = EnumConfigs("Mode", "Highlight mode", Mode.Both)
    private val animation = EnumConfigs("Animation", "Animation style", AnimationMode.SLIDE)
    private val color = ColorConfigs("Color", "Highlight color", Color(0, 255, 255, 100).rgb)
    private val speed = NumberConfigs("Speed", "Animation speed", 0.2, 0.01, 1.0, 2)
    private val lineWidth = NumberConfigs("LineWidth", "Outline thickness", 1.5, 0.1, 5.0, 1)

    private var currentBox: AABB? = null
    private var lastBox: AABB? = null
    private var startTime = 0L

    init {
        registerSettings(mode, animation, color, speed, lineWidth)
    }

    @EventHandler
    fun onRender3D(event: Render3DEvent) {
        val hit = mc.hitResult
        if (hit !is BlockHitResult || hit.type != HitResult.Type.BLOCK) {
            lastBox = currentBox
            currentBox = null
            return
        }

        val targetBox = AABB(hit.blockPos)
        if (currentBox != targetBox) {
            lastBox = currentBox
            currentBox = targetBox
            startTime = System.currentTimeMillis()
        }

        val activeBox = currentBox ?: return
        val duration = 40.0 / speed.getValue().coerceAtLeast(0.01)
        val progress = ((System.currentTimeMillis() - startTime) / duration).coerceIn(0.0, 1.0).toFloat()
        val baseColor = Color(color.getColor(), true)

        when (animation.getValue()) {
            AnimationMode.SLIDE -> {
                val from = lastBox
                val box = if (from != null) interpolate(from, activeBox, progress) else activeBox
                drawBox(event, box, baseColor)
            }
            AnimationMode.FADE -> {
                lastBox?.takeIf { progress < 1f }?.let { previous ->
                    drawBox(event, previous, withOpacity(baseColor, 1f - progress))
                }
                drawBox(event, activeBox, withOpacity(baseColor, progress))
            }
            AnimationMode.NONE -> drawBox(event, activeBox, baseColor)
        }
    }

    private fun drawBox(event: Render3DEvent, box: AABB, color: Color) {
        when (mode.getValue()) {
            Mode.Fill -> WorldRenderUtils.drawBoxFilled(event.matrix, box, color)
            Mode.Outline -> WorldRenderUtils.drawBox(event.matrix, box, color, lineWidth.getValue())
            Mode.Both -> {
                WorldRenderUtils.drawBoxFilled(event.matrix, box, color)
                WorldRenderUtils.drawBox(event.matrix, box, color, lineWidth.getValue())
            }
        }
    }

    private fun withOpacity(color: Color, opacity: Float): Color {
        return Color(color.red, color.green, color.blue, (color.alpha * opacity).toInt())
    }

    private fun interpolate(current: AABB, target: AABB, factor: Float): AABB {
        return AABB(
            lerp(current.minX, target.minX, factor),
            lerp(current.minY, target.minY, factor),
            lerp(current.minZ, target.minZ, factor),
            lerp(current.maxX, target.maxX, factor),
            lerp(current.maxY, target.maxY, factor),
            lerp(current.maxZ, target.maxZ, factor)
        )
    }

    private fun lerp(start: Double, end: Double, factor: Float): Double {
        return start + (end - start) * factor
    }
}
