package dev.astera.impl.manager

import dev.astera.api.core.HudElement
import dev.astera.impl.elements.ArmorHudElement
import dev.astera.impl.elements.ArrayListElement
import dev.astera.impl.elements.CoordinatesElement
import dev.astera.impl.elements.ItemCounterElement
import dev.astera.impl.elements.MetricsElement
import dev.astera.impl.elements.TimeElement
import dev.astera.impl.elements.TotemCounterElement
import dev.astera.impl.elements.WatermarkElement
import dev.astera.impl.elements.WelcomerElement
import dev.astera.impl.modules.core.HudEditorFunction
import net.minecraft.client.gui.GuiGraphicsExtractor

object HudManager {
    val elements = mutableListOf<HudElement>()

    init {
        elements.add(WatermarkElement)
        elements.add(WelcomerElement)
        elements.add(ArrayListElement)
        elements.add(CoordinatesElement)
        elements.add(ArmorHudElement)
        elements.add(MetricsElement)
        elements.add(TimeElement)
        elements.add(TotemCounterElement)
        elements.add(ItemCounterElement)
    }

    fun render(graphics: GuiGraphicsExtractor) {
        HudEditorFunction.updateParallax()
        val offsetX = HudEditorFunction.getParallaxX()
        val offsetY = HudEditorFunction.getParallaxY()
        val pose = graphics.pose()
        pose.pushMatrix()
        pose.translate(offsetX, offsetY)
        elements.filter { it.enabled }.forEach { it.draw(graphics) }
        pose.popMatrix()
    }

    fun getElementByName(name: String): HudElement? {
        return elements.find { it.name.equals(name, ignoreCase = true) }
    }
}
