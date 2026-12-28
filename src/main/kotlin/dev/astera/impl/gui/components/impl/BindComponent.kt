package dev.astera.impl.gui.components.impl

import dev.astera.api.core.BindMode
import dev.astera.api.core.Module
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.manager.ModuleManager
import dev.astera.impl.gui.components.Component
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.KeyEvent
import com.mojang.blaze3d.platform.InputConstants
import java.awt.Color

class BindComponent(
    val module: Module,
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
            formatBind()
        }

        RenderUtils.drawText(graphics, "Keybind", x + 4, y + (height / 2f) - 4f, dev.astera.impl.gui.UI_PANEL.fade(Color(200, 200, 200, 255).rgb), false)
        RenderUtils.drawText(graphics, bindName, x + width - RenderUtils.getTextWidth(bindName) - 4f, y + (height / 2f) - 4f, dev.astera.impl.gui.UI_PANEL.fade(-1), false)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (binding) {
            module.keyBind = ModuleManager.mouseButtonToBind(button)
            binding = false
            return true
        }

        if (isHovered(mouseX, mouseY)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                binding = !binding
                return true
            }
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                module.bindMode = if (module.bindMode == BindMode.TOGGLE) BindMode.HOLD else BindMode.TOGGLE
                return true
            }
        }
        return false
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (binding) {
            val keyCode = event.key()
            if (keyCode == InputConstants.KEY_ESCAPE || keyCode == InputConstants.KEY_DELETE || keyCode == InputConstants.KEY_BACKSPACE) {
                module.keyBind = 0
            } else {
                module.keyBind = keyCode
            }
            binding = false
            return true
        }
        return false
    }

    private fun formatBind(): String {
        val base = ModuleManager.formatBind(module.keyBind)
        return if (module.bindMode == BindMode.HOLD) "$base [H]" else base
    }
}
