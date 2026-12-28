package dev.astera.api.utils.render.font

import com.google.common.base.Preconditions
import com.mojang.blaze3d.font.GlyphInfo
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.blaze3d.vertex.VertexConsumer
import dev.astera.api.utils.render.WorldContext
import dev.astera.impl.modules.core.FontFunction
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font.DisplayMode
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.gui.font.TextRenderable
import net.minecraft.client.gui.font.glyphs.BakedGlyph
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import net.minecraft.resources.Identifier
import net.minecraft.util.FormattedCharSequence
import net.minecraft.util.StringDecomposer
import org.joml.Matrix4fc
import java.awt.Font
import java.io.Closeable
import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.Path
import java.util.IdentityHashMap
import java.util.LinkedHashMap
import java.util.Locale
import kotlin.io.path.extension
import kotlin.io.path.nameWithoutExtension

//switched to shader based font instead of bitmap.

class FontRenderer private constructor(
    private val loader: TtfFontLoader,
    private val requestedSize: Float,
    private val useSettingsOffsets: Boolean = true
) : Closeable {
    private val mc = Minecraft.getInstance()
    private val antiAliasedRenderTypes = IdentityHashMap<TtfGlyphAtlas, RenderType>()
    private val aliasedRenderTypes = IdentityHashMap<TtfGlyphAtlas, RenderType>()
    private val bakedGlyphs = HashMap<Int, BakedGlyph>()
    private val stringWidthCache = object : LinkedHashMap<String, Float>(WIDTH_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Float>): Boolean {
            return size > WIDTH_CACHE_SIZE
        }
    }
    private val autoOffset by lazy { AutoOffset.calculate(loader) }
    private var bakedGlyphRevision = Long.MIN_VALUE

    constructor(fonts: Array<Font>, size: Float, charsPerPage: Int = 256, padding: Int = 60) : this(
        createLoader(fonts.firstOrNull()),
        size
    ) {
        Preconditions.checkArgument(charsPerPage > 4, "Unreasonable charactersPerPage count")
        Preconditions.checkArgument(padding > 0, "paddingBetweenCharacters <= 0")
        Preconditions.checkArgument(fonts.isNotEmpty(), "fonts.length <= 0")
        Preconditions.checkArgument(size > 0, "size <= 0")
    }

    init {
        loader.renderScale = requestedSize / DEFAULT_SIZE
    }

    fun drawString(context: GuiGraphicsExtractor, text: String, x: Float, y: Float, color: Int, dropShadow: Boolean) {
        withFontReplacement(this) {
            context.text(mc.font, text, adjustedX(x).toInt(), adjustedY(y).toInt(), color, dropShadow)
        }
    }

    fun drawText(context: GuiGraphicsExtractor, text: FormattedCharSequence, x: Float, y: Float, color: Int, dropShadow: Boolean) {
        withFontReplacement(this) {
            context.text(mc.font, text, adjustedX(x).toInt(), adjustedY(y).toInt(), color, dropShadow)
        }
    }

    fun drawString(context: WorldContext, text: String, x: Float, y: Float, color: Int, dropShadow: Boolean) {
        drawText(context, Component.literal(text).visualOrderText, x, y, color, dropShadow)
    }

    fun drawText(context: WorldContext, text: FormattedCharSequence, x: Float, y: Float, color: Int, dropShadow: Boolean) {
        withFontReplacement(this) {
            context.renderQueue.order(0).submitText(
                context.matrix,
                adjustedX(x),
                adjustedY(y),
                text,
                dropShadow,
                DisplayMode.NORMAL,
                color,
                0,
                15728880,
                0
            )
        }
    }

    fun getTextWidth(text: String): Float {
        return stringWidthCache.getOrPut(text) {
            var width = 0.0f
            val stripped = stripControlCodes(text)
            var i = 0
            while (i < stripped.length) {
                val codepoint = stripped.codePointAt(i)
                i += Character.charCount(codepoint)
                width += advance(codepoint, Style.EMPTY, loader)
            }
            width
        }
    }

    fun getTextWidth(text: FormattedCharSequence): Float {
        val font = loader
        var width = 0.0f
        text.accept { _, style, codepoint ->
            width += advance(codepoint, style, font)
            true
        }
        return width
    }

    fun getTextWidth(text: FormattedText): Float {
        val font = loader
        var width = 0.0f
        StringDecomposer.iterateFormatted(text, Style.EMPTY) { _, style, codepoint ->
            width += advance(codepoint, style, font)
            true
        }
        return width
    }

    fun getHeight(): Float = loader.fontFile.fontHeight * minecraftScale(loader)

    fun getAutoXOffset(): Float = if (useSettingsOffsets) autoOffset.x else 0.0f

    fun getAutoYOffset(): Float = if (useSettingsOffsets) autoOffset.y else 0.0f

    fun createBakedGlyph(codepoint: Int): BakedGlyph? {
        if (codepoint < Character.MIN_CODE_POINT || codepoint > Character.MAX_CODE_POINT) return null
        if (bakedGlyphRevision != loader.glyphRevision) {
            bakedGlyphs.clear()
            bakedGlyphRevision = loader.glyphRevision
        }
        bakedGlyphs[codepoint]?.let { return it }
        if (Character.isWhitespace(codepoint)) {
            return AtlasBakedGlyph(codepoint, loader, null).also {
                bakedGlyphs[codepoint] = it
            }
        }

        loader.requestCodepoint(codepoint)
        val descriptor = loader.getGlyph(codepoint) ?: return null
        return AtlasBakedGlyph(codepoint, loader, descriptor).also {
            bakedGlyphs[codepoint] = it
        }
    }

    override fun close() {
        antiAliasedRenderTypes.clear()
        aliasedRenderTypes.clear()
        loader.destroy()
    }

    private fun adjustedX(x: Float): Float {
        return if (useSettingsOffsets && FontFunction.enabled) x + autoOffset.x else x
    }

    private fun adjustedY(y: Float): Float {
        return if (useSettingsOffsets && FontFunction.enabled) y + autoOffset.y else y
    }

    private fun renderType(atlas: TtfGlyphAtlas): RenderType {
        val renderTypes = if (FontFunction.antiAliasing.getValue()) antiAliasedRenderTypes else aliasedRenderTypes
        return renderTypes.computeIfAbsent(atlas) {
            dev.astera.api.utils.render.Layers.getTtfFontLayer(it)
        }
    }

    private class AtlasBakedGlyph(
        private val codepoint: Int,
        private val font: TtfFontLoader,
        private val descriptor: GlyphDescriptor?
    ) : BakedGlyph {
        private val info = object : GlyphInfo {
            override fun getAdvance(): Float = advance(codepoint, Style.EMPTY, font)
            override fun getBoldOffset(): Float = BOLD_OFFSET
            override fun getShadowOffset(): Float = SHADOW_OFFSET
        }

        override fun info(): GlyphInfo = info

        override fun createGlyph(
            x: Float,
            y: Float,
            color: Int,
            shadowColor: Int,
            style: Style,
            boldOffset: Float,
            shadowOffset: Float
        ): TextRenderable.Styled? {
            val glyph = descriptor ?: return null
            return GlyphInstance(this, glyph, x, y, color, shadowColor, style, boldOffset, shadowOffset)
        }

        fun renderType(): RenderType {
            val glyph = descriptor ?: error("Whitespace glyphs do not have render types")
            return FontUtils.fontRenderer?.renderType(glyph.atlas)
                ?: dev.astera.api.utils.render.Layers.getTtfFontLayer(glyph.atlas.textureId)
        }

        fun textureView(): GpuTextureView {
            val glyph = descriptor ?: error("Whitespace glyphs do not have textures")
            return glyph.atlas.textureView()
        }

        fun scale(): Float = minecraftScale(font)

        fun baselineY(y: Float): Float = y + font.fontFile.pixelAscent * scale()

        fun left(x: Float, style: Style): Float {
            val glyph = descriptor ?: return x
            var left = x + glyph.xOffset * scale()
            if (style.isItalic) left += minOf(italicShearTop(yTop(0.0f)), italicShearBottom(yBottom(0.0f)))
            if (style.isBold) left -= extraThickness(true)
            return left
        }

        fun top(y: Float): Float = descriptor?.let { yTop(y) } ?: y

        fun right(x: Float, hasShadow: Boolean, shadowOffset: Float, style: Style): Float {
            val glyph = descriptor ?: return x + info.getAdvance(style.isBold)
            var right = x + glyph.xOffset * scale() + glyph.width * scale()
            if (hasShadow) right += shadowOffset
            if (style.isBold) right += extraThickness(true)
            if (style.isItalic) right += maxOf(italicShearTop(yTop(0.0f)), italicShearBottom(yBottom(0.0f)))
            return right
        }

        fun bottom(y: Float, hasShadow: Boolean, shadowOffset: Float, style: Style): Float {
            var bottom = yBottom(y)
            if (hasShadow) bottom += shadowOffset
            if (style.isBold) bottom += extraThickness(true)
            return bottom
        }

        private fun yTop(y: Float): Float {
            val glyph = descriptor ?: return y
            return baselineY(y) + glyph.yOffset * scale()
        }

        private fun yBottom(y: Float): Float {
            val glyph = descriptor ?: return y
            return yTop(y) + glyph.height * scale()
        }
    }

    private data class GlyphInstance(
        private val glyph: AtlasBakedGlyph,
        private val descriptor: GlyphDescriptor,
        private val x: Float,
        private val y: Float,
        private val color: Int,
        private val shadowColor: Int,
        private val style: Style,
        private val boldOffset: Float,
        private val shadowOffset: Float
    ) : TextRenderable.Styled, AsteraTextRenderable {
        private fun hasShadow(): Boolean = shadowColor != 0

        override fun render(pose: Matrix4fc, buffer: VertexConsumer, packedLightCoords: Int, flat: Boolean) {
            val depth = if (hasShadow()) {
                renderGlyph(pose, buffer, shadowOffset, shadowOffset, 0.0f, shadowColor, style.isBold)
                if (flat) 0.0f else net.minecraft.client.gui.Font.SHADOW_DEPTH
            } else {
                0.0f
            }

            renderGlyph(pose, buffer, 0.0f, 0.0f, depth, color, style.isBold)
            if (style.isBold) {
                renderGlyph(pose, buffer, boldOffset, 0.0f, depth + if (flat) 0.0f else 0.001f, color, true)
            }
        }

        override fun renderType(displayMode: DisplayMode): RenderType = glyph.renderType()
        override fun style(): Style = style
        override fun textureView(): GpuTextureView = glyph.textureView()
        override fun `astera$sampler`() = descriptor.atlas.sampler()
        override fun guiPipeline(): GuiPipeline {
            return if (FontFunction.antiAliasing.getValue()) {
                GuiPipeline.of { dev.astera.api.utils.render.Pipelines.TTF_FONT_AA_PIPELINE }
            } else {
                GuiPipeline.of { dev.astera.api.utils.render.Pipelines.TTF_FONT_NO_AA_PIPELINE }
            }
        }
        override fun left(): Float = glyph.left(x, style)
        override fun top(): Float = glyph.top(y)
        override fun right(): Float = glyph.right(x, hasShadow(), shadowOffset, style)
        override fun activeRight(): Float = x + glyph.info().getAdvance(style.isBold)
        override fun bottom(): Float = glyph.bottom(y, hasShadow(), shadowOffset, style)

        private fun renderGlyph(
            pose: Matrix4fc,
            buffer: VertexConsumer,
            offsetX: Float,
            offsetY: Float,
            z: Float,
            color: Int,
            bold: Boolean
        ) {
            val scale = glyph.scale()
            val x0 = x + descriptor.xOffset * scale + offsetX
            val x1 = x0 + descriptor.width * scale
            val y0 = glyph.top(y) + offsetY
            val y1 = y0 + descriptor.height * scale
            val thickness = extraThickness(bold)
            val shearTop = if (style.isItalic) italicShearTop(y0 - y) else 0.0f
            val shearBottom = if (style.isItalic) italicShearBottom(y1 - y) else 0.0f
            val uv = descriptor.uv

            buffer.addVertex(pose, x0 + shearTop - thickness, y0 - thickness, z).setUv(uv.u0, uv.v0).setColor(color)
            buffer.addVertex(pose, x0 + shearBottom - thickness, y1 + thickness, z).setUv(uv.u0, uv.v1).setColor(color)
            buffer.addVertex(pose, x1 + shearBottom + thickness, y1 + thickness, z).setUv(uv.u1, uv.v1).setColor(color)
            buffer.addVertex(pose, x1 + shearTop + thickness, y0 - thickness, z).setUv(uv.u1, uv.v0).setColor(color)
        }
    }

    companion object {
        private const val DEFAULT_SIZE = 9.0f
        private const val VANILLA_LINE_HEIGHT = 9.0f
        private const val LETTER_SPACING = 0.0f
        private const val SPACE_WIDTH = 3.0f
        private const val BOLD_OFFSET = 0.45f
        private const val SHADOW_OFFSET = 0.45f
        private const val VANILLA_BASELINE = 7.0f
        private const val AUTO_Y_OFFSET_ADJUSTMENT = 0.20f
        private const val WIDTH_CACHE_SIZE = 1024
        private val ACTIVE_REPLACEMENT = ThreadLocal.withInitial<FontRenderer?> { null }
        private val DEFAULT_FONT_ID = Identifier.fromNamespaceAndPath("astera", "fonts/font.ttf")
        private var minecraftRenderer: FontRenderer? = null

        @JvmStatic
        fun isRenderingWithReplacement(): Boolean = ACTIVE_REPLACEMENT.get() != null

        @JvmStatic
        fun activeReplacementRenderer(): FontRenderer? = ACTIVE_REPLACEMENT.get()

        @JvmStatic
        fun minecraftRenderer(): FontRenderer? {
            minecraftRenderer?.let { return it }
            return try {
                FontRenderer(TtfFontLoader(DEFAULT_FONT_ID), DEFAULT_SIZE, useSettingsOffsets = false).also {
                    minecraftRenderer = it
                }
            } catch (_: RuntimeException) {
                null
            }
        }

        @JvmStatic
        fun stripControlCodes(text: String): String {
            val builder = StringBuilder(text.length)
            var i = 0
            while (i < text.length) {
                if (text[i] == '\u00A7' && i + 1 < text.length) {
                    i += 2
                    continue
                }
                builder.append(text[i])
                i++
            }
            return builder.toString()
        }

        private fun withFontReplacement(renderer: FontRenderer, draw: () -> Unit) {
            val previous = ACTIVE_REPLACEMENT.get()
            ACTIVE_REPLACEMENT.set(renderer)
            try {
                draw()
            } finally {
                ACTIVE_REPLACEMENT.set(previous)
            }
        }

        private fun createLoader(font: Font?): TtfFontLoader {
            val path = font?.let { FontPathResolver.resolve(it) }
            return try {
                if (path != null) TtfFontLoader(path) else TtfFontLoader(DEFAULT_FONT_ID)
            } catch (_: RuntimeException) {
                TtfFontLoader(DEFAULT_FONT_ID)
            }
        }

        private fun minecraftScale(font: TtfFontLoader): Float {
            return VANILLA_LINE_HEIGHT / font.fontFile.fontHeight * font.renderScale
        }

        private fun advance(codepoint: Int, style: Style, font: TtfFontLoader): Float {
            if (Character.isWhitespace(codepoint)) {
                return SPACE_WIDTH * font.renderScale + if (style.isBold) 1.0f else 0.0f
            }
            return font.getAdvance(codepoint) * minecraftScale(font) + LETTER_SPACING + if (style.isBold) 1.0f else 0.0f
        }

        private fun extraThickness(bold: Boolean): Float = if (bold) 0.06f else 0.0f
        private fun italicShearTop(glyphTopRelativeToTextY: Float): Float = 1.0f - 0.25f * glyphTopRelativeToTextY
        private fun italicShearBottom(glyphBottomRelativeToTextY: Float): Float = 1.0f - 0.25f * glyphBottomRelativeToTextY
    }

    private data class AutoOffset(
        val x: Float,
        val y: Float
    ) {
        companion object {
            fun calculate(font: TtfFontLoader): AutoOffset {
                val scale = minecraftScale(font)
                val baseline = font.fontFile.pixelAscent * scale
                return AutoOffset(
                    x = 0.0f,
                    y = VANILLA_BASELINE - baseline + AUTO_Y_OFFSET_ADJUSTMENT
                )
            }
        }
    }

    private object FontPathResolver {
        private val supportedExtensions = setOf("ttf", "otf", "ttc")
        private val systemFontLookup: Map<String, Path> by lazy { buildSystemFontLookup() }

        fun resolve(font: Font): Path? {
            val candidates = listOf(font.fontName, font.family, font.psName, font.name)
            for (candidate in candidates) {
                val path = resolve(candidate)
                if (path != null) return path
            }
            return null
        }

        private fun resolve(fontName: String?): Path? {
            if (fontName.isNullOrBlank()) return null
            val stripped = stripQuotes(fontName.trim())
            try {
                val directPath = resolveExistingFontPath(Path.of(stripped))
                if (directPath != null) return directPath
            } catch (_: InvalidPathException) {
            }
            return systemFontLookup[normalizeKey(stripped)]
        }

        private fun buildSystemFontLookup(): Map<String, Path> {
            val lookup = LinkedHashMap<String, Path>()
            for (directory in systemFontDirectories()) {
                if (!Files.isDirectory(directory)) continue
                try {
                    Files.walk(directory).use { paths ->
                        paths
                            .filter(Files::isRegularFile)
                            .filter { it.extension.lowercase(Locale.ROOT) in supportedExtensions }
                            .sorted(Comparator.comparing { it.toString().lowercase(Locale.ROOT) })
                            .forEach { register(lookup, it.toAbsolutePath().normalize()) }
                    }
                } catch (_: Exception) {
                }
            }
            return lookup
        }

        private fun register(lookup: MutableMap<String, Path>, path: Path) {
            put(lookup, path.fileName.toString(), path)
            put(lookup, path.nameWithoutExtension, path)
            try {
                for (font in Font.createFonts(path.toFile())) {
                    put(lookup, font.getFontName(Locale.ROOT), path)
                    put(lookup, font.getFamily(Locale.ROOT), path)
                    put(lookup, font.psName, path)
                }
            } catch (_: Exception) {
            }
        }

        private fun put(lookup: MutableMap<String, Path>, name: String?, path: Path) {
            val key = normalizeKey(name)
            if (key.isNotEmpty()) lookup.putIfAbsent(key, path)
        }

        private fun resolveExistingFontPath(path: Path): Path? {
            val normalized = path.normalize()
            if (Files.isRegularFile(normalized)) return normalized.toAbsolutePath().normalize()
            if (normalized.extension.lowercase(Locale.ROOT) in supportedExtensions) return null

            val parent = normalized.parent
            val fileName = normalized.fileName?.toString() ?: return null
            for (extension in supportedExtensions) {
                val candidate = parent?.resolve("$fileName.$extension") ?: Path.of("$fileName.$extension")
                if (Files.isRegularFile(candidate)) return candidate.toAbsolutePath().normalize()
            }
            return null
        }

        private fun systemFontDirectories(): Set<Path> {
            val directories = LinkedHashSet<Path>()
            val osName = System.getProperty("os.name", "").lowercase(Locale.ROOT)
            val userHome = System.getProperty("user.home")
            if (osName.contains("win")) {
                addDirectory(directories, System.getenv("WINDIR"), "Fonts")
                addDirectory(directories, System.getenv("SystemRoot"), "Fonts")
                addDirectory(directories, System.getenv("LOCALAPPDATA"), "Microsoft", "Windows", "Fonts")
            } else if (osName.contains("mac")) {
                addDirectory(directories, "/System/Library/Fonts")
                addDirectory(directories, "/Library/Fonts")
                addDirectory(directories, userHome, "Library", "Fonts")
            } else {
                addDirectory(directories, "/usr/share/fonts")
                addDirectory(directories, "/usr/local/share/fonts")
                addDirectory(directories, userHome, ".fonts")
                addDirectory(directories, userHome, ".local", "share", "fonts")
            }
            return directories
        }

        private fun addDirectory(directories: MutableSet<Path>, first: String?, vararg more: String) {
            if (first.isNullOrBlank()) return
            try {
                directories.add(Path.of(first, *more).toAbsolutePath().normalize())
            } catch (_: InvalidPathException) {
            }
        }

        private fun normalizeKey(name: String?): String {
            if (name == null) return ""
            val value = stripQuotes(name.trim())
            val extension = supportedExtensions.firstOrNull { value.lowercase(Locale.ROOT).endsWith(".$it") }
            val withoutExtension = if (extension == null) value else value.dropLast(extension.length + 1)
            return withoutExtension
                .replace("-", "")
                .replace("_", "")
                .replace(" ", "")
                .lowercase(Locale.ROOT)
        }

        private fun stripQuotes(value: String): String {
            val doubleQuoted = value.startsWith("\"") && value.endsWith("\"")
            val singleQuoted = value.startsWith("'") && value.endsWith("'")
            return if (value.length >= 2 && (doubleQuoted || singleQuoted)) value.substring(1, value.length - 1).trim() else value
        }
    }
}
