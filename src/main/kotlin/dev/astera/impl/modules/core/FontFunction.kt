package dev.astera.impl.modules.core

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.Category
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.core.StringConfigs
import dev.astera.api.event.EventBus
import dev.astera.api.utils.render.font.FontRenderer
import dev.astera.api.utils.render.font.FontUtils
import dev.astera.api.utils.render.font.TtfFontLoader
import java.awt.Font
import java.awt.GraphicsEnvironment
import java.util.Locale

object FontFunction : Module("Font", "Custom font renderer.", Category.CORE, 0, true) {

    enum class FontStyle { Plain, Bold, Italic, BoldItalic }

    val fontName = StringConfigs("Font", "System font family name", "Tahoma")
    val size = NumberConfigs("Size", "Font size", 18.0, 8.0, 48.0, 1)
    val style = EnumConfigs("Style", "Font style", FontStyle.Plain)
    val shadowOffset = NumberConfigs("Shadow-Offset", "Shadow offset", 0.5, -2.0, 2.0, 1)
    val antiAliasing = BooleanConfigs("Font Anti-Aliasing", "Smooth custom font glyph edges", true)
    val glyphsPerFrame = NumberConfigs("Font Glyphs Per Frame", "Maximum font glyph uploads per frame", 8.0, 1.0, 64.0, 0)
    val global = BooleanConfigs("Global", "Use custom font globally", false)
    private var rendererLevel: Any? = null

    init {
        registerSettings(fontName, size, style, shadowOffset, antiAliasing, glyphsPerFrame, global)
        listOf(fontName, size, style).forEach { setting ->
            setting.onChanged {
                if (enabled) {
                    updateFontRenderer()
                }
            }
        }
        glyphsPerFrame.onChanged { applyGlyphUploadBudget() }
        applyGlyphUploadBudget()
        // Font starts enabled, so it never goes through Module.enable(); subscribe here so onTick runs.
        EventBus.subscribe(this)
    }

    override fun onEnable() {
        updateFontRenderer()
    }

    override fun onDisable() {
        val previousRenderer = FontUtils.fontRenderer
        FontUtils.fontRenderer = null
        rendererLevel = null
        FontUtils.retireFontRenderer(previousRenderer)
    }

    override fun onTick() {
        val level = mc.level ?: return
        if (FontUtils.fontRenderer == null || rendererLevel !== level) {
            updateFontRenderer()
        }
    }

    fun updateFontRenderer() {
        val previousRenderer = FontUtils.fontRenderer
        applyGlyphUploadBudget()

        val fontStyle = when (style.getValue()) {
            FontStyle.Bold -> Font.BOLD
            FontStyle.Italic -> Font.ITALIC
            FontStyle.BoldItalic -> Font.BOLD or Font.ITALIC
            else -> Font.PLAIN
        }
        try {
            FontUtils.fontRenderer = FontRenderer(
                arrayOf(Font(resolveFontFamily(fontName.getValue()), fontStyle, size.getValue().toInt())),
                size.getValue().toFloat() / 2.0f
            )
            rendererLevel = mc.level
            FontUtils.retireFontRenderer(previousRenderer)
        } catch (t: Throwable) {
            t.printStackTrace()
        }
    }

    fun currentAutoXOffset(): Float {
        return FontUtils.fontRenderer?.getAutoXOffset() ?: 0.0f
    }

    fun currentAutoYOffset(): Float {
        return FontUtils.fontRenderer?.getAutoYOffset() ?: 0.0f
    }

    private fun applyGlyphUploadBudget() {
        TtfFontLoader.maxGlyphUploadsPerFrame = glyphsPerFrame.getValue().toInt()
    }

    private fun resolveFontFamily(requestedName: String): String {
        val normalizedName = requestedName.trim()
        if (normalizedName.isEmpty()) return Font.SANS_SERIF

        val logicalFont = logicalFonts.firstOrNull { it.equals(normalizedName, ignoreCase = true) }
        if (logicalFont != null) return logicalFont

        val requestedKey = normalizedName.lowercase(Locale.ROOT)
        return availableFontFamilies.firstOrNull { it.lowercase(Locale.ROOT) == requestedKey } ?: Font.SANS_SERIF
    }

    private val availableFontFamilies: Array<String> by lazy {
        GraphicsEnvironment.getLocalGraphicsEnvironment().availableFontFamilyNames
    }

    private val logicalFonts = setOf(
        Font.DIALOG,
        Font.DIALOG_INPUT,
        Font.MONOSPACED,
        Font.SANS_SERIF,
        Font.SERIF
    )
}
