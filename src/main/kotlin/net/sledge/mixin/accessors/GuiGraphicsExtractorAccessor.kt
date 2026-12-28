@file:Suppress("INVISIBLE_REFERENCE", "INVISIBLE_MEMBER", "EXPOSED_FUNCTION_RETURN_TYPE")

package net.sledge.mixin.accessors

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.state.gui.GuiRenderState
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Accessor

@Mixin(GuiGraphicsExtractor::class)
interface GuiGraphicsExtractorAccessor {
    @Accessor("scissorStack")
    fun astera_getScissorStack(): GuiGraphicsExtractor.ScissorStack

    @Accessor("guiRenderState")
    fun astera_getGuiRenderState(): GuiRenderState
}
