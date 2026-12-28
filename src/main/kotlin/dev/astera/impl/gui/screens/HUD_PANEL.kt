package dev.astera.impl.gui.screens

import dev.astera.api.core.AlignmentX
import dev.astera.api.core.AlignmentY
import dev.astera.api.core.HudElement
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.components.impl.ModuleComponent
import dev.astera.impl.manager.ConfigManager
import dev.astera.impl.manager.HudManager
import dev.astera.impl.modules.core.ClickGuiFunction
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import java.awt.Color
import kotlin.math.abs

class HUD_PANEL : Screen(Component.literal("HUD Editor")) {

    private var draggingElement: HudElement? = null
    private var dragX = 0f
    private var dragY = 0f
    private val snapSize = 6f
    private val hudPanel: HudPanel = HudModulePanel(50f, 50f)

    override fun init() {
        super.init()
        hudPanel.ensureBounds(width.toFloat(), height.toFloat())
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor) {
        val mouseX = graphics.mouseX()
        val mouseY = graphics.mouseY()
        RenderUtils.drawRect(graphics, 0f, 0f, width.toFloat(), height.toFloat(), Color(0, 0, 0, 45).rgb)

        val lineColor = Color(255, 255, 255, 22).rgb
        RenderUtils.drawRect(graphics, width / 2f - 0.5f, 0f, 1f, height.toFloat(), lineColor)
        RenderUtils.drawRect(graphics, 0f, height / 2f - 0.5f, width.toFloat(), 1f, lineColor)

        HudManager.elements.forEach { element ->
            renderElementFrame(graphics, element, mouseX, mouseY)
        }

        renderSnapGuides(graphics)
        hudPanel.draw(graphics, mouseX, mouseY, width, height)

        super.extractRenderState(graphics)
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor) {
        if (ClickGuiFunction.backgroundBlur.getValue()) {
            extractBlurredBackground(graphics)
        }
    }

    private fun renderElementFrame(graphics: GuiGraphicsExtractor, element: HudElement, mouseX: Int, mouseY: Int) {
        element.refreshDimensions()
        val x = element.getX()
        val y = element.getY()
        val scaledWidth = element.getScaledWidth()
        val scaledHeight = element.getScaledHeight()
        val hovered = isElementHovered(element, mouseX.toDouble(), mouseY.toDouble())
        val accent = RenderUtils.getStaticMainColor()

        val fill = when {
            element.enabled && hovered -> Color(255, 255, 255, 28).rgb
            element.enabled -> Color(255, 255, 255, 16).rgb
            hovered -> Color(255, 255, 255, 18).rgb
            else -> Color(0, 0, 0, 18).rgb
        }
        val outline = when {
            hovered -> accent
            element.enabled -> Color(255, 255, 255, 120).rgb
            else -> Color(120, 120, 120, 90).rgb
        }

        RenderUtils.drawRect(graphics, x - 1f, y - 1f, scaledWidth + 2f, scaledHeight + 2f, fill)
        RenderUtils.drawOutline(graphics, x - 1f, y - 1f, scaledWidth + 2f, scaledHeight + 2f, 1f, outline)

        if (element.enabled) {
            element.draw(graphics)
        } else {
            RenderUtils.drawText(graphics, element.name, x + 2f, y + 2f, Color(185, 185, 185, 255).rgb, false)
        }

        if (hovered) {
            val label = element.name
            val labelWidth = RenderUtils.getTextWidth(label).toFloat()
            val labelHeight = RenderUtils.getTextHeight()
            var labelX = x + scaledWidth + 6f
            if (labelX + labelWidth > width - 4f) {
                labelX = x - labelWidth - 6f
            }
            val labelY = y + (scaledHeight / 2f) - (labelHeight / 2f)
            RenderUtils.drawText(graphics, label, labelX, labelY, accent)
        }
    }

    private fun renderSnapGuides(graphics: GuiGraphicsExtractor) {
        draggingElement?.let { element ->
            val centerX = width / 2f
            val centerY = height / 2f
            val x = element.getX()
            val y = element.getY()
            val scaledWidth = element.getScaledWidth()
            val scaledHeight = element.getScaledHeight()
            val color = RenderUtils.getStaticMainColor()

            if (abs(x + (scaledWidth / 2f) - centerX) < snapSize) {
                RenderUtils.drawRect(graphics, centerX - 0.5f, 0f, 1f, height.toFloat(), color)
            }
            if (abs(y + (scaledHeight / 2f) - centerY) < snapSize) {
                RenderUtils.drawRect(graphics, 0f, centerY - 0.5f, width.toFloat(), 1f, color)
            }
        }
    }

    override fun mouseClicked(event: MouseButtonEvent, handled: Boolean): Boolean {
        val mouseX = event.x()
        val mouseY = event.y()
        val button = event.button()

        if (hudPanel.mouseClicked(mouseX, mouseY, button, width, height)) {
            return true
        }

        HudManager.elements.reversed().forEach { element ->
            element.refreshDimensions()
            if (!isElementHovered(element, mouseX, mouseY)) {
                return@forEach
            }

            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                draggingElement = element
                dragX = element.getX() - mouseX.toFloat()
                dragY = element.getY() - mouseY.toFloat()
                return true
            }

            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                element.toggle()
                return true
            }
        }

        return super.mouseClicked(event, handled)
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        val draggedHudElement = draggingElement != null
        hudPanel.mouseReleased(event.x(), event.y(), event.button())
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            draggingElement = null
            if (draggedHudElement) {
                ConfigManager.autosave()
            }
        }
        return super.mouseReleased(event)
    }

    override fun mouseDragged(mouseButtonEvent: MouseButtonEvent, d: Double, e: Double): Boolean {
        if (hudPanel.mouseDragged(mouseButtonEvent.x(), mouseButtonEvent.y(), mouseButtonEvent.button(), width, height)) {
            return true
        }

        draggingElement?.let { element ->
            element.refreshDimensions()
            val scaledWidth = element.getScaledWidth()
            val scaledHeight = element.getScaledHeight()
            var newRenderX = (mouseButtonEvent.x() + dragX).toFloat()
            var newRenderY = (mouseButtonEvent.y() + dragY).toFloat()

            val screenW = width.toFloat()
            val screenH = height.toFloat()

            if (newRenderX < snapSize) newRenderX = 2f
            if (newRenderX + scaledWidth > screenW - snapSize) newRenderX = screenW - scaledWidth - 2f
            if (newRenderY < snapSize) newRenderY = 2f
            if (newRenderY + scaledHeight > screenH - snapSize) newRenderY = screenH - scaledHeight - 2f

            val centerX = screenW / 2f
            val centerY = screenH / 2f
            if (abs(newRenderX + (scaledWidth / 2f) - centerX) < snapSize) newRenderX = centerX - (scaledWidth / 2f)
            if (abs(newRenderY + (scaledHeight / 2f) - centerY) < snapSize) newRenderY = centerY - (scaledHeight / 2f)

            val baseRenderX = newRenderX
            val baseRenderY = newRenderY
            val centerElementX = baseRenderX + scaledWidth / 2f
            val centerElementY = baseRenderY + scaledHeight / 2f

            element.alignmentX = when {
                centerElementX < screenW * 0.33f -> AlignmentX.LEFT
                centerElementX > screenW * 0.66f -> AlignmentX.RIGHT
                else -> AlignmentX.CENTER
            }

            element.alignmentY = when {
                centerElementY < screenH * 0.33f -> AlignmentY.TOP
                centerElementY > screenH * 0.66f -> AlignmentY.BOTTOM
                else -> AlignmentY.CENTER
            }

            element.anchorX = when (element.alignmentX) {
                AlignmentX.LEFT -> baseRenderX
                AlignmentX.CENTER -> baseRenderX + (scaledWidth / 2f) - (screenW / 2f)
                AlignmentX.RIGHT -> screenW - baseRenderX - scaledWidth
            }

            element.anchorY = when (element.alignmentY) {
                AlignmentY.TOP -> baseRenderY
                AlignmentY.CENTER -> baseRenderY + (scaledHeight / 2f) - (screenH / 2f)
                AlignmentY.BOTTOM -> screenH - baseRenderY - scaledHeight
            }

            return true
        }

        return super.mouseDragged(mouseButtonEvent, d, e)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        if (hudPanel.mouseScrolled(mouseX, mouseY, verticalAmount, height)) {
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (hudPanel.keyPressed(event)) {
            return true
        }
        return super.keyPressed(event)
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (hudPanel.charTyped(event)) {
            return true
        }

        return super.charTyped(event)
    }



    override fun isPauseScreen(): Boolean = false

    private fun isElementHovered(element: HudElement, mouseX: Double, mouseY: Double): Boolean {
        element.refreshDimensions()
        val x = element.getX()
        val y = element.getY()
        return mouseX >= x - 2 && mouseX <= x + element.getScaledWidth() + 2 &&
            mouseY >= y - 2 && mouseY <= y + element.getScaledHeight() + 2
    }

    private interface HudPanel {
        fun ensureBounds(screenWidth: Float, screenHeight: Float)
        fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, screenWidth: Int, screenHeight: Int)
        fun mouseClicked(mouseX: Double, mouseY: Double, button: Int, screenWidth: Int, screenHeight: Int): Boolean
        fun mouseReleased(mouseX: Double, mouseY: Double, button: Int)
        fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, screenWidth: Int, screenHeight: Int): Boolean
        fun mouseScrolled(mouseX: Double, mouseY: Double, verticalAmount: Double, screenHeight: Int): Boolean
        fun keyPressed(event: KeyEvent): Boolean
        fun charTyped(event: CharacterEvent): Boolean
    }

    private class HudModulePanel(startX: Float, startY: Float) : HudPanel {
        var x = startX
        var y = startY
        private val width = 110f
        private val headerHeight = 16f
        private val contentInset = 1f
        private val moduleGap = 1f
        private var open = true
        private var dragging = false
        private var dragOffsetX = 0f
        private var dragOffsetY = 0f
        private var scrollOffset = 0f
        private val components = HudManager.elements
            .sortedBy { it.name.lowercase() }
            .map { ModuleComponent(it, 0f, 0f, width - contentInset * 2f, 14f) }
            .toMutableList()

        override fun ensureBounds(screenWidth: Float, screenHeight: Float) {
            x = x.coerceIn(2f, screenWidth - width - 2f)
            y = y.coerceIn(2f, screenHeight - headerHeight - 2f)
        }

        override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, screenWidth: Int, screenHeight: Int) {
            if (dragging) {
                x = (mouseX + dragOffsetX).coerceIn(2f, screenWidth - width - 2f)
                y = (mouseY + dragOffsetY).coerceIn(2f, screenHeight - headerHeight - 2f)
            }

            val accent = RenderUtils.getStaticMainColor()
            RenderUtils.drawRect(graphics, x, y - 1f, width, headerHeight - 5f, accent)
            RenderUtils.drawText(graphics, "Hud", x + 3f, y + 2f, Color.WHITE.rgb, false)

            if (open) {
                val visibleHeight = getVisibleHeight(screenHeight)
                RenderUtils.drawRect(graphics, x, y + 12.5f, width, visibleHeight, Color(0, 0, 0, 119).rgb)
                RenderUtils.drawOutline(graphics, x, y - 1f, width, headerHeight - 5f + visibleHeight + 1f, 1f, accent)

                val contentTop = y + headerHeight - 3f
                val contentBottom = contentTop + visibleHeight - contentInset
                graphics.enableScissor(x.toInt(), contentTop.toInt(), (x + width).toInt(), contentBottom.toInt())

                var currentY = contentTop + contentInset - scrollOffset
                components.forEach { component ->
                    component.x = x + contentInset
                    component.y = currentY
                    component.width = width - contentInset * 2f
                    component.draw(graphics, mouseX, mouseY)
                    currentY += component.getFullHeight() + moduleGap
                }

                graphics.disableScissor()
            } else {
                RenderUtils.drawOutline(graphics, x, y - 1f, width, headerHeight - 4f, 1f, accent)
            }
        }

        override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int, screenWidth: Int, screenHeight: Int): Boolean {
            if (isHeaderHovered(mouseX, mouseY)) {
                if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                    dragging = true
                    dragOffsetX = x - mouseX.toFloat()
                    dragOffsetY = y - mouseY.toFloat()
                    ensureBounds(screenWidth.toFloat(), screenHeight.toFloat())
                    return true
                }
                if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    open = !open
                    return true
                }
            }

            if (!open || !isBodyHovered(mouseX, mouseY, screenHeight)) {
                return false
            }

            components.forEach { component ->
                if (component.mouseClicked(mouseX, mouseY, button)) {
                    return true
                }
            }
            return true
        }

        override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int) {
            val wasDragging = dragging
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                dragging = false
                if (wasDragging) {
                    ConfigManager.autosave()
                }
            }
            if (open) {
                components.forEach { it.mouseReleased(mouseX, mouseY, button) }
            }
        }

        override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, screenWidth: Int, screenHeight: Int): Boolean {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && dragging) {
                x = (mouseX + dragOffsetX).toFloat().coerceIn(2f, screenWidth - width - 2f)
                y = (mouseY + dragOffsetY).toFloat().coerceIn(2f, screenHeight - headerHeight - 2f)
                return true
            }
            return false
        }

        override fun mouseScrolled(mouseX: Double, mouseY: Double, verticalAmount: Double, screenHeight: Int): Boolean {
            if (!open || !isBodyHovered(mouseX, mouseY, screenHeight)) {
                return false
            }

            val overflow = (getContentHeight() - getVisibleHeight(screenHeight)).coerceAtLeast(0f)
            if (overflow <= 0f) {
                scrollOffset = 0f
                return true
            }

            scrollOffset = (scrollOffset - (verticalAmount.toFloat() * 10f)).coerceIn(0f, overflow)
            return true
        }

        override fun keyPressed(event: KeyEvent): Boolean {
            if (!open) {
                return false
            }
            components.forEach {
                if (it.keyPressed(event)) {
                    return true
                }
            }
            return false
        }

        override fun charTyped(event: CharacterEvent): Boolean {
            if (!open) {
                return false
            }
            components.forEach {
                if (it.charTyped(event)) {
                    return true
                }
            }
            return false
        }

        private fun getContentHeight(): Float {
            val moduleHeight = components.sumOf { it.getFullHeight().toDouble() }.toFloat()
            val gapHeight = (components.size - 1).coerceAtLeast(0) * moduleGap
            return contentInset * 2f + moduleHeight + gapHeight
        }

        private fun getVisibleHeight(screenHeight: Int): Float {
            val maxVisible = screenHeight - (y + headerHeight) - 10f
            return getContentHeight().coerceAtMost(maxVisible.coerceAtLeast(24f))
        }

        private fun isHeaderHovered(mouseX: Double, mouseY: Double): Boolean {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + headerHeight - 4f
        }

        private fun isBodyHovered(mouseX: Double, mouseY: Double, screenHeight: Int): Boolean {
            if (!open) {
                return false
            }
            val contentTop = y + headerHeight - 3f
            val contentBottom = contentTop + getVisibleHeight(screenHeight)
            return mouseX >= x && mouseX <= x + width && mouseY >= contentTop && mouseY <= contentBottom
        }
    }
}
