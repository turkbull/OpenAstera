package dev.astera.impl.elements

import dev.astera.api.core.HudElement
import dev.astera.api.utils.render.RenderUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object TimeElement : HudElement("Time", "Display current time", 100f, 30f, 80f, 10f) {
    private val formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    private val color = Color(0xAA, 0xAA, 0xAA)

    override fun refreshDimensions() {
        val text = LocalDateTime.now().format(formatter)
        width = RenderUtils.getTextWidth(text).toFloat()
        height = RenderUtils.getTextHeight()
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        val text = LocalDateTime.now().format(formatter)
        refreshDimensions()
        RenderUtils.drawText(graphics, text, getX(), getY(), color.rgb)
    }
}
