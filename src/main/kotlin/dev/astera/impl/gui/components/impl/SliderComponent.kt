package dev.astera.impl.gui.components.impl

import dev.astera.api.core.NumberConfigs
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.components.Component
import dev.astera.api.utils.render.AnimationUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import com.mojang.blaze3d.platform.InputConstants
import java.awt.Color
import java.util.Locale

class SliderComponent(
    val setting: NumberConfigs,
    x: Float,
    y: Float,
    width: Float,
    height: Float
) : Component(x, y, width, height) {

    private var dragging = false
    private var typing = false
    private var inputBuffer = ""
    private val sliderAnimation = AnimationUtils.Animation(0f, 0f, 0.2f)

    override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        if (dragging && !typing) {
            val diff = (mouseX.toFloat() - x).coerceIn(2f, width - 2f)
            val percent = (diff - 2f) / (width - 4f)
            val value = setting.min + (setting.max - setting.min) * percent.toDouble()
            setting.setValue(value)
        }

        val percent = ((setting.getValue() - setting.min) / (setting.max - setting.min)).toFloat()
        sliderAnimation.target = percent
        sliderAnimation.update()

        RenderUtils.drawRect(graphics, x, y, width, height, dev.astera.impl.gui.UI_PANEL.getDetailBgColor(20, 20, 20, 180))
        
        if (mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height) {
            dev.astera.impl.gui.UI_PANEL.hoveredDescription = setting.description
        }

        val lineY = y + height - 2f
        val lineAlpha = (255 * dev.astera.impl.gui.UI_PANEL.getBgAlphaFactor()).toInt().coerceIn(40, 255)
        RenderUtils.drawRect(graphics, x + 2, lineY, width - 4, 1.5f, dev.astera.impl.gui.UI_PANEL.fade(Color(40, 40, 40, lineAlpha).rgb))

        if (dev.astera.impl.modules.core.ClickGuiFunction.gradient.getValue()) {
            RenderUtils.drawWaveGradientRect(graphics, x + 2, lineY, (width - 4) * sliderAnimation.value, 1.5f, dev.astera.impl.gui.UI_PANEL.fade(RenderUtils.getStaticMainColor()))
        } else {
            RenderUtils.drawRect(graphics, x + 2, lineY, (width - 4) * sliderAnimation.value, 1.5f, dev.astera.impl.gui.UI_PANEL.fade(RenderUtils.getStaticMainColor()))
        }

        RenderUtils.drawRect(graphics, x + 2 + (width - 4) * sliderAnimation.value - 1f, lineY - 1.5f, 2f, 4f, dev.astera.impl.gui.UI_PANEL.fade(-1))

        val displayValue = if (typing) inputBuffer.ifEmpty { "-" } else formatValue(setting.getValue())
        RenderUtils.drawText(graphics, setting.name, x + 2, y + 2, dev.astera.impl.gui.UI_PANEL.fade(Color(200, 200, 200, 255).rgb))
        RenderUtils.drawText(graphics, displayValue, x + width - RenderUtils.getTextWidth(displayValue) - 2f, y + 2, dev.astera.impl.gui.UI_PANEL.fade(-1))
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (typing) {
            if (isHovered(mouseX, mouseY) && button == InputConstants.MOUSE_BUTTON_RIGHT) {
                inputBuffer = ""
                return true
            }

            typing = false
            if (isHovered(mouseX, mouseY) && button == InputConstants.MOUSE_BUTTON_LEFT) {
                dragging = true
                return true
            }
        } else if (isHovered(mouseX, mouseY)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                dragging = true
                return true
            }
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                typing = true
                dragging = false
                inputBuffer = ""
                return true
            }
        }
        return false
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        dragging = false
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
                inputBuffer = ""
                return true
            }
            InputConstants.KEY_BACKSPACE -> {
                if (inputBuffer.isNotEmpty()) {
                    inputBuffer = inputBuffer.dropLast(1)
                }
                return true
            }
        }

        return true
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (!typing) return false

        val ch = event.codepoint().toChar()
        if (ch.isDigit() || ch == '-' || ch == '.') {
            if (ch == '-' && inputBuffer.isNotEmpty()) return true
            if (ch == '.' && (setting.precision == 0 || inputBuffer.contains('.'))) return true
            if (inputBuffer.length < 16) {
                inputBuffer += ch
            }
        }
        return true
    }

    private fun commitInput() {
        val value = inputBuffer.toDoubleOrNull()
        if (value != null) {
            setting.setValue(value.coerceIn(setting.min, setting.max))
        }
        typing = false
        inputBuffer = ""
    }

    private fun formatValue(value: Double): String {
        return if (setting.precision == 0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.${setting.precision}f", value)
        }
    }
}
