package dev.astera.impl.gui.components

import dev.astera.api.utils.render.AnimationUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent

abstract class Component(
    var x: Float,
    var y: Float,
    var width: Float,
    var height: Float
) {
    var visible: Boolean = true
    val animation = AnimationUtils.Animation(0f, 0f, 0.15f)

    abstract fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int)
    
    open fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean = false
    open fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean = false
    open fun keyPressed(event: KeyEvent): Boolean = false
    open fun charTyped(event: CharacterEvent): Boolean = false
    open fun keyTyped(keyCode: Int, scanCode: Int, modifiers: Int): Boolean = false

    fun isHovered(mouseX: Double, mouseY: Double): Boolean {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height
    }
}
