package dev.astera.api.utils.render.font

data class GlyphDescriptor(
    val atlas: TtfGlyphAtlas,
    val uv: TtfGlyphAtlas.GlyphUv,
    val width: Int,
    val height: Int,
    val xOffset: Int,
    val yOffset: Int,
    val advance: Int
)
