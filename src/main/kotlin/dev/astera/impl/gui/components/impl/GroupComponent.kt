package dev.astera.impl.gui.components.impl

import dev.astera.api.core.GroupConfigs
import dev.astera.api.core.Module
import dev.astera.api.utils.client.contentHeight
import dev.astera.api.utils.client.isSettingVisible
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.UI_PANEL
import dev.astera.impl.gui.components.Component
import dev.astera.api.utils.render.AnimationUtils
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import java.awt.Color

class GroupComponent(
    val setting: GroupConfigs,
    val module: Module,
    x: Float,
    y: Float,
    width: Float,
    height: Float
) : Component(x, y, width, height) {
    val components = mutableListOf<Component>()
    var expanded = false
    private val groupAnimation = AnimationUtils.Animation(0f, 0f, 0.18f)

    fun isVisible(): Boolean = setting.isVisible() && visibleComponents().isNotEmpty()

    private fun visibleComponents(): List<Component> = components.filter { it.isSettingVisible() }

    override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        if (!isVisible()) {
            groupAnimation.target = 0f
            groupAnimation.update()
            return
        }

        groupAnimation.target = if (expanded) 1f else 0f
        groupAnimation.update()

        RenderUtils.drawRect(graphics, x, y, width, height, UI_PANEL.getDetailBgColor(25, 25, 25, 180))
        RenderUtils.drawText(
            graphics,
            setting.name.uppercase(),
            x + 4,
            y + (height / 2f) - 4f,
            UI_PANEL.fade(Color(150, 150, 150, 255).rgb)
        )
        RenderUtils.drawText(
            graphics,
            if (expanded) "-" else "+",
            x + width - 10,
            y + (height / 2f) - 4f,
            UI_PANEL.fade(Color(100, 100, 100, 255).rgb)
        )

        val children = visibleComponents()
        val totalChildHeight = children.sumOf { it.contentHeight().toDouble() }.toFloat()
        val visibleHeight = totalChildHeight * groupAnimation.value

        if (!expanded || visibleHeight <= 0.5f) return

        graphics.enableScissor(
            x.toInt(),
            (y + height).toInt(),
            (x + width).toInt(),
            (y + height + visibleHeight + 1f).toInt()
        )

        var currentY = y + height
        children.forEach { child ->
            child.x = x + 2f
            child.width = width - 2f
            child.y = currentY
            child.draw(graphics, mouseX, mouseY)
            currentY += child.contentHeight()
        }
        graphics.disableScissor()
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isVisible()) return false

        if (isHovered(mouseX, mouseY) && button == InputConstants.MOUSE_BUTTON_RIGHT) {
            expanded = !expanded
            return true
        }

        if (groupAnimation.value > 0.95f) {
            return visibleComponents().asReversed().any { it.mouseClicked(mouseX, mouseY, button) }
        }
        return false
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isVisible() || !expanded || groupAnimation.value <= 0f) return false
        return visibleComponents().asReversed().any { it.mouseReleased(mouseX, mouseY, button) }
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (!isVisible() || groupAnimation.value <= 0f) return false
        return visibleComponents().any { it.keyPressed(event) }
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (!isVisible() || groupAnimation.value <= 0f) return false
        return visibleComponents().any { it.charTyped(event) }
    }

    fun getFullHeight(): Float {
        return height + visibleComponents().sumOf { it.contentHeight().toDouble() }.toFloat() * groupAnimation.value
    }
}
