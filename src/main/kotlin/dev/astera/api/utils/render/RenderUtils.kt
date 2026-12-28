@file:Suppress("INVISIBLE_REFERENCE", "INVISIBLE_MEMBER")

package dev.astera.api.utils.render

import dev.astera.api.utils.render.font.FontUtils
import net.minecraft.client.Minecraft
import net.sledge.mixin.accessors.GuiGraphicsExtractorAccessor
import net.sledge.mixin.accessors.ScissorStackAccessor
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.resources.Identifier
import java.awt.Color
import kotlin.math.ceil
import kotlin.math.floor

object RenderUtils {
    val mc: Minecraft get() = Minecraft.getInstance()

    fun drawRect(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, color: Int) {
        graphics.fill(x.toInt(), y.toInt(), (x + width).toInt(), (y + height).toInt(), color)
    }

    fun drawWaveGradientRect(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, color: Int) {
        if (width <= 0.0f || height <= 0.0f) return
        val base = Color(color, true)
        val alpha = if (base.alpha == 0 && color < 0) 255 else base.alpha
        if (alpha <= 0) return
        graphics.fillGradient(
            floor(x).toInt(),
            floor(y).toInt(),
            ceil(x + width).toInt(),
            ceil(y + height).toInt(),
            color,
            (color and 0x00FFFFFF) or (alpha shl 24)
        )
    }

    fun drawOutline(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, thickness: Float, color: Int) {
        if (width <= 0.0f || height <= 0.0f) return

        val left = floor(x).toInt()
        val top = floor(y).toInt()
        val right = ceil(x + width).toInt()
        val bottom = ceil(y + height).toInt()
        if (left >= right || top >= bottom) return

        val maxThickness = ((right - left).coerceAtMost(bottom - top) / 2).coerceAtLeast(1)
        val t = thickness.coerceAtLeast(1.0f).toInt().coerceAtMost(maxThickness)
        val renderState = (graphics as GuiGraphicsExtractorAccessor).astera_getGuiRenderState()
        renderState.addGuiElement(GuiOutlineRenderState(graphics.pose(), left, top, right, bottom, t, color))
    }

    fun drawWaveGradientOutline(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, thickness: Float, color: Int) {
        drawOutline(graphics, x, y, width, height, thickness, color)
    }

    fun drawText(graphics: GuiGraphicsExtractor, text: String, x: Float, y: Float, color: Int, shadow: Boolean = true) {
        if (shadow) {
            FontUtils.drawTextWithShadow(graphics, text, x, y, Color(color, true))
        } else {
            FontUtils.drawText(graphics, text, x, y, Color(color, true))
        }
    }

    fun drawTexture(
        graphics: GuiGraphicsExtractor,
        texture: Identifier,
        x: Int,
        y: Int,
        width: Float,
        height: Float,
        texW: Float = width,
        texH: Float = height
    ) {
        val destW = width.toInt().coerceAtLeast(1)
        val destH = height.toInt().coerceAtLeast(1)
        val srcW = texW.toInt().coerceAtLeast(1)
        val srcH = texH.toInt().coerceAtLeast(1)
        graphics.blit(
            GuiPipeline.TEXTURED,
            texture,
            x,
            y,
            0f,
            0f,
            destW,
            destH,
            srcW,
            srcH,
            srcW,
            srcH
        )
    }

    fun drawSubTexture(
        graphics: GuiGraphicsExtractor,
        texture: Identifier,
        x: Int,
        y: Int,
        width: Float,
        height: Float,
        uPx: Float,
        vPx: Float,
        srcRegionW: Float,
        srcRegionH: Float,
        texTotalW: Int = 1000,
        texTotalH: Int = 1000
    ) {
        val destW = width.toInt().coerceAtLeast(1)
        val destH = height.toInt().coerceAtLeast(1)
        val regionW = srcRegionW.toInt().coerceAtLeast(1)
        val regionH = srcRegionH.toInt().coerceAtLeast(1)
        graphics.blit(
            GuiPipeline.TEXTURED,
            texture,
            x,
            y,
            uPx,
            vPx,
            destW,
            destH,
            regionW,
            regionH,
            texTotalW,
            texTotalH
        )
    }

    fun drawRoundedRect(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, radius: Float, color: Int) {
        // Simple simulated rounded rect using multiple fill calls
        val r = radius.coerceAtMost(width / 2f).coerceAtMost(height / 2f)
        drawRect(graphics, x + r, y, width - r * 2f, height, color)
        drawRect(graphics, x, y + r, r, height - r * 2f, color)
        drawRect(graphics, x + width - r, y + r, r, height - r * 2f, color)
        
        // Corners (simulated with smaller rects)
        drawRect(graphics, x + r / 2f, y + r / 4f, r / 2f, r / 4f, color)
        drawRect(graphics, x + width - r, y + r / 4f, r / 2f, r / 4f, color)
        drawRect(graphics, x + r / 2f, y + height - r / 2f, r / 2f, r / 4f, color)
        drawRect(graphics, x + width - r, y + height - r / 2f, r / 2f, r / 4f, color)
    }

    fun getTextWidth(text: String): Int = FontUtils.getWidth(text)

    fun getTextWidthFloat(text: String): Float = FontUtils.getWidthFloat(text)

    fun getTextHeight(): Float = FontUtils.getHeight()

    fun drawGradientRect(graphics: GuiGraphicsExtractor, x: Float, y: Float, width: Float, height: Float, startColor: Int, endColor: Int, vertical: Boolean) {
        graphics.fillGradient(x.toInt(), y.toInt(), (x + width).toInt(), (y + height).toInt(), startColor, endColor)
    }

    fun drawFourCornerGradient(
        graphics: GuiGraphicsExtractor,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        topLeftColor: Int,
        topRightColor: Int,
        bottomRightColor: Int,
        bottomLeftColor: Int
    ) {
        if (width <= 0f || height <= 0f) return
        val accessor = graphics as GuiGraphicsExtractorAccessor
        accessor.astera_getGuiRenderState().addGuiElement(
            GuiGradientRenderState(
                graphics.pose(), x, y, x + width, y + height,
                topLeftColor, topRightColor, bottomRightColor, bottomLeftColor,
                (accessor.astera_getScissorStack() as ScissorStackAccessor).astera_peek()
            )
        )
    }

    fun getMainColor(offset: Int = 0): Int {
        return dev.astera.impl.modules.core.ColorsFunction.getColor(offset)
    }

    fun getMainColor(offset: Int, alpha: Int): Int {
        return dev.astera.impl.modules.core.ColorsFunction.getColor(offset, alpha)
    }

    fun getStaticMainColor(): Int {
        return dev.astera.impl.modules.core.ColorsFunction.getStaticColor()
    }

    fun getStaticMainColor(alpha: Int): Int {
        return dev.astera.impl.modules.core.ColorsFunction.getStaticColor(alpha)
    }

    fun drawGradientText(
        graphics: GuiGraphicsExtractor,
        text: String,
        x: Float,
        y: Float,
        offsetSeed: Int = y.toInt(),
        shadow: Boolean = true,
        alpha: Int = 255
    ) {
        if (text.isEmpty()) return

        val component = Component.empty()
        var advance = 0f
        var index = 0
        while (index < text.length) {
            val codepoint = text.codePointAt(index)
            val glyph = String(Character.toChars(codepoint))
            val color = getMainColor(offsetSeed + advance.toInt(), alpha)
            component.append(Component.literal(glyph).withStyle(Style.EMPTY.withColor(color and 0x00FFFFFF)))
            advance += FontUtils.getWidthFloat(glyph)
            index += Character.charCount(codepoint)
        }

        if (shadow) {
            FontUtils.drawTextWithShadow(graphics, component.visualOrderText, x, y, Color(255, 255, 255, alpha.coerceIn(0, 255)))
        } else {
            FontUtils.drawText(graphics, component.visualOrderText, x, y, Color(255, 255, 255, alpha.coerceIn(0, 255)))
        }
    }

    fun getRainbow(speed: Int, offset: Int, saturation: Float, brightness: Float): Int {
        val hue = ((System.currentTimeMillis() + offset) % speed).toFloat() / speed
        return Color.getHSBColor(hue, saturation, brightness).rgb
    }

}
