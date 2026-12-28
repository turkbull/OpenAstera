package dev.astera.impl.gui.components.impl

import dev.astera.api.core.BindConfigs
import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.Configs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.GroupConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.core.StringConfigs
import dev.astera.api.utils.client.contentHeight
import dev.astera.api.utils.client.isSettingVisible
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.UI_PANEL
import dev.astera.impl.gui.components.Component
import dev.astera.impl.manager.ConfigManager
import dev.astera.impl.modules.core.ClickGuiFunction
import dev.astera.api.utils.render.AnimationUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import com.mojang.blaze3d.platform.InputConstants
import java.awt.Color

class ModuleComponent(
    val module: Module,
    x: Float,
    y: Float,
    width: Float,
    height: Float
) : Component(x, y, width, height) {

    val components = mutableListOf<Component>()
    private val toggleAnimation = AnimationUtils.Animation(0f, 0f, 0.15f)
    private val popupAnimation = AnimationUtils.Animation(0f, 0f, 0.18f)
    private var cachedVisibleComponents: List<Component> = emptyList()
    private var cachedExpandedChildHeight = 0f

    init {
        addSettings(module.configs)
        components.add(BindComponent(module, x, 0f, width, 14f))
    }

    private fun addSettings(configs: List<Configs<*>>) {
        configs.forEach { setting ->
            if (setting is GroupConfigs) {
                val group = GroupComponent(setting, module, x, 0f, width, 14f)
                components.add(group)
                setting.configs.mapNotNullTo(group.components) { createSettingComponent(it) }
            } else {
                createSettingComponent(setting)?.let(components::add)
            }
        }
    }

    private fun createSettingComponent(setting: Configs<*>): Component? {
        return when (setting) {
            is BooleanConfigs -> BooleanComponent(setting, x, 0f, width, 14f)
            is NumberConfigs -> SliderComponent(setting, x, 0f, width, 14f)
            is StringConfigs -> StringComponent(setting, x, 0f, width, 14f)
            is BindConfigs -> SettingBindComponent(setting, x, 0f, width, 14f)
            is EnumConfigs<*> -> EnumComponent(setting, x, 0f, width, 14f)
            is ColorConfigs -> ColorPickerComponent(setting, x, 0f, width, 14f)
            else -> null
        }
    }

    private fun visibleComponents(): List<Component> = components.filter { it.isSettingVisible() }

    override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        animation.target = if (module.expanded) 1f else 0f
        animation.update()

        toggleAnimation.target = if (module.enabled) 1f else 0f
        toggleAnimation.update()

        val hovered = mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height
        popupAnimation.target = if (ClickGuiFunction.popup.getValue() && hovered) 1f else 0f
        popupAnimation.update()
        updateVisibleComponentCache()

        val popupProgress = AnimationUtils.easeOutQuad(popupAnimation.value)
        val textScale = 1f + 0.06f * popupProgress
        val textYOffset = -0.5f * popupProgress
        val textColor = ClickGuiFunction.textColor.getColor()

        if (toggleAnimation.value < 0.99f) {
            RenderUtils.drawRect(graphics, x, y, width, height, UI_PANEL.fade(Color(0, 0, 0, 0).rgb))
        }

        if (toggleAnimation.value > 0.01f) {
            val alpha = (ClickGuiFunction.enabledBackgroundAlpha.getValue().toInt() * toggleAnimation.value).toInt()
            val color = Color(ClickGuiFunction.mainColor.getStaticColor(), true)
            val finalColor = Color(color.red, color.green, color.blue, alpha).rgb
            if (ClickGuiFunction.gradient.getValue()) {
                RenderUtils.drawWaveGradientRect(graphics, x, y, width, height, UI_PANEL.fade(finalColor))
            } else {
                RenderUtils.drawRect(graphics, x, y, width, height, UI_PANEL.fade(finalColor))
            }
        }

        if (ClickGuiFunction.descriptions.getValue() && hovered) {
            UI_PANEL.hoveredDescription = module.description
        }

        val finalTextColor = if (module.enabled) ClickGuiFunction.enabledTextColor.getColor() else textColor
        drawModuleText(
            graphics,
            module.name,
            x + 5,
            y + (height / 2f) - 4f + textYOffset,
            UI_PANEL.fade(finalTextColor),
            textScale
        )

        if (ClickGuiFunction.gear.getValue() && module.configs.isNotEmpty()) {
            val arrowColor = if (module.expanded) -1 else Color(100, 100, 100).rgb
            RenderUtils.drawText(graphics, if (module.expanded) "v" else ">", x + width - 10, y + (height / 2f) - 4f, UI_PANEL.fade(arrowColor), false)
        }

        val currentVisibleHeight = cachedExpandedChildHeight * animation.value

        if (module.expanded && currentVisibleHeight > 0.5f) {
            graphics.enableScissor(
                x.toInt(),
                (y + height).toInt(),
                (x + width).toInt(),
                (y + height + currentVisibleHeight + 1f).toInt()
            )

            var currentY = y + height
            cachedVisibleComponents.forEach {
                it.y = currentY
                it.x = x + 2f
                it.width = width - 2f
                it.draw(graphics, mouseX, mouseY)
                currentY += it.contentHeight()
            }

            graphics.disableScissor()
        }
    }

    private fun updateVisibleComponentCache() {
        cachedVisibleComponents = visibleComponents()
        cachedExpandedChildHeight = cachedVisibleComponents.sumOf { it.contentHeight().toDouble() }.toFloat()
    }

    private fun drawModuleText(graphics: GuiGraphicsExtractor, text: String, textX: Float, textY: Float, color: Int, scale: Float) {
        if (scale <= 1.001f) {
            RenderUtils.drawText(graphics, text, textX, textY, color, false)
            return
        }

        val pivotY = textY + RenderUtils.getTextHeight() / 2f
        graphics.pose().pushMatrix()
        graphics.pose().translate(textX, pivotY)
        graphics.pose().scale(scale, scale)
        graphics.pose().translate(-textX, -pivotY)
        RenderUtils.drawText(graphics, text, textX, textY, color, false)
        graphics.pose().popMatrix()
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (isHovered(mouseX, mouseY)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                module.toggle()
                return true
            } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                module.expanded = !module.expanded
                return true
            } else if (button == InputConstants.MOUSE_BUTTON_MIDDLE) {
                module.arrayListVisible = !module.arrayListVisible
                ConfigManager.autosave()
                return true
            }
        }

        if (animation.value > 0.95f) {
            visibleComponents().forEach {
                if (it.mouseClicked(mouseX, mouseY, button)) return true
            }
        }

        return false
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (module.expanded && animation.value > 0f) {
            visibleComponents().forEach {
                if (it.mouseReleased(mouseX, mouseY, button)) return true
            }
        }
        return false
    }

    fun getFullHeight(): Float {
        updateVisibleComponentCache()
        return height + cachedExpandedChildHeight * animation.value
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (module.expanded) {
            components.forEach {
                if (it.keyPressed(event)) return true
            }
        }
        return false
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (module.expanded) {
            components.forEach {
                if (it.charTyped(event)) return true
            }
        }
        return false
    }
}
