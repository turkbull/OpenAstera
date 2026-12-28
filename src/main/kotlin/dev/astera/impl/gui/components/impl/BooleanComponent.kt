package dev.astera.impl.gui.components.impl

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.UI_PANEL
import dev.astera.impl.gui.components.Component
import dev.astera.api.utils.render.AnimationUtils
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color

class BooleanComponent(
    val setting: BooleanConfigs,
    x: Float,
    y: Float,
    width: Float,
    height: Float
) : Component(x, y, width, height) {

    private val checkAnimation = AnimationUtils.Animation(if (setting.getValue()) 1f else 0f, if (setting.getValue()) 1f else 0f, 0.22f)
    private val hoverAnimation = AnimationUtils.Animation(0f, 0f, 0.2f)

    override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        val hovered = isHovered(mouseX.toDouble(), mouseY.toDouble())
        checkAnimation.target = if (setting.getValue()) 1f else 0f
        checkAnimation.update()

        hoverAnimation.target = if (hovered) 1f else 0f
        hoverAnimation.update()

        // Subtle row hover highlight
        val hoverBonus = (14 * hoverAnimation.value).toInt()
        val rowColor = UI_PANEL.getDetailBgColor(20 + hoverBonus, 20 + hoverBonus, 22 + hoverBonus, 180)
        RenderUtils.drawRect(graphics, x, y, width, height, rowColor)

        if (hovered) {
            UI_PANEL.hoveredDescription = setting.description
        }

        // Setting label text with clean active/hover interpolation
        val anim = checkAnimation.value
        val labelR = (180 + (75 * anim) + (20 * hoverAnimation.value)).toInt().coerceIn(0, 255)
        val labelG = (182 + (73 * anim) + (20 * hoverAnimation.value)).toInt().coerceIn(0, 255)
        val labelB = (195 + (60 * anim) + (20 * hoverAnimation.value)).toInt().coerceIn(0, 255)
        val labelColor = UI_PANEL.fade(Color(labelR, labelG, labelB).rgb)
        RenderUtils.drawText(graphics, setting.name, x + 3f, y + (height / 2f) - 3.5f, labelColor, false)

        // Refined checkbox box
        val boxSize = 9f
        val boxX = x + width - boxSize - 4f
        val boxY = y + (height / 2f) - (boxSize / 2f)

        val boxAlpha = (255 * UI_PANEL.getBgAlphaFactor()).toInt().coerceIn(40, 255)
        val boxBg = Color(28, 28, 34, boxAlpha).rgb
        RenderUtils.drawRect(graphics, boxX, boxY, boxSize, boxSize, UI_PANEL.fade(boxBg))

        // Checkbox border
        val borderHover = (35 * hoverAnimation.value).toInt()
        val borderColor = Color(58 + borderHover, 60 + borderHover, 72 + borderHover, boxAlpha).rgb
        RenderUtils.drawOutline(graphics, boxX, boxY, boxSize, boxSize, 0.5f, UI_PANEL.fade(borderColor))

        // Smooth inner check animation (scaling outward cleanly with inset)
        if (checkAnimation.value > 0.01f) {
            val maxInner = boxSize - 3f // 6px inner size leaving clean 1.5px padding
            val innerSize = maxInner * AnimationUtils.easeOutQuad(checkAnimation.value)
            val offset = (boxSize - innerSize) / 2f
            val fillColor = UI_PANEL.fade(RenderUtils.getStaticMainColor())
            if (dev.astera.impl.modules.core.ClickGuiFunction.gradient.getValue()) {
                RenderUtils.drawWaveGradientRect(graphics, boxX + offset, boxY + offset, innerSize, innerSize, fillColor)
            } else {
                RenderUtils.drawRect(graphics, boxX + offset, boxY + offset, innerSize, innerSize, fillColor)
            }
        }
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (isHovered(mouseX, mouseY) && button == InputConstants.MOUSE_BUTTON_LEFT) {
            setting.setValue(!setting.getValue())
            return true
        }
        return false
    }
}
