package dev.astera.impl.gui.components.impl

import dev.astera.api.core.StringConfigs
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.components.Component
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import com.mojang.blaze3d.platform.InputConstants
import java.awt.Color

class StringComponent(
    val setting: StringConfigs,
    x: Float,
    y: Float,
    width: Float,
    height: Float
) : Component(x, y, width, height) {

    private var typing = false
    private var inputBuffer = setting.getValue()

    override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        RenderUtils.drawRect(graphics, x, y, width, height, dev.astera.impl.gui.UI_PANEL.getDetailBgColor(20, 20, 20, 180))

        if (mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height) {
            dev.astera.impl.gui.UI_PANEL.hoveredDescription = setting.description
        }

        val valueText = if (typing) "$inputBuffer|" else setting.getValue()
        val availableValueWidth = (width - RenderUtils.getTextWidth(setting.name) - 12f).coerceAtLeast(20f)
        val displayValue = fitValue(valueText, availableValueWidth)

        RenderUtils.drawText(graphics, setting.name, x + 2f, y + (height / 2f) - 4f, dev.astera.impl.gui.UI_PANEL.fade(Color(200, 200, 200, 255).rgb))
        RenderUtils.drawText(
            graphics,
            displayValue,
            x + width - RenderUtils.getTextWidth(displayValue) - 4f,
            y + (height / 2f) - 4f,
            dev.astera.impl.gui.UI_PANEL.fade(if (typing) RenderUtils.getStaticMainColor() else -1)
        )
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (isHovered(mouseX, mouseY)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                typing = true
                inputBuffer = setting.getValue()
                return true
            }
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                setting.reset()
                typing = false
                inputBuffer = setting.getValue()
                return true
            }
        }

        if (typing) {
            commitInput()
            return true
        }

        return false
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (!typing) return false

        when (event.key()) {
            InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
                commitInput()
                return true
            }
            InputConstants.KEY_ESCAPE -> {
                typing = false
                inputBuffer = setting.getValue()
                return true
            }
            InputConstants.KEY_BACKSPACE -> {
                if (inputBuffer.isNotEmpty()) {
                    inputBuffer = inputBuffer.dropLast(1)
                }
                return true
            }
            InputConstants.KEY_DELETE -> {
                inputBuffer = ""
                return true
            }
        }

        return true
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (!typing) return false

        val ch = event.codepoint().toChar()
        if (!ch.isISOControl() && inputBuffer.length < 64) {
            inputBuffer += ch
        }
        return true
    }

    private fun commitInput() {
        val value = inputBuffer.trim().ifEmpty { setting.defaultValue }
        setting.setValue(value)
        inputBuffer = value
        typing = false
    }

    private fun fitValue(value: String, maxWidth: Float): String {
        if (RenderUtils.getTextWidth(value) <= maxWidth) return value

        var trimmed = value
        while (trimmed.isNotEmpty() && RenderUtils.getTextWidth("...$trimmed") > maxWidth) {
            trimmed = trimmed.drop(1)
        }
        return "...$trimmed"
    }
}
