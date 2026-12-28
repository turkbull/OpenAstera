package dev.astera.impl.elements

import dev.astera.AsteraClient
import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.StringConfigs
import dev.astera.api.core.HudElement
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.modules.core.FontFunction
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.resources.Identifier
import java.awt.Color

object WatermarkElement : HudElement("Watermark", "Displays client watermark", 2f, 2f, 80f, 10f) {
    private val watermarkText = StringConfigs("Text", "Custom text to display in the watermark", "OpenAstera")
    private val showLogo = BooleanConfigs("Logo", "Render a small OpenAstera logo instead of text", false)
    private val showVersion = BooleanConfigs("Version", "Show the client version in the watermark", true)
    private val versionColor = ColorConfigs("Version Color", "Color used for the watermark version text", Color(185, 185, 185, 255).rgb, true, false, false)
    private val logoTexture = Identifier.fromNamespaceAndPath("astera", "textures/icon.png")
    private const val logoSpacing = 3f

    init {
        enabled = true
        registerSettings(showLogo, showVersion, versionColor, watermarkText)
    }

    override fun refreshDimensions() {
        val clientName = watermarkText.getValue()
        val version = if (showVersion.getValue()) " ${AsteraClient.CLIENT_VER}" else ""
        val access = if (AsteraClient.CLIENT_ACCESS.isNotEmpty()) " ${AsteraClient.CLIENT_ACCESS}" else ""
        val textHeight = RenderUtils.getTextHeight()
        val logoWidth = if (showLogo.getValue()) textHeight + logoSpacing else 0f
        val mainWidth = logoWidth + RenderUtils.getTextWidthFloat(clientName) +
            (if (showVersion.getValue()) RenderUtils.getTextWidthFloat(version) else 0f) +
            RenderUtils.getTextWidthFloat(access)

        width = mainWidth
        height = textHeight
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        refreshDimensions()
        val baseX = getX()
        val baseY = getY()
        val textHeight = RenderUtils.getTextHeight()

        if (showLogo.getValue()) {
            val logoSize = 9.5f
            val logoOffset = (textHeight - logoSize) / 2f
            val renderedLogoY = baseY + logoOffset + getFontYOffset()
            
            RenderUtils.drawTexture(graphics, logoTexture, baseX.toInt(), renderedLogoY.toInt(), logoSize, logoSize)
        }

        val textX = baseX + if (showLogo.getValue()) textHeight + logoSpacing else 0f
        val textY = baseY
        val clientName = watermarkText.getValue()
        val version = " ${AsteraClient.CLIENT_VER}"
        val access = " ${AsteraClient.CLIENT_ACCESS}"
        var currentX = textX

        RenderUtils.drawGradientText(graphics, clientName, currentX, textY, textY.toInt())
        currentX += RenderUtils.getTextWidthFloat(clientName)
        if (showVersion.getValue()) {
            RenderUtils.drawText(graphics, version, currentX, textY, versionColor.getColor())
            currentX += RenderUtils.getTextWidthFloat(version)
        }
        if (AsteraClient.CLIENT_ACCESS.isNotEmpty()) {
            RenderUtils.drawGradientText(graphics, access, currentX, textY, textY.toInt() + currentX.toInt())
        }
    }

    private fun getFontYOffset(): Float {
        return if (FontFunction.enabled) FontFunction.currentAutoYOffset() else 0.0f
    }
}