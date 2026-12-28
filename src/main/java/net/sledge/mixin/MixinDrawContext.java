package net.sledge.mixin;

import dev.astera.api.utils.render.font.FontUtils;
import dev.astera.api.utils.render.font.FontRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public class MixinDrawContext {

    @Inject(method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V", at = @At("HEAD"), cancellable = true)
    private void onDrawText(Font textRenderer, String text, int x, int y, int color, boolean shadow, CallbackInfo ci) {
        if (text != null && !text.isEmpty() && FontUtils.isGlobal() && !FontRenderer.isRenderingWithReplacement()) {
            try {
                if (shadow) {
                    FontUtils.drawTextWithShadow((GuiGraphicsExtractor) (Object) this, text, (float) x, (float) y, color);
                } else {
                    FontUtils.drawText((GuiGraphicsExtractor) (Object) this, text, (float) x, (float) y, color);
                }
                ci.cancel();
            } catch (Exception ignored) {
            }
        }
    }

    @Inject(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), cancellable = true)
    private void onDrawText(Font textRenderer, FormattedCharSequence text, int x, int y, int color, boolean shadow, CallbackInfo ci) {
        if (text != null && FontUtils.isGlobal() && !FontRenderer.isRenderingWithReplacement()) {
            try {
                if (shadow) {
                    FontUtils.drawTextWithShadow((GuiGraphicsExtractor) (Object) this, text, (float) x, (float) y, color);
                } else {
                    FontUtils.drawText((GuiGraphicsExtractor) (Object) this, text, (float) x, (float) y, color);
                }
                ci.cancel();
            } catch (Exception ignored) {
            }
        }
    }
}
