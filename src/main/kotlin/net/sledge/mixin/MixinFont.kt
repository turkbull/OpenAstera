package net.sledge.mixin

import dev.astera.api.utils.render.font.FontUtils
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.font.glyphs.BakedGlyph
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import net.minecraft.util.FormattedCharSequence
import net.minecraft.util.Mth
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Mixin(Font::class)
class MixinFont {
    @Inject(method = ["getGlyph"], at = [At("HEAD")], cancellable = true)
    private fun `astera$getGlyph`(
        codepoint: Int,
        style: Style,
        cir: CallbackInfoReturnable<BakedGlyph>
    ) {
        if (!FontUtils.shouldReplaceMinecraftFont()) return

        val glyph = FontUtils.replacementRenderer()?.createBakedGlyph(codepoint) ?: return
        cir.returnValue = glyph
    }

    @Inject(method = ["width(Ljava/lang/String;)I"], at = [At("HEAD")], cancellable = true)
    private fun `astera$width`(text: String, cir: CallbackInfoReturnable<Int>) {
        val renderer = FontUtils.replacementRenderer()
        if (FontUtils.shouldReplaceMinecraftFont() && renderer != null) {
            cir.returnValue = Mth.ceil(renderer.getTextWidth(text))
        }
    }

    @Inject(
        method = ["width(Lnet/minecraft/util/FormattedCharSequence;)I"],
        at = [At("HEAD")],
        cancellable = true
    )
    private fun `astera$width`(text: FormattedCharSequence, cir: CallbackInfoReturnable<Int>) {
        val renderer = FontUtils.replacementRenderer()
        if (FontUtils.shouldReplaceMinecraftFont() && renderer != null) {
            cir.returnValue = Mth.ceil(renderer.getTextWidth(text))
        }
    }

    @Inject(
        method = ["width(Lnet/minecraft/network/chat/FormattedText;)I"],
        at = [At("HEAD")],
        cancellable = true
    )
    private fun `astera$width`(text: FormattedText, cir: CallbackInfoReturnable<Int>) {
        val renderer = FontUtils.replacementRenderer()
        if (FontUtils.shouldReplaceMinecraftFont() && renderer != null) {
            cir.returnValue = Mth.ceil(renderer.getTextWidth(text))
        }
    }
}
