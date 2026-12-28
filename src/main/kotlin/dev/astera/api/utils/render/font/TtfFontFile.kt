package dev.astera.api.utils.render.font

import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import org.lwjgl.stb.STBTTFontinfo
import org.lwjgl.stb.STBTruetype
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path

class TtfFontFile private constructor(
    private val fontData: ByteBuffer,
    totalHeight: Int,
    private val padding: Int,
    debugName: String
) {
    private val fontInfo: STBTTFontinfo = STBTTFontinfo.create()
    val scale: Float
    val pixelAscent: Int
    val fontHeight: Int

    constructor(ttfFile: Identifier, totalHeight: Int = DEFAULT_TOTAL_HEIGHT, padding: Int = DEFAULT_PADDING) :
        this(loadResource(ttfFile), totalHeight, padding, ttfFile.toString())

    constructor(ttfFile: Path, totalHeight: Int = DEFAULT_TOTAL_HEIGHT, padding: Int = DEFAULT_PADDING) :
        this(loadFile(ttfFile), totalHeight, padding, ttfFile.toString())

    init {
        if (!STBTruetype.stbtt_InitFont(fontInfo, fontData)) {
            MemoryUtil.memFree(fontData)
            throw IllegalStateException("STB TrueType failed to load font: $debugName")
        }

        scale = STBTruetype.stbtt_ScaleForPixelHeight(fontInfo, (totalHeight - padding * 2).toFloat())

        MemoryStack.stackPush().use { stack ->
            val ascent = stack.callocInt(1)
            val descent = stack.callocInt(1)
            val lineGap = stack.mallocInt(1)
            STBTruetype.stbtt_GetFontVMetrics(fontInfo, ascent, descent, lineGap)
            pixelAscent = (ascent.get(0) * scale).toInt()
            fontHeight = ((ascent.get(0) - descent.get(0) + lineGap.get(0)) * scale).toInt()
        }
    }

    @Synchronized
    fun generateGlyph(codepoint: Int): TtfGlyph {
        val glyphIndex = STBTruetype.stbtt_FindGlyphIndex(fontInfo, codepoint)
        val onEdgeValue: Byte = 128.toByte()
        val pixelDistanceScale = onEdgeValue.toFloat() / padding.toFloat()

        MemoryStack.stackPush().use { stack ->
            val width = stack.callocInt(1)
            val height = stack.callocInt(1)
            val xOffset = stack.callocInt(1)
            val yOffset = stack.callocInt(1)

            val pixels = STBTruetype.stbtt_GetGlyphSDF(
                fontInfo,
                scale,
                glyphIndex,
                padding,
                onEdgeValue,
                pixelDistanceScale,
                width,
                height,
                xOffset,
                yOffset
            )

            val advance = stack.callocInt(1)
            val leftSideBearing = stack.callocInt(1)
            STBTruetype.stbtt_GetGlyphHMetrics(fontInfo, glyphIndex, advance, leftSideBearing)

            return TtfGlyph(
                pixels,
                width.get(0),
                height.get(0),
                xOffset.get(0),
                yOffset.get(0),
                (advance.get(0) * scale).toInt()
            )
        }
    }

    @Synchronized
    fun getAdvance(codepoint: Int): Int {
        val glyphIndex = STBTruetype.stbtt_FindGlyphIndex(fontInfo, codepoint)
        MemoryStack.stackPush().use { stack ->
            val advance = stack.callocInt(1)
            val leftSideBearing = stack.callocInt(1)
            STBTruetype.stbtt_GetGlyphHMetrics(fontInfo, glyphIndex, advance, leftSideBearing)
            return (advance.get(0) * scale).toInt()
        }
    }

    fun destroy() {
        MemoryUtil.memFree(fontData)
    }

    companion object {
        const val DEFAULT_TOTAL_HEIGHT = 48
        const val DEFAULT_PADDING = 4

        private fun loadResource(identifier: Identifier): ByteBuffer {
            val resourceManager: net.minecraft.server.packs.resources.ResourceManager? = Minecraft.getInstance().resourceManager
            if (resourceManager != null) {
                val resource = resourceManager.getResource(identifier).orElse(null)
                if (resource != null) {
                    resource.open().use { input ->
                        return allocate(input.readAllBytes())
                    }
                }
            }
            val resourcePath = "assets/" + identifier.namespace + "/" + identifier.path
            val stream = TtfFontFile::class.java.classLoader.getResourceAsStream(resourcePath)
                ?: Thread.currentThread().contextClassLoader?.getResourceAsStream(resourcePath)
            if (stream != null) {
                stream.use { input ->
                    return allocate(input.readAllBytes())
                }
            }
            throw IllegalArgumentException("Missing font resource: $identifier")
        }

        private fun loadFile(path: Path): ByteBuffer = allocate(Files.readAllBytes(path))

        private fun allocate(bytes: ByteArray): ByteBuffer {
            val buffer = MemoryUtil.memAlloc(bytes.size)
            buffer.put(bytes)
            buffer.flip()
            return buffer
        }
    }
}
