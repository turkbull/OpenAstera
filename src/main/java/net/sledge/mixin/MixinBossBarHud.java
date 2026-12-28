package net.sledge.mixin;

import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
public abstract class MixinBossBarHud {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void astera$onRenderBossBar(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoBossBar().getValue()) {
            ci.cancel();
        }
    }
}
