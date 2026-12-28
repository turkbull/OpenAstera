package dev.astera.api.utils.render.font

import dev.astera.api.utils.render.WorldContext
import dev.astera.impl.modules.core.FontFunction
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import net.minecraft.util.FormattedCharSequence
import java.awt.Color

object FontUtils {
    private const val RETIRED_RENDERER_TTL_NANOS = 2_000_000_000L
    private const val RETIRED_RENDERER_CLEANUP_INTERVAL_NANOS = 250_000_000L

    private val mc: Minecraft get() = Minecraft.getInstance()
    private val retiredRenderers = mutableListOf<RetiredRenderer>()
    private var nextRetiredRendererCleanupNanos = 0L

    @JvmField
    var fontRenderer: FontRenderer? = null

    @JvmStatic
    fun isGlobal(): Boolean {
        return FontFunction.enabled && FontFunction.global.getValue() && fontRenderer != null
    }

    @JvmStatic
    fun shouldReplaceMinecraftFont(): Boolean {
        closeExpiredRetiredRenderers()
        return FontRenderer.isRenderingWithReplacement() ||
            (FontFunction.enabled && FontFunction.global.getValue())
    }

    @JvmStatic
    fun replacementRenderer(): FontRenderer? {
        return FontRenderer.activeReplacementRenderer()
            ?: if (FontFunction.enabled && FontFunction.global.getValue()) FontRenderer.minecraftRenderer() else null
    }

    fun retireFontRenderer(renderer: FontRenderer?) {
        closeExpiredRetiredRenderers()
        if (renderer != null && renderer !== fontRenderer) {
            retiredRenderers.add(RetiredRenderer(renderer, System.nanoTime()))
        }
    }

    fun reset() {
        for (retired in retiredRenderers) {
            try {
                retired.renderer.close()
            } catch (_: Throwable) {
            }
        }
        retiredRenderers.clear()
    }

    private fun closeExpiredRetiredRenderers() {
        if (retiredRenderers.isEmpty()) return
        val now = System.nanoTime()
        if (now < nextRetiredRendererCleanupNanos) return

        nextRetiredRendererCleanupNanos = now + RETIRED_RENDERER_CLEANUP_INTERVAL_NANOS
        val iterator = retiredRenderers.iterator()
        while (iterator.hasNext()) {
            val retired = iterator.next()
            if (now - retired.retiredAtNanos >= RETIRED_RENDERER_TTL_NANOS) {
                retired.renderer.close()
                iterator.remove()
            }
        }
    }

    private data class RetiredRenderer(
        val renderer: FontRenderer,
        val retiredAtNanos: Long
    )

    @JvmStatic
    fun drawTextWithShadow(context: GuiGraphicsExtractor, text: String, x: Float, y: Float, color: Color) {
        drawTextWithShadow(context, text, x, y, color.rgb)
    }

    @JvmStatic
    fun drawTextWithShadow(context: GuiGraphicsExtractor, text: String, x: Float, y: Float, color: Int) {
        if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.drawString(context, text, x, y, color, true)
        } else {
            context.text(mc.font, text, x.toInt(), y.toInt(), color, true)
        }
    }

    @JvmStatic
    fun drawTextWithShadow(context: GuiGraphicsExtractor, text: FormattedCharSequence, x: Float, y: Float, color: Color) {
        drawTextWithShadow(context, text, x, y, color.rgb)
    }

    @JvmStatic
    fun drawTextWithShadow(context: GuiGraphicsExtractor, text: FormattedCharSequence, x: Float, y: Float, color: Int) {
        if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.drawText(context, text, x, y, color, true)
        } else {
            context.text(mc.font, text, x.toInt(), y.toInt(), color, true)
        }
    }

    @JvmStatic
    fun drawMinecraftTextWithShadow(context: GuiGraphicsExtractor, text: String, x: Float, y: Float, color: Color) {
        val renderer = FontRenderer.minecraftRenderer()
        if (renderer != null) {
            renderer.drawString(context, text, x, y, color.rgb, true)
        } else {
            context.text(mc.font, text, x.toInt(), y.toInt(), color.rgb, true)
        }
    }

    @JvmStatic
    fun drawMinecraftTextWithShadow(context: GuiGraphicsExtractor, text: FormattedCharSequence, x: Float, y: Float, color: Color) {
        val renderer = FontRenderer.minecraftRenderer()
        if (renderer != null) {
            renderer.drawText(context, text, x, y, color.rgb, true)
        } else {
            context.text(mc.font, text, x.toInt(), y.toInt(), color.rgb, true)
        }
    }

    @JvmStatic
    fun drawTextWithShadow(context: WorldContext, text: String, x: Float, y: Float, color: Color) {
        if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.drawString(context, text, x, y, color.rgb, true)
        } else {
            context.renderQueue.order(0).submitText(
                context.matrix, x, y, Component.literal(text).visualOrderText, true,
                net.minecraft.client.gui.Font.DisplayMode.NORMAL, color.rgb, 0, 15728880, 0
            )
        }
    }

    @JvmStatic
    fun drawTextWithShadow(context: WorldContext, text: FormattedCharSequence, x: Float, y: Float, color: Color) {
        if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.drawText(context, text, x, y, color.rgb, true)
        } else {
            context.renderQueue.order(0).submitText(
                context.matrix, x, y, text, true,
                net.minecraft.client.gui.Font.DisplayMode.NORMAL, color.rgb, 0, 15728880, 0
            )
        }
    }

    @JvmStatic
    fun drawText(context: GuiGraphicsExtractor, text: FormattedCharSequence, x: Float, y: Float, color: Color) {
        drawText(context, text, x, y, color.rgb)
    }

    @JvmStatic
    fun drawText(context: GuiGraphicsExtractor, text: FormattedCharSequence, x: Float, y: Float, color: Int) {
        if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.drawText(context, text, x, y, color, false)
        } else {
            context.text(mc.font, text, x.toInt(), y.toInt(), color, false)
        }
    }

    @JvmStatic
    fun drawText(context: GuiGraphicsExtractor, text: String, x: Float, y: Float, color: Color) {
        drawText(context, text, x, y, color.rgb)
    }

    @JvmStatic
    fun drawText(context: GuiGraphicsExtractor, text: String, x: Float, y: Float, color: Int) {
        if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.drawString(context, text, x, y, color, false)
        } else {
            context.text(mc.font, text, x.toInt(), y.toInt(), color, false)
        }
    }

    @JvmStatic
    fun drawMinecraftText(context: GuiGraphicsExtractor, text: String, x: Float, y: Float, color: Color) {
        val renderer = FontRenderer.minecraftRenderer()
        if (renderer != null) {
            renderer.drawString(context, text, x, y, color.rgb, false)
        } else {
            context.text(mc.font, text, x.toInt(), y.toInt(), color.rgb, false)
        }
    }

    @JvmStatic
    fun drawText(context: WorldContext, text: String, x: Float, y: Float, color: Color) {
        if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.drawString(context, text, x, y, color.rgb, false)
        } else {
            context.renderQueue.order(0).submitText(
                context.matrix, x, y, Component.literal(text).visualOrderText, false,
                net.minecraft.client.gui.Font.DisplayMode.NORMAL, color.rgb, 0, 15728880, 0
            )
        }
    }

    @JvmStatic
    fun drawText(context: WorldContext, text: FormattedCharSequence, x: Float, y: Float, color: Color) {
        if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.drawText(context, text, x, y, color.rgb, false)
        } else {
            context.renderQueue.order(0).submitText(
                context.matrix, x, y, text, false,
                net.minecraft.client.gui.Font.DisplayMode.NORMAL, color.rgb, 0, 15728880, 0
            )
        }
    }

    @JvmStatic
    fun drawCenteredTextWithShadow(context: GuiGraphicsExtractor, text: String, centerX: Int, y: Int, color: Color) {
        drawTextWithShadow(context, text, centerX - getWidth(text) / 2.0f, y - getHeight() / 2.0f, color)
    }

    @JvmStatic
    fun drawCenteredTextWithShadow(context: WorldContext, text: String, centerX: Int, y: Int, color: Color) {
        drawTextWithShadow(context, text, centerX - getWidth(text) / 2.0f, y - getHeight() / 2.0f, color)
    }

    @JvmStatic
    fun getShadowOffset(): Float {
        return if (FontFunction.enabled) FontFunction.shadowOffset.getValue().toFloat() else 0.5f
    }

    @JvmStatic
    fun getWidth(text: String): Int {
        return getWidthFloat(text).toInt()
    }

    @JvmStatic
    fun getWidthFloat(text: String): Float {
        return if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.getTextWidth(text)
        } else {
            mc.font.width(text).toFloat()
        }
    }

    @JvmStatic
    fun getWidth(text: FormattedCharSequence): Int {
        return getWidthFloat(text).toInt()
    }

    @JvmStatic
    fun getWidthFloat(text: FormattedCharSequence): Float {
        return if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.getTextWidth(text)
        } else {
            mc.font.width(text).toFloat()
        }
    }

    @JvmStatic
    fun getMinecraftWidthFloat(text: FormattedCharSequence): Float {
        return FontRenderer.minecraftRenderer()?.getTextWidth(text) ?: mc.font.width(text).toFloat()
    }

    @JvmStatic
    fun getMinecraftWidthFloat(text: String): Float {
        return FontRenderer.minecraftRenderer()?.getTextWidth(text) ?: mc.font.width(text).toFloat()
    }

    @JvmStatic
    fun getMinecraftHeight(): Float {
        return FontRenderer.minecraftRenderer()?.getHeight() ?: mc.font.lineHeight.toFloat()
    }

    @JvmStatic
    fun getHeight(): Float {
        return if (FontFunction.enabled && fontRenderer != null) {
            fontRenderer!!.getHeight()
        } else {
            mc.font.lineHeight.toFloat()
        }
    }
}
