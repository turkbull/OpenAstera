package dev.astera.impl.gui

import dev.astera.api.core.Category
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.components.impl.ModuleComponent
import dev.astera.impl.modules.core.ClickGuiFunction
import dev.astera.api.utils.render.AnimationUtils
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import java.awt.Color

class UI_PANEL(val filterCategory: Category? = null) : Screen(Component.literal("ClickGUI")) {

    private val classicPanels = mutableListOf<ClassicPanel>()
    private var openTime = 0L
    private var fadeAlpha = 0f
    private var lastStyle = ClickGuiFunction.style.getValue()
    private var lastScale = currentGuiScale()

    private var lastHoveredDescription = ""
    private val descFadeAnim = AnimationUtils.Animation(0f, 0f, 0.22f)
    private var descCurrentX = 0f
    private var descCurrentY = 0f

    companion object {
        private const val CATEGORY_PANEL_WIDTH = 110f
        private const val CATEGORY_PANEL_SPACING = 4f
        private const val CATEGORY_CONTENT_INSET = 1f
        private const val CATEGORY_MODULE_GAP = 1f
        private const val PANEL_SCROLL_SPEED = 5f

        var hoveredDescription: String? = null
        var currentFadeAlpha: Float = 1f
            private set

        fun withAlpha(color: Int, factor: Float): Int {
            val baseAlpha = (color ushr 24) and 0xFF
            val sourceAlpha = if (baseAlpha == 0 && color < 0) 255 else baseAlpha
            val finalAlpha = (sourceAlpha * factor).toInt().coerceIn(0, 255)
            return (color and 0x00FFFFFF) or (finalAlpha shl 24)
        }

        fun fade(color: Int): Int = withAlpha(color, currentFadeAlpha)

        fun getBgAlphaFactor(): Float {
            val bgAlpha = (ClickGuiFunction.backgroundColor.getColor() ushr 24) and 0xFF
            return bgAlpha / 255f
        }

        fun getDetailBgColor(baseRed: Int = 20, baseGreen: Int = 20, baseBlue: Int = 20, baseAlpha: Int = 180): Int {
            val bg = Color(ClickGuiFunction.backgroundColor.getColor(), true)
            val factor = getBgAlphaFactor()
            val finalAlpha = (baseAlpha * factor).toInt().coerceIn(0, 255)
            val red = ((bg.red * 0.4f) + (baseRed * 0.6f)).toInt().coerceIn(0, 255)
            val green = ((bg.green * 0.4f) + (baseGreen * 0.6f)).toInt().coerceIn(0, 255)
            val blue = ((bg.blue * 0.4f) + (baseBlue * 0.6f)).toInt().coerceIn(0, 255)
            return fade(Color(red, green, blue, finalAlpha).rgb)
        }
    }

    init {
        // No longer using moduleComponents for main ClickGUI panels
    }

    override fun init() {
        openTime = System.currentTimeMillis()
        fadeAlpha = 0f
        currentFadeAlpha = 0f
        lastStyle = ClickGuiFunction.style.getValue()
        lastScale = currentGuiScale()
        classicPanels.clear()
        val categories = filterCategory?.let { listOf(it) } ?: Category.entries.filter { it != Category.HUD }
        val totalCategories = categories.size
        val totalWidth = (totalCategories * CATEGORY_PANEL_WIDTH) + ((totalCategories - 1) * CATEGORY_PANEL_SPACING)
        var xOffset = getPanelStartX(totalWidth)

        categories.forEach { category ->
            classicPanels.add(ClassicPanel(category, xOffset, 4f))
            xOffset += CATEGORY_PANEL_WIDTH + CATEGORY_PANEL_SPACING
        }
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor) {
        val mouseX = graphics.mouseX()
        val mouseY = graphics.mouseY()
        hoveredDescription = null
        val guiScale = currentGuiScale()
        val scaledMouseX = scaleMouse(mouseX, guiScale)
        val scaledMouseY = scaleMouse(mouseY, guiScale)
        val scaledWidth = scaledScreenWidth(guiScale)
        val scaledHeight = scaledScreenHeight(guiScale)
        val timeSinceOpen = System.currentTimeMillis() - openTime
        fadeAlpha = if (timeSinceOpen < 200L) timeSinceOpen / 200f else 1f
        currentFadeAlpha = fadeAlpha
        updatePanelLayout()

        RenderUtils.drawRect(graphics, 0f, 0f, width.toFloat(), height.toFloat(), Color(0, 0, 0, (37f * fadeAlpha).toInt().coerceAtLeast(5)).rgb)

        graphics.pose().pushMatrix()
        graphics.pose().scale(guiScale, guiScale)

        classicPanels.forEach { it.draw(graphics, scaledMouseX, scaledMouseY, fadeAlpha, scaledHeight) }

        val currentDesc = hoveredDescription?.takeIf { ClickGuiFunction.descriptions.getValue() }
        if (currentDesc != null) {
            lastHoveredDescription = currentDesc
            descFadeAnim.target = 1f
        } else {
            descFadeAnim.target = 0f
        }
        descFadeAnim.update()

        val descAlpha = descFadeAnim.value * fadeAlpha
        if (descAlpha > 0.01f && lastHoveredDescription.isNotEmpty()) {
            val maxTextWidth = 145f
            val lines = wrapDescription(lastHoveredDescription, maxTextWidth)
            val maxLineWidth = lines.maxOfOrNull { RenderUtils.getTextWidth(it).toFloat() } ?: 0f
            val headerTitle = "Description"
            val headerTextWidth = RenderUtils.getTextWidth(headerTitle).toFloat()

            val boxWidth = (maxOf(maxLineWidth, headerTextWidth) + 8f).coerceAtLeast(65f)
            val headerHeight = 11f
            val textHeight = RenderUtils.getTextHeight()
            val bodyPaddingV = 3f
            val bodyHeight = lines.size * (textHeight + 1.5f) + (bodyPaddingV * 2) - 1.5f
            val totalHeight = headerHeight + bodyHeight

            var targetX = scaledMouseX + 10f
            var targetY = scaledMouseY + 12f

            if (targetX + boxWidth > scaledWidth - 4f) targetX = scaledMouseX - boxWidth - 6f
            if (targetY + totalHeight > scaledHeight - 4f) targetY = scaledMouseY - totalHeight - 6f
            targetX = targetX.coerceAtLeast(4f)
            targetY = targetY.coerceAtLeast(4f)

            if (descFadeAnim.value < 0.05f) {
                descCurrentX = targetX
                descCurrentY = targetY
            } else {
                descCurrentX = AnimationUtils.animate(descCurrentX, targetX, 0.45f)
                descCurrentY = AnimationUtils.animate(descCurrentY, targetY, 0.45f)
            }

            val boxX = descCurrentX
            val boxY = descCurrentY

            // 1. Header (Primary Accent / Purple Bar)
            val headerBg = withAlpha(ClickGuiFunction.mainColor.getStaticColor(), descAlpha)
            if (ClickGuiFunction.gradient.getValue()) {
                RenderUtils.drawWaveGradientRect(graphics, boxX, boxY, boxWidth, headerHeight, headerBg)
            } else {
                RenderUtils.drawRect(graphics, boxX, boxY, boxWidth, headerHeight, headerBg)
            }
            RenderUtils.drawText(graphics, headerTitle, boxX + 3.5f, boxY + (headerHeight / 2f) - 3.5f, withAlpha(-1, descAlpha), false)

            // 2. Body (Black / Dark Panel)
            val bodyBg = withAlpha(Color(10, 10, 12, 240).rgb, descAlpha)
            RenderUtils.drawRect(graphics, boxX, boxY + headerHeight, boxWidth, bodyHeight, bodyBg)

            // 3. Description Lines
            var lineY = boxY + headerHeight + bodyPaddingV
            lines.forEach { line ->
                RenderUtils.drawText(graphics, line, boxX + 3.5f, lineY, withAlpha(-1, descAlpha), false)
                lineY += textHeight + 1.5f
            }

            // 4. Panel Outline
            if (ClickGuiFunction.line.getValue()) {
                if (ClickGuiFunction.gradient.getValue()) {
                    RenderUtils.drawWaveGradientOutline(graphics, boxX, boxY, boxWidth, totalHeight, 0.5f, withAlpha(ClickGuiFunction.mainColor.getStaticColor(), 0.5f * descAlpha))
                } else {
                    RenderUtils.drawOutline(graphics, boxX, boxY, boxWidth, totalHeight, 0.5f, withAlpha(ClickGuiFunction.mainColor.getStaticColor(), 0.5f * descAlpha))
                }
            }
        }

        graphics.pose().popMatrix()
        super.extractRenderState(graphics)
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor) {
        if (ClickGuiFunction.backgroundBlur.getValue()) {
            extractBlurredBackground(graphics)
        }
    }

    override fun shouldCloseOnEsc(): Boolean = false

    override fun keyPressed(event: KeyEvent): Boolean {
        classicPanels.forEach { if (it.keyPressed(event)) return true }

        if (event.key() == InputConstants.KEY_ESCAPE) {
            minecraft.gui.setScreen(null)
            return true
        }

        return super.keyPressed(event)
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        classicPanels.forEach { if (it.charTyped(event)) return true }

        return super.charTyped(event)
    }



    override fun mouseClicked(event: MouseButtonEvent, handled: Boolean): Boolean {
        val guiScale = currentGuiScale()
        val mouseX = event.x() / guiScale
        val mouseY = event.y() / guiScale
        val button = event.button()

        classicPanels.reversed().forEach { if (it.mouseClicked(mouseX, mouseY, button)) return true }

        return super.mouseClicked(event, handled)
    }

    private fun updatePanelLayout() {
        val currentStyle = ClickGuiFunction.style.getValue()
        val currentScale = currentGuiScale()
        if (currentStyle == lastStyle && currentScale == lastScale) return

        lastStyle = currentStyle
        lastScale = currentScale
        layoutClassicPanels()
    }

    private fun layoutClassicPanels() {
        if (classicPanels.isEmpty()) return

        val totalWidth = (classicPanels.size * CATEGORY_PANEL_WIDTH) + ((classicPanels.size - 1) * CATEGORY_PANEL_SPACING)
        var xOffset = getPanelStartX(totalWidth)

        classicPanels.forEach { panel ->
            panel.x = xOffset
            panel.y = 4f
            xOffset += CATEGORY_PANEL_WIDTH + CATEGORY_PANEL_SPACING
        }
    }

    private fun getPanelStartX(totalWidth: Float): Float {
        return when (ClickGuiFunction.style.getValue()) {
            ClickGuiFunction.Style.Centered -> ((scaledScreenWidth(currentGuiScale()) - totalWidth) / 2f).coerceAtLeast(0f)
            ClickGuiFunction.Style.TopLeft -> 4f
        }
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        val guiScale = currentGuiScale()
        classicPanels.forEach { it.mouseReleased(event.x() / guiScale, event.y() / guiScale, event.button()) }
        return super.mouseReleased(event)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        val guiScale = currentGuiScale()
        val scaledMouseX = mouseX / guiScale
        val scaledMouseY = mouseY / guiScale
        classicPanels.reversed().forEach {
            if (it.mouseScrolled(scaledMouseX, scaledMouseY, verticalAmount)) return true
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
    }

    private fun currentGuiScale(): Float {
        return ClickGuiFunction.scale.getValue().toFloat().coerceIn(1f, 2f)
    }

    private fun scaledScreenWidth(scale: Float): Float {
        return width / scale
    }

    private fun scaledScreenHeight(scale: Float): Float {
        return height / scale
    }

    private fun scaleMouse(value: Int, scale: Float): Int {
        return (value / scale).toInt()
    }

    private fun wrapDescription(text: String, maxWidth: Float): List<String> {
        if (RenderUtils.getTextWidth(text) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (RenderUtils.getTextWidth(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines.ifEmpty { listOf(text) }
    }

    private class ClassicPanel(val category: Category, var x: Float, var y: Float) {
        private val width = CATEGORY_PANEL_WIDTH
        private val headerHeight = 15f
        private var dragging = false
        private var dragX = 0f
        private var dragY = 0f
        private var expanded = true
        private var currentHeight = headerHeight
        private val dropdownAnimation = AnimationUtils.Animation(0f, 1f, 0.15f)
        private val scrollAnimation = AnimationUtils.ScrollAnimation()
        private val components = mutableListOf<ModuleComponent>()

        init {
            dev.astera.AsteraClient.MODULE_MANAGER.getModulesByCategory(category).forEach { module ->
                components.add(ModuleComponent(module, x, 0f, width - CATEGORY_CONTENT_INSET * 2f, 14f))
            }
        }

        fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, fadeAlpha: Float, screenHeight: Float) {
            if (dragging) {
                x = mouseX + dragX
                y = mouseY + dragY
            }

            dropdownAnimation.target = if (expanded) 1f else 0f
            dropdownAnimation.update()

            val contentHeight = getContentHeight()
            val maxHeight = (screenHeight - y - 10f).coerceAtLeast(headerHeight)
            currentHeight = (headerHeight + contentHeight * dropdownAnimation.value).coerceAtMost(maxHeight)

            val visibleContentHeight = (currentHeight - headerHeight).coerceAtLeast(0f)
            val maxScroll = (contentHeight - visibleContentHeight).coerceAtLeast(0f)
            scrollAnimation.update(0f, maxScroll)

            drawShaderRect(
                graphics,
                x,
                y,
                width,
                headerHeight,
                fadeAlpha,
                ClickGuiFunction.mainColor.getStaticColor(),
                isAccent = true
            )
            val categoryText = category.name.lowercase().replaceFirstChar { it.uppercase() }
            val countText = "[${components.size}]"
            RenderUtils.drawText(graphics, categoryText, x + 4f, y + (headerHeight / 2f) - 3.5f, withAlpha(-1, fadeAlpha), false)
            val countWidth = RenderUtils.getTextWidth(countText)
            RenderUtils.drawText(graphics, countText, x + width - countWidth - 4f, y + (headerHeight / 2f) - 3.5f, withAlpha(Color(215, 218, 230).rgb, fadeAlpha * 0.85f), false)

            if (visibleContentHeight > 0.5f) {
                drawShaderRect(
                    graphics,
                    x,
                    y + headerHeight,
                    width,
                    visibleContentHeight,
                    fadeAlpha,
                    ClickGuiFunction.backgroundColor.getColor()
                )

                graphics.enableScissor(x.toInt(), (y + headerHeight).toInt(), (x + width).toInt(), (y + currentHeight).toInt())

                var currentY = y + headerHeight + CATEGORY_CONTENT_INSET - scrollAnimation.value
                components.forEachIndexed { index, component ->
                    val componentHeight = component.getFullHeight()
                    val componentBottom = currentY + componentHeight
                    component.x = x + CATEGORY_CONTENT_INSET
                    component.y = currentY
                    component.width = width - CATEGORY_CONTENT_INSET * 2f
                    if (componentBottom >= y + headerHeight && currentY <= y + currentHeight) {
                        component.draw(graphics, mouseX, mouseY)
                    }
                    currentY += componentHeight
                    if (index < components.lastIndex) {
                        currentY += CATEGORY_MODULE_GAP
                    }
                }

                graphics.disableScissor()
            }

            if (ClickGuiFunction.line.getValue()) {
                if (ClickGuiFunction.gradient.getValue()) {
                    RenderUtils.drawWaveGradientOutline(graphics, x - 1f, y - 1f, width + 2f, currentHeight + 2f, 1f, withAlpha(ClickGuiFunction.mainColor.getStaticColor(), fadeAlpha))
                } else {
                    RenderUtils.drawOutline(graphics, x - 1f, y - 1f, width + 2f, currentHeight + 2f, 1f, withAlpha(ClickGuiFunction.mainColor.getStaticColor(), fadeAlpha))
                }
            }
        }

        private fun drawShaderRect(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, fadeAlpha: Float, color: Int, isAccent: Boolean = false) {
            if (isAccent && ClickGuiFunction.gradient.getValue()) {
                RenderUtils.drawWaveGradientRect(graphics, x, y, width, height, withAlpha(color, fadeAlpha))
            } else {
                RenderUtils.drawRect(graphics, x, y, width, height, withAlpha(color, fadeAlpha))
            }
        }

        fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
            if (mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + headerHeight) {
                if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                    dragging = true
                    dragX = x - mouseX.toFloat()
                    dragY = y - mouseY.toFloat()
                    return true
                } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    expanded = !expanded
                    return true
                }
            } else if (dropdownAnimation.value > 0.95f) {
                components.forEach { if (it.mouseClicked(mouseX, mouseY, button)) return true }
            }

            return false
        }

        fun mouseReleased(mouseX: Double, mouseY: Double, button: Int) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) dragging = false
            if (currentHeight > headerHeight) components.forEach { it.mouseReleased(mouseX, mouseY, button) }
        }

        fun keyPressed(event: KeyEvent): Boolean {
            if (expanded) {
                components.forEach { if (it.keyPressed(event)) return true }
            }
            return false
        }

        fun charTyped(event: CharacterEvent): Boolean {
            if (expanded) {
                components.forEach { if (it.charTyped(event)) return true }
            }
            return false
        }

        fun mouseScrolled(mouseX: Double, mouseY: Double, amount: Double): Boolean {
            if (!isHovered(mouseX, mouseY)) return false

            val visibleContentHeight = (currentHeight - headerHeight).coerceAtLeast(0f)
            if (getContentHeight() <= visibleContentHeight) return false

            scrollAnimation.impulse((-amount * PANEL_SCROLL_SPEED).toFloat())
            return true
        }

        private fun getContentHeight(): Float {
            return CATEGORY_CONTENT_INSET * 2f + getModuleStackHeight()
        }

        private fun getModuleStackHeight(): Float {
            val moduleHeight = components.sumOf { it.getFullHeight().toDouble() }.toFloat()
            val gapHeight = (components.size - 1).coerceAtLeast(0) * CATEGORY_MODULE_GAP
            return moduleHeight + gapHeight
        }

        private fun isHovered(mouseX: Double, mouseY: Double): Boolean {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + currentHeight
        }
    }

    override fun isPauseScreen(): Boolean = false
}
