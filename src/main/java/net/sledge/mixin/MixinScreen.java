package net.sledge.mixin;

import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class MixinScreen {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void astera$cancelBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled()
                && NoRenderFunction.INSTANCE.getNoBackground().getValue()
                && Minecraft.getInstance().level != null) {
            ci.cancel();
        }
    }

    @Inject(method = "extractTransparentBackground", at = @At("HEAD"), cancellable = true)
    private void astera$cancelTransparentBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled()
                && NoRenderFunction.INSTANCE.getNoBackground().getValue()
                && Minecraft.getInstance().level != null) {
            ci.cancel();
        }
    }
}
