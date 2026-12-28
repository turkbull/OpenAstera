package dev.astera.impl.gui.components.impl

import dev.astera.api.core.EnumConfigs
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.components.Component
import dev.astera.api.utils.render.AnimationUtils
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color

class EnumComponent(
    val setting: EnumConfigs<*>,
    x: Float,
    y: Float,
    width: Float,
    height: Float
) : Component(x, y, width, height) {

    private val switchAnim = AnimationUtils.Animation(1f, 1f, 0.2f)
    private var lastValue = setting.getValue().name

    override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        if (lastValue != setting.getValue().name) {
            switchAnim.value = 0f
            lastValue = setting.getValue().name
        }
        switchAnim.target = 1f
        switchAnim.update()

        RenderUtils.drawRect(graphics, x, y, width, height, dev.astera.impl.gui.UI_PANEL.getDetailBgColor(20, 20, 20, 180))

        if (mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height) {
            dev.astera.impl.gui.UI_PANEL.hoveredDescription = setting.description
        }
        RenderUtils.drawText(graphics, setting.name, x + 4, y + (height / 2f) - 4f, dev.astera.impl.gui.UI_PANEL.fade(Color(200, 200, 200, 255).rgb))

        val valueText = setting.getValue().name
        val opacity = (switchAnim.value * 255).toInt().coerceIn(0, 255)
        val textWidth = RenderUtils.getTextWidth(valueText)

        val xPos = x + width - textWidth - 4f - (5f * (1f - switchAnim.value))
        RenderUtils.drawText(graphics, valueText, xPos, y + (height / 2f) - 4f, dev.astera.impl.gui.UI_PANEL.fade(Color(255, 255, 255, opacity).rgb))
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (isHovered(mouseX, mouseY)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                setting.nextMode()
                return true
            }
        }
        return false
    }
}
