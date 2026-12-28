package dev.astera.impl.gui.components.impl

import dev.astera.api.core.BindConfigs
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.components.Component
import dev.astera.impl.manager.ModuleManager
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.KeyEvent
import com.mojang.blaze3d.platform.InputConstants
import java.awt.Color

class SettingBindComponent(
    val setting: BindConfigs,
    x: Float,
    y: Float,
    width: Float,
    height: Float
) : Component(x, y, width, height) {

    private var binding = false

    override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        RenderUtils.drawRect(graphics, x, y, width, height, dev.astera.impl.gui.UI_PANEL.getDetailBgColor(20, 20, 20, 180))

        val bindName = if (binding) {
            "Press a key..."
        } else {
            ModuleManager.formatBind(setting.getValue())
        }

        RenderUtils.drawText(graphics, setting.name, x + 4, y + (height / 2f) - 4f, dev.astera.impl.gui.UI_PANEL.fade(Color(200, 200, 200, 255).rgb), false)
        RenderUtils.drawText(graphics, bindName, x + width - RenderUtils.getTextWidth(bindName) - 4f, y + (height / 2f) - 4f, dev.astera.impl.gui.UI_PANEL.fade(-1), false)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (binding) {
            setting.setValue(ModuleManager.mouseButtonToBind(button))
            binding = false
            return true
        }

        if (isHovered(mouseX, mouseY)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                binding = !binding
                return true
            }
        }
        return false
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (binding) {
            val keyCode = event.key()
            if (keyCode == InputConstants.KEY_ESCAPE || keyCode == InputConstants.KEY_DELETE || keyCode == InputConstants.KEY_BACKSPACE) {
                setting.setValue(0)
            } else {
                setting.setValue(keyCode)
            }
            binding = false
            return true
        }
        return false
    }
}
