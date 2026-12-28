package dev.astera.api.core

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.Minecraft
import dev.astera.impl.modules.core.HudEditorFunction

enum class AlignmentX {
    LEFT, CENTER, RIGHT
}

enum class AlignmentY {
    TOP, CENTER, BOTTOM
}

abstract class HudElement(
    name: String,
    description: String,
    var anchorX: Float,
    var anchorY: Float,
    var width: Float,
    var height: Float,
    isMandatory: Boolean = false
) : Module(name, description, Category.HUD, 0, false, false, false, isMandatory, BindMode.TOGGLE, false) {

    var alignmentX: AlignmentX = AlignmentX.LEFT
    var alignmentY: AlignmentY = AlignmentY.TOP

    open fun refreshDimensions() {}

    fun getScale(): Float {
        return HudEditorFunction.scale.getValue().toFloat().coerceIn(0.5f, 2.0f)
    }

    fun getScaledWidth(): Float {
        return width * getScale()
    }

    fun getScaledHeight(): Float {
        return height * getScale()
    }

    // The preferred way to get the drawing position
    fun getX(): Float {
        return getBaseX()
    }

    fun getBaseX(): Float {
        val window = Minecraft.getInstance().window
        val screenW = window.guiScaledWidth.toFloat()
        val scaledWidth = getScaledWidth()
        
        return when (alignmentX) {
            AlignmentX.LEFT -> anchorX
            AlignmentX.CENTER -> (screenW / 2f) + anchorX - (scaledWidth / 2f)
            AlignmentX.RIGHT -> screenW - anchorX - scaledWidth
        }
    }

    fun getY(): Float {
        return getBaseY()
    }

    fun getBaseY(): Float {
        val window = Minecraft.getInstance().window
        val screenH = window.guiScaledHeight.toFloat()
        val scaledHeight = getScaledHeight()
        
        var renderY = when (alignmentY) {
            AlignmentY.TOP -> anchorY
            AlignmentY.CENTER -> (screenH / 2f) + anchorY - (scaledHeight / 2f)
            AlignmentY.BOTTOM -> screenH - anchorY - scaledHeight
        }

        if (Minecraft.getInstance().gui.screen() is net.minecraft.client.gui.screens.ChatScreen) {
            if (alignmentY == AlignmentY.BOTTOM || (alignmentY == AlignmentY.CENTER && renderY > screenH / 2f)) {
                renderY -= 14f
            }
        }
        
        return renderY
    }

    open fun draw(graphics: GuiGraphicsExtractor) {
        if (enabled) {
            refreshDimensions()
            val scale = getScale()
            if (scale == 1.0f) {
                onRender(graphics)
                return
            }

            val pose = graphics.pose()
            val x = getX()
            val y = getY()
            pose.pushMatrix()
            pose.translate(x, y)
            pose.scale(scale, scale)
            pose.translate(-x, -y)
            try {
                onRender(graphics)
            } finally {
                pose.popMatrix()
            }
        }
    }

    abstract fun onRender(graphics: GuiGraphicsExtractor)
}
