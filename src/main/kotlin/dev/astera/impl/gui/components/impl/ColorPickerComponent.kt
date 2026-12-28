package dev.astera.impl.gui.components.impl

import dev.astera.api.core.ColorConfigs
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.gui.UI_PANEL
import dev.astera.impl.gui.components.Component
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color
import kotlin.math.ceil
import kotlin.math.roundToInt

class ColorPickerComponent(
    val setting: ColorConfigs,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    private val fadeWithPanel: Boolean = true
) : Component(x, y, width, height) {
    var expanded = false
    private var hue = 0f
    private var saturation = 0f
    private var brightness = 0f
    private var alpha = 1f
    private var observedColor = setting.getValue()
    private var dragging: DragTarget? = null
    private var copyFeedbackUntil = 0L
    private var pasteFeedbackUntil = 0L
    private var invalidPaste = false

    private enum class DragTarget { SATURATION_BRIGHTNESS, HUE, ALPHA }

    private val left get() = x + PADDING
    private val size get() = (width - PADDING * 2).coerceAtLeast(1f)
    private val squareY get() = y + height + GAP
    private val hueY get() = squareY + size + GAP
    private val alphaY get() = hueY + SLIDER_HEIGHT + GAP
    private val actionsY get() = (if (setting.hasAlpha) alphaY else hueY) + SLIDER_HEIGHT + GAP
    private val syncY get() = actionsY + ROW_HEIGHT + GAP
    private val rainbowY get() = syncY + ROW_HEIGHT + GAP

    init {
        syncFromSetting()
    }

    override fun draw(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        if (!expanded) dragging = null
        if (setting.getValue() != observedColor) syncFromSetting()
        if (expanded) updateDrag(mouseX.toDouble(), mouseY.toDouble())

        val background = if (fadeWithPanel) UI_PANEL.getDetailBgColor(20, 20, 20, 180) else Color(25, 25, 25, 180).rgb
        RenderUtils.drawRect(graphics, x, y, width, getFullHeight(), background)
        RenderUtils.drawText(graphics, setting.name, x + 3f, y + height / 2f - 4f, fade(-1))
        val previewX = x + width - 12f
        val previewY = y + height / 2f - 4f
        checkerboard(graphics, previewX, previewY, 8f, 8f)
        RenderUtils.drawRect(graphics, previewX, previewY, 8f, 8f, fade(setting.getColor()))
        if (!expanded) return

        drawSquare(graphics)
        drawHueSlider(graphics)
        if (setting.hasAlpha) drawAlphaSlider(graphics)

        val now = System.currentTimeMillis()
        val halfWidth = (size - GAP) / 2f
        drawButton(graphics, left, actionsY, halfWidth, if (now < copyFeedbackUntil) "Copied" else "Copy")
        val pasteLabel = if (now >= pasteFeedbackUntil) "Paste" else if (invalidPaste) "Invalid" else "Pasted"
        drawButton(graphics, left + halfWidth + GAP, actionsY, halfWidth, pasteLabel)
        drawButton(graphics, left, syncY, size, "Sync", setting.isSync)
        drawButton(graphics, left, rainbowY, size, "Rainbow", setting.isRainbow)
    }

    private fun drawSquare(graphics: GuiGraphicsExtractor) {
        val hueColor = fade(Color.HSBtoRGB(hue, 1f, 1f))
        val black = fade(Color.BLACK.rgb)
        RenderUtils.drawFourCornerGradient(
            graphics, left, squareY, size, size,
            fade(Color.WHITE.rgb), hueColor, black, black
        )
        val markerX = left + saturation * (size - 1f)
        val markerY = squareY + (1f - brightness) * (size - 1f)
        val selected = Color(Color.HSBtoRGB(hue, saturation, brightness))
        val luminance = (selected.red * 0.2126f + selected.green * 0.7152f + selected.blue * 0.0722f) / 255f
        val outline = if (luminance > 0.5f) Color.BLACK.rgb else Color.WHITE.rgb
        RenderUtils.drawRect(graphics, markerX - 2f, markerY - 2f, 5f, 5f, fade(outline))
        RenderUtils.drawRect(graphics, markerX - 1f, markerY - 1f, 3f, 3f, fade(selected.rgb))
    }

    private fun drawHueSlider(graphics: GuiGraphicsExtractor) {
        val segmentWidth = size / HUE_COLORS.size
        for (index in 1 until HUE_COLORS.size) {
            val segmentStart = segmentWidth * (index - 1)
            val segmentEnd = if (index == HUE_COLORS.lastIndex) size else segmentWidth * index
            val startColor = fade(HUE_COLORS[index - 1])
            val endColor = fade(HUE_COLORS[index])
            RenderUtils.drawFourCornerGradient(
                graphics, left + segmentStart, hueY, segmentEnd - segmentStart, SLIDER_HEIGHT,
                startColor, endColor, endColor, startColor
            )
        }
        drawSliderMarker(graphics, hueY, hue)
    }

    private fun drawAlphaSlider(graphics: GuiGraphicsExtractor) {
        checkerboard(graphics, left, alphaY, size, SLIDER_HEIGHT)
        val rgb = Color.HSBtoRGB(hue, saturation, brightness) and 0xFFFFFF
        val opaque = fade(rgb or (0xFF shl 24))
        val transparent = fade(rgb)
        RenderUtils.drawFourCornerGradient(
            graphics, left, alphaY, size, SLIDER_HEIGHT,
            opaque, transparent, transparent, opaque
        )
        drawSliderMarker(graphics, alphaY, 1f - alpha)
    }

    private fun drawSliderMarker(graphics: GuiGraphicsExtractor, top: Float, progress: Float) {
        val markerX = left + progress * (size - 1f)
        RenderUtils.drawRect(graphics, markerX - 1f, top - 1f, 3f, SLIDER_HEIGHT + 2f, fade(RenderUtils.getStaticMainColor()))
        RenderUtils.drawRect(graphics, markerX, top, 1f, SLIDER_HEIGHT, fade(-1))
    }

    private fun checkerboard(graphics: GuiGraphicsExtractor, left: Float, top: Float, width: Float, height: Float) {
        for (row in 0 until ceil(height / CHECKER_SIZE).toInt()) {
            for (column in 0 until ceil(width / CHECKER_SIZE).toInt()) {
                val color = if ((row + column) % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF999999.toInt()
                RenderUtils.drawRect(graphics, left + column * CHECKER_SIZE, top + row * CHECKER_SIZE,
                    minOf(CHECKER_SIZE, width - column * CHECKER_SIZE),
                    minOf(CHECKER_SIZE, height - row * CHECKER_SIZE), fade(color))
            }
        }
    }

    private fun drawButton(graphics: GuiGraphicsExtractor, left: Float, top: Float, width: Float, label: String, active: Boolean = false) {
        val color = if (active) RenderUtils.getStaticMainColor() else Color(40, 40, 40).rgb
        RenderUtils.drawRect(graphics, left, top, width, ROW_HEIGHT, fade(color))
        RenderUtils.drawText(graphics, label, left + (width - RenderUtils.getTextWidth(label)) / 2f,
            top + (ROW_HEIGHT - 8f) / 2f, fade(-1), false)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (isHovered(mouseX, mouseY) && (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT)) {
            expanded = !expanded
            dragging = null
            syncFromSetting()
            return true
        }
        if (!expanded || button != InputConstants.MOUSE_BUTTON_LEFT) return false
        dragging = when {
            inside(mouseX, mouseY, left, squareY, size, size) -> DragTarget.SATURATION_BRIGHTNESS
            inside(mouseX, mouseY, left, hueY, size, SLIDER_HEIGHT) -> DragTarget.HUE
            setting.hasAlpha && inside(mouseX, mouseY, left, alphaY, size, SLIDER_HEIGHT) -> DragTarget.ALPHA
            else -> null
        }
        if (dragging != null) {
            updateDrag(mouseX, mouseY)
            return true
        }
        val halfWidth = (size - GAP) / 2f
        when {
            inside(mouseX, mouseY, left, actionsY, halfWidth, ROW_HEIGHT) -> {
                RenderUtils.mc.keyboardHandler.setClipboard(formatColorHex(setting.getColor()))
                copyFeedbackUntil = System.currentTimeMillis() + FEEDBACK_DURATION
            }
            inside(mouseX, mouseY, left + halfWidth + GAP, actionsY, halfWidth, ROW_HEIGHT) -> pasteColor()
            inside(mouseX, mouseY, left, syncY, size, ROW_HEIGHT) -> {
                setting.isSync = !setting.isSync
                if (setting.isSync) setting.isRainbow = false
            }
            inside(mouseX, mouseY, left, rainbowY, size, ROW_HEIGHT) -> {
                setting.isRainbow = !setting.isRainbow
                if (setting.isRainbow) setting.isSync = false
            }
            else -> return false
        }
        return true
    }

    private fun updateDrag(mouseX: Double, mouseY: Double) {
        val target = dragging ?: return
        val progressX = ((mouseX - left) / (size - 1f).coerceAtLeast(1f)).toFloat().coerceIn(0f, 1f)
        when (target) {
            DragTarget.SATURATION_BRIGHTNESS -> {
                saturation = progressX
                brightness = 1f - ((mouseY - squareY) / (size - 1f).coerceAtLeast(1f)).toFloat().coerceIn(0f, 1f)
            }
            DragTarget.HUE -> hue = progressX
            DragTarget.ALPHA -> alpha = 1f - progressX
        }
        if (target != DragTarget.ALPHA) {
            setting.isRainbow = false
            setting.isSync = false
        }
        val rgb = if (target == DragTarget.ALPHA) setting.getValue() and 0xFFFFFF else Color.HSBtoRGB(hue, saturation, brightness) and 0xFFFFFF
        val opacity = if (setting.hasAlpha) (alpha * 255f).roundToInt() else 255
        setting.setValue(rgb or (opacity shl 24))
        observedColor = setting.getValue()
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false
        val wasDragging = dragging != null
        if (wasDragging) updateDrag(mouseX, mouseY)
        dragging = null
        return wasDragging
    }

    fun getFullHeight(): Float = if (expanded) rainbowY + ROW_HEIGHT + GAP - y else height

    private fun syncFromSetting() {
        observedColor = setting.getValue()
        val color = Color(observedColor, true)
        val hsb = Color.RGBtoHSB(color.red, color.green, color.blue, null)
        hue = hsb[0]
        saturation = hsb[1]
        brightness = hsb[2]
        alpha = if (setting.hasAlpha) color.alpha / 255f else 1f
    }

    private fun pasteColor() {
        val parsed = parseColorHex(RenderUtils.mc.keyboardHandler.getClipboard())
        invalidPaste = parsed == null
        pasteFeedbackUntil = System.currentTimeMillis() + FEEDBACK_DURATION
        if (parsed == null) return
        setting.setValue(parsed)
        setting.isSync = false
        setting.isRainbow = false
        syncFromSetting()
    }

    private fun formatColorHex(color: Int): String {
        val rgb = color and 0xFFFFFF
        return if (setting.hasAlpha) "#%06X%02X".format(rgb, (color ushr 24) and 0xFF) else "#%06X".format(rgb)
    }

    private fun parseColorHex(input: String): Int? {
        val hex = input.trim().removePrefix("#")
        if ((hex.length != 6 && hex.length != 8) || hex.any { it.digitToIntOrNull(16) == null }) return null
        val value = hex.toLongOrNull(16) ?: return null
        val rgb = if (hex.length == 8) (value ushr 8).toInt() else value.toInt()
        val opacity = when {
            !setting.hasAlpha -> 255
            hex.length == 8 -> (value and 0xFF).toInt()
            else -> (setting.getValue() ushr 24) and 0xFF
        }
        return rgb or (opacity shl 24)
    }

    private fun fade(color: Int): Int = if (fadeWithPanel) UI_PANEL.fade(color) else color

    private fun inside(mouseX: Double, mouseY: Double, left: Float, top: Float, width: Float, height: Float): Boolean =
        mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < top + height

    private companion object {
        val HUE_COLORS = intArrayOf(
            0xFFFF0000.toInt(), 0xFFFFFF00.toInt(), 0xFF00FF00.toInt(), 0xFF00FFFF.toInt(),
            0xFF0000FF.toInt(), 0xFFFF00FF.toInt(), 0xFFFF0000.toInt()
        )
        const val PADDING = 5f
        const val GAP = 5f
        const val SLIDER_HEIGHT = 6f
        const val ROW_HEIGHT = 14f
        const val CHECKER_SIZE = 4f
        const val FEEDBACK_DURATION = 1000L
    }
}
