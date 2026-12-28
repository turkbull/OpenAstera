package net.sledge.mixin

import dev.astera.api.utils.render.font.AsteraTextRenderable
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.state.gui.GlyphRenderState
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Mixin(GlyphRenderState::class)
class MixinGlyphRenderState {
    @Inject(method = ["textureSetup"], at = [At("HEAD")], cancellable = true)
    private fun `astera$textureSetup`(cir: CallbackInfoReturnable<TextureSetup>) {
        val renderable = (this as Any as GlyphRenderState).renderable()
        if (renderable is AsteraTextRenderable) {
            cir.returnValue = TextureSetup.singleTexture(renderable.textureView(), renderable.`astera$sampler`())
        }
    }
}
