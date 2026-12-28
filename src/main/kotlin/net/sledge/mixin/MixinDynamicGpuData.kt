package net.sledge.mixin

import dev.astera.api.utils.render.AsteraImmediateRenderer
import dev.astera.api.utils.render.AsteraRenderSystem
import dev.astera.api.utils.render.font.TtfFontLoader
import net.minecraft.client.renderer.DynamicGpuData
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(DynamicGpuData::class)
class MixinDynamicGpuData {
    @Inject(method = ["reset"], at = [At("RETURN")])
    private fun `astera$beginFontRenderFrame`(ci: CallbackInfo) {
        AsteraImmediateRenderer.endFrame()
        AsteraRenderSystem.beginRenderFrame()
        TtfFontLoader.beginRenderFrame()
    }
}
