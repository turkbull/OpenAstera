package dev.astera.impl.elements

import dev.astera.api.core.AlignmentX
import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.HudElement
import dev.astera.api.utils.render.ProjectionUtils
import dev.astera.api.utils.render.RenderUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.phys.Vec3
import java.awt.Color
import java.text.DecimalFormat

object MetricsElement : HudElement("Metrics", "Displays various metrics", 80f, 10f, 90f, 40f) {
    private val showPing = BooleanConfigs("Ping", "Show current ping", true)
    private val showFps = BooleanConfigs("FPS", "Show current FPS", true)
    private val showSpeed = BooleanConfigs("ShowSpeed", "Show current movement speed", true)
    private val showDurability = BooleanConfigs("Durability", "Show main hand durability", true)
    private val speedMode = EnumConfigs("Speed", "Speed display mode", SpeedMode.METERS) { showSpeed.getValue() }
    private val dynamicInfoColor = BooleanConfigs("Dynamic Info Color", "Use the dynamic HUD color for metric values", false)
    private val infoColor = ColorConfigs("Info Color", "Color used for metric values", Color(185, 185, 185, 255).rgb, true, false, false) {
        !dynamicInfoColor.getValue()
    }
    private val decimalFormat = DecimalFormat("0.00")

    init {
        registerSettings(showPing, showFps, showSpeed, showDurability, speedMode, dynamicInfoColor, infoColor)
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        val player = mc.player ?: return

        val entries = mutableListOf<MetricEntry>()

        if (showPing.getValue()) {
            entries.add(MetricEntry("Ping ", "${ProjectionUtils.getLatency(player)}ms"))
        }

        if (showFps.getValue()) {
            entries.add(MetricEntry("FPS ", mc.fps.toString()))
        }

        if (showSpeed.getValue()) {
            val unit = if (speedMode.getValue() == SpeedMode.METERS) "m/s" else "km/h"
            entries.add(MetricEntry("Speed ", "${decimalFormat.format(getSpeed(player.deltaMovement))}$unit"))
        }

        if (showDurability.getValue() && player.mainHandItem.isDamageableItem) {
            val durability = player.mainHandItem.maxDamage - player.mainHandItem.damageValue
            entries.add(MetricEntry("Durability ", durability.toString()))
        }

        if (entries.isEmpty()) {
            width = 0f
            height = 0f
            return
        }

        var maxWidth = 0f
        val lineHeight = RenderUtils.getTextHeight()
        entries.forEach { entry ->
            maxWidth = maxOf(maxWidth, RenderUtils.getTextWidthFloat(entry.text))
        }

        width = maxWidth
        height = entries.size * lineHeight

        val baseX = getX()
        var currentY = getY()
        entries.forEach { entry ->
            val textWidth = RenderUtils.getTextWidthFloat(entry.text)
            val renderX = when (alignmentX) {
                AlignmentX.LEFT -> baseX
                AlignmentX.CENTER -> baseX + (width - textWidth) / 2f
                AlignmentX.RIGHT -> baseX + width - textWidth
            }

            drawMetricEntry(graphics, entry, renderX, currentY)
            currentY += lineHeight
        }
    }

    private fun drawMetricEntry(graphics: GuiGraphicsExtractor, entry: MetricEntry, x: Float, y: Float) {
        RenderUtils.drawGradientText(graphics, entry.label, x, y, y.toInt())

        val infoX = x + RenderUtils.getTextWidthFloat(entry.label)
        val color = if (dynamicInfoColor.getValue()) {
            RenderUtils.getMainColor(y.toInt() + infoX.toInt())
        } else {
            infoColor.getColor()
        }
        RenderUtils.drawText(graphics, entry.info, infoX, y, color)
    }

    private fun getSpeed(velocity: Vec3): Double {
        val horizontal = kotlin.math.sqrt((velocity.x * velocity.x) + (velocity.z * velocity.z)) * 20.0
        return if (speedMode.getValue() == SpeedMode.METERS) horizontal else horizontal * 3.6
    }

    private data class MetricEntry(
        val label: String,
        val info: String
    ) {
        val text: String = label + info
    }

    enum class SpeedMode {
        KILOMETERS,
        METERS
    }
}
