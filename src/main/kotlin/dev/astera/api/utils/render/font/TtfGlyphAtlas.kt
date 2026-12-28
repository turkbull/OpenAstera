package dev.astera.api.utils.render.font

import com.mojang.renderpearl.api.GpuFormat
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.textures.AddressMode
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import net.minecraft.client.renderer.texture.ExternalTextureProvider
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import dev.astera.api.utils.render.AsteraTexture
import org.lwjgl.stb.STBTruetype
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer
import java.util.OptionalDouble
import java.util.concurrent.atomic.AtomicInteger

class TtfGlyphAtlas {
    val textureId: Identifier = Identifier.fromNamespaceAndPath("astera", "ttf_atlas/${NEXT_TEXTURE_ID.getAndIncrement()}")
    private val texture: AsteraTexture

    private var currentX = 0
    private var currentY = 0
    private var currentRowHeight = 0

    init {
        val gpuTexture = RenderSystem.getDevice().createTexture(
            { "OpenAstera-TtfGlyphAtlas" },
            GpuTexture.USAGE_TEXTURE_BINDING or GpuTexture.USAGE_COPY_DST,
            GpuFormat.R8_UNORM,
            SIZE,
            SIZE,
            1,
            1
        )
        val textureView = RenderSystem.getDevice().createTextureView(gpuTexture)
        val sampler = RenderSystem.getDevice().createSampler(
            AddressMode.CLAMP_TO_EDGE,
            AddressMode.CLAMP_TO_EDGE,
            FilterMode.LINEAR,
            FilterMode.LINEAR,
            1,
            OptionalDouble.empty()
        )

        texture = AsteraTexture(gpuTexture, textureView, sampler)
        fillTextureWithTransparentDistance(gpuTexture)
        Minecraft.getInstance().textureManager.registerProvider(
            textureId,
            ExternalTextureProvider(texture, ExternalTextureProvider.Dumper { _, _ -> })
        )
    }

    fun textureView() = texture.textureView()
    fun sampler(): GpuSampler = texture.sampler()

    fun appendGlyph(glyph: TtfGlyph): GlyphUv? {
        val glyphData = glyph.glyphData ?: return null
        if (glyph.width <= 0 || glyph.height <= 0) return null

        val cellWidth = glyph.width + GLYPH_GUTTER * 2
        val cellHeight = glyph.height + GLYPH_GUTTER * 2

        if (currentX + cellWidth >= SIZE) {
            currentX = 0
            currentY += currentRowHeight
            currentRowHeight = 0
        }
        if (currentY + cellHeight >= SIZE) return null

        val glyphX = currentX + GLYPH_GUTTER
        val glyphY = currentY + GLYPH_GUTTER
        uploadGlyph(glyphData, glyphX, glyphY, glyph.width, glyph.height)

        val uv = GlyphUv(
            glyphX.toFloat() / SIZE.toFloat(),
            glyphY.toFloat() / SIZE.toFloat(),
            (glyphX + glyph.width).toFloat() / SIZE.toFloat(),
            (glyphY + glyph.height).toFloat() / SIZE.toFloat()
        )

        currentX += cellWidth
        currentRowHeight = maxOf(currentRowHeight, cellHeight)
        return uv
    }

    fun destroy() {
        try {
            Minecraft.getInstance().textureManager.release(textureId)
            texture.close()
        } catch (_: Throwable) {
        }
    }

    private fun fillTextureWithTransparentDistance(texture: GpuTexture) {
        val transparent = MemoryUtil.memAlloc(SIZE * SIZE)
        try {
            MemoryUtil.memSet(MemoryUtil.memAddress(transparent), 0xFF, (SIZE * SIZE).toLong())
            uploadTexture(texture, transparent, 0, 0, SIZE, SIZE)
        } finally {
            MemoryUtil.memFree(transparent)
        }
    }

    private fun uploadGlyph(glyphData: ByteBuffer, destX: Int, destY: Int, width: Int, height: Int) {
        uploadTexture(texture.texture, glyphData, destX, destY, width, height)
    }

    private fun uploadTexture(texture: GpuTexture, source: ByteBuffer, destX: Int, destY: Int, width: Int, height: Int) {
        try {
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(
                texture,
                source,
                0,
                0,
                destX,
                destY,
                width,
                height
            )
        } catch (_: Throwable) {
        }
    }

    data class GlyphUv(
        val u0: Float,
        val v0: Float,
        val u1: Float,
        val v1: Float
    )

    companion object {
        private const val SIZE = 1024
        private const val GLYPH_GUTTER = 2
        private val NEXT_TEXTURE_ID = AtomicInteger()

        fun freeGlyph(glyph: TtfGlyph) {
            glyph.glyphData?.let(STBTruetype::stbtt_FreeSDF)
        }
    }
}
