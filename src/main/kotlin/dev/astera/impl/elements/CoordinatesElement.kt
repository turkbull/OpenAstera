package dev.astera.impl.elements

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.HudElement
import dev.astera.api.utils.render.RenderUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.level.Level

object CoordinatesElement : HudElement("Coordinates", "Display coordinates", 150f, 20f, 60f, 10f) {
    private val nether = BooleanConfigs("Nether", "Show linked nether or overworld coordinates", false)

    init {
        registerSettings(nether)
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        val mc = RenderUtils.mc
        val player = mc.player ?: return

        var text = "X: ${player.blockX} Y: ${player.blockY} Z: ${player.blockZ}"
        if (nether.getValue()) {
            val inNether = mc.level?.dimension() == Level.NETHER
            val linkedX = if (inNether) player.blockX * 8 else player.blockX / 8
            val linkedZ = if (inNether) player.blockZ * 8 else player.blockZ / 8
            text += " [$linkedX, $linkedZ]"
        }

        width = RenderUtils.getTextWidth(text).toFloat()
        height = RenderUtils.getTextHeight()

        RenderUtils.drawGradientText(graphics, text, getX(), getY(), getY().toInt())
    }
}
