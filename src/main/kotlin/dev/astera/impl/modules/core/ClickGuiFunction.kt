package dev.astera.impl.modules.core

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.Category
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.GroupConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.impl.gui.UI_PANEL
import com.mojang.blaze3d.platform.InputConstants
import java.awt.Color

object ClickGuiFunction : Module(
    "UI", "The client's graphical user interface.", Category.CORE, InputConstants.KEY_RSHIFT) {

    enum class Style {
        Centered,
        TopLeft
    }

    val style = EnumConfigs("Style", "ClickGUI panel alignment.", Style.Centered)
    val scale = NumberConfigs("Scale", "GUI scale multiplier.", 1.0, 1.0, 2.0, 2)
    val chatAnimations = BooleanConfigs("ChatAnimations", "Animate chat messages.", true)

    // Visual Elements
    val descriptions = BooleanConfigs("Descriptions", "Show detailed tooltips when hovering components.", true)
    val gear = BooleanConfigs("Gear", "Show chevron indicators for expandable modules.", true)
    val line = BooleanConfigs("Line", "Draw sleek borders around panels and popups.", true)
    val popup = BooleanConfigs("Popup", "Smooth subtle lift effect on hovered modules.", true)
    val backgroundBlur = BooleanConfigs("BackgroundBlur", "Blur game world behind the GUI.", true)

    // Colors
    val gradient = BooleanConfigs("Gradient", "Apply animated shader gradient to GUI accents and headers.", false)
    val mainColor = ColorConfigs("MainColor", "Primary accent color for headers and active states.", Color(100, 100, 255, 180).rgb, true, false, true)
    val enabledBackgroundAlpha = NumberConfigs("eBgAlpha", "Background fill opacity for enabled modules.", 130.0, 0.0, 255.0, 0)
    val textColor = ColorConfigs("TextColor", "Default text color for inactive modules.", Color(150, 150, 150, 255).rgb, true, false, false)
    val enabledTextColor = ColorConfigs("eTextColor", "Highlighted text color for enabled modules.", Color(255, 255, 255, 255).rgb, true, false, false)
    val backgroundColor = ColorConfigs("bgColor", "Dark base backdrop color for GUI panels.", Color(12, 12, 12, 240).rgb, true, false, false)

    private val visualsGroup = GroupConfigs("Visuals", "Interface visual elements & effects").apply {
        registerSettings(descriptions, gear, line, popup, backgroundBlur)
    }

    private val colorsGroup = GroupConfigs("Colors", "Theme accent and panel typography colors").apply {
        registerSettings(gradient, mainColor, enabledBackgroundAlpha, textColor, enabledTextColor, backgroundColor)
    }

    init {
        registerSettings(
            style,
            scale,
            chatAnimations,
            visualsGroup,
            colorsGroup
        )
    }

    override fun onEnable() {
        mc.gui.setScreen(UI_PANEL())
        disable()
    }
}
