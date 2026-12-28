package dev.astera.api.utils.render.font

import java.nio.ByteBuffer

data class TtfGlyph(
    val glyphData: ByteBuffer?,
    val width: Int,
    val height: Int,
    val xOffset: Int,
    val yOffset: Int,
    val advance: Int
)
