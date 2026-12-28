package dev.astera.impl.elements

import dev.astera.AsteraClient
import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.HudElement
import dev.astera.api.core.StringConfigs
import dev.astera.api.utils.render.RenderUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color
import java.time.LocalTime

object WelcomerElement : HudElement("Welcomer", "Displays a welcome greeting message", 2f, 15f, 100f, 10f) {

    enum class WelcomerMode {
        STANDARD,
        TIME_BASED,
        SIMPLE,
        OPENASTERA,
        CUSTOM
    }

    private val mode = EnumConfigs("Mode", "Welcomer text style mode", WelcomerMode.STANDARD)
    private val customText = StringConfigs("Custom Text", "Custom template (%player%, %client%, %time%, %ver%)", "Welcome %player% to %client%!") {
        mode.getValue() == WelcomerMode.CUSTOM
    }
    private val dynamicColor = BooleanConfigs("Dynamic Color", "Use client gradient color for greeting text", true)
    private val textColor = ColorConfigs("Text Color", "Color used for greeting text when dynamic color is disabled", Color(255, 255, 255, 255).rgb, true, false, false) {
        !dynamicColor.getValue()
    }
    private val nameColor = ColorConfigs("Name Color", "Color used for player's nickname text", Color(185, 185, 185, 255).rgb, true, false, false)

    init {
        enabled = true
        registerSettings(mode, customText, dynamicColor, textColor, nameColor)
    }

    private fun getRawUsername(): String {
        return mc.player?.name?.string ?: mc.user.name
    }

    private fun getProtectedUsername(): String = getRawUsername()

    private fun getTimeGreeting(): String {
        val hour = LocalTime.now().hour
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            in 18..22 -> "Good evening"
            else -> "Good night"
        }
    }

    data class WelcomerSegments(
        val prefix: String,
        val name: String,
        val suffix: String
    ) {
        val fullText: String get() = prefix + name + suffix
    }

    fun getWelcomerSegments(): WelcomerSegments {
        val name = getProtectedUsername()
        val client = AsteraClient.CLIENT_NAME
        val ver = AsteraClient.CLIENT_VER

        return when (mode.getValue()) {
            WelcomerMode.STANDARD -> WelcomerSegments("Welcome to $client, ", name, "!")
            WelcomerMode.TIME_BASED -> WelcomerSegments("${getTimeGreeting()}, ", name, "!")
            WelcomerMode.SIMPLE -> WelcomerSegments("Welcome ", name, "")
            WelcomerMode.OPENASTERA -> WelcomerSegments("Welcome to $client v$ver, ", name, "!")
            WelcomerMode.CUSTOM -> {
                val rawCustom = customText.getValue()
                if (rawCustom.contains("%player%")) {
                    val parts = rawCustom.split("%player%", limit = 2)
                    val prefix = formatPlaceholders(parts[0], client, ver)
                    val suffix = formatPlaceholders(parts.getOrElse(1) { "" }, client, ver)
                    WelcomerSegments(prefix, name, suffix)
                } else {
                    WelcomerSegments(formatPlaceholders(rawCustom, client, ver), "", "")
                }
            }
        }
    }

    private fun formatPlaceholders(text: String, client: String, ver: String): String {
        return text
            .replace("%client%", client)
            .replace("%time%", getTimeGreeting())
            .replace("%ver%", ver)
    }

    override fun refreshDimensions() {
        val segments = getWelcomerSegments()
        width = RenderUtils.getTextWidthFloat(segments.fullText)
        height = RenderUtils.getTextHeight()
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        refreshDimensions()
        val segments = getWelcomerSegments()
        val baseX = getX()
        val baseY = getY()
        var currentX = baseX

        if (segments.prefix.isNotEmpty()) {
            if (dynamicColor.getValue()) {
                RenderUtils.drawGradientText(graphics, segments.prefix, currentX, baseY, currentX.toInt())
            } else {
                RenderUtils.drawText(graphics, segments.prefix, currentX, baseY, textColor.getColor())
            }
            currentX += RenderUtils.getTextWidthFloat(segments.prefix)
        }

        if (segments.name.isNotEmpty()) {
            RenderUtils.drawText(graphics, segments.name, currentX, baseY, nameColor.getColor())
            currentX += RenderUtils.getTextWidthFloat(segments.name)
        }

        if (segments.suffix.isNotEmpty()) {
            if (dynamicColor.getValue()) {
                RenderUtils.drawGradientText(graphics, segments.suffix, currentX, baseY, currentX.toInt())
            } else {
                RenderUtils.drawText(graphics, segments.suffix, currentX, baseY, textColor.getColor())
            }
        }
    }
}
