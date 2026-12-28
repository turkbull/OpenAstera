package dev.astera.api.utils.client

import dev.astera.impl.gui.components.Component
import dev.astera.impl.gui.components.impl.BooleanComponent
import dev.astera.impl.gui.components.impl.ColorPickerComponent
import dev.astera.impl.gui.components.impl.EnumComponent
import dev.astera.impl.gui.components.impl.GroupComponent
import dev.astera.impl.gui.components.impl.SettingBindComponent
import dev.astera.impl.gui.components.impl.SliderComponent
import dev.astera.impl.gui.components.impl.StringComponent

internal fun Component.isSettingVisible(): Boolean = when (this) {
    is BooleanComponent -> setting.isVisible()
    is SliderComponent -> setting.isVisible()
    is StringComponent -> setting.isVisible()
    is SettingBindComponent -> setting.isVisible()
    is EnumComponent -> setting.isVisible()
    is ColorPickerComponent -> setting.isVisible()
    is GroupComponent -> isVisible()
    else -> true
}

internal fun Component.contentHeight(): Float = when (this) {
    is ColorPickerComponent -> getFullHeight()
    is GroupComponent -> getFullHeight()
    else -> height
}
