package net.sledge.mixin;

import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.client.ChatEvent;
import dev.astera.impl.modules.core.ClickGuiFunction;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(ChatComponent.class)
public class MixinChatComponent {

    @Unique
    private long lastMessageTime = 0;
    @Unique
    private float animationProgress = 1.0f;
    @Unique
    private boolean astera$transformPushed = false;

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V", at = @At("HEAD"), cancellable = true)
    private void onAddMessage(Component component, @Nullable MessageSignature signature, GuiMessageSource source,
            @Nullable GuiMessageTag tag, CallbackInfo ci) {
        ChatEvent.Receive event = new ChatEvent.Receive(component.getString());
        EventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            ci.cancel();
            return;
        }

        if (ClickGuiFunction.INSTANCE.getChatAnimations().getValue()) {
            lastMessageTime = System.currentTimeMillis();
            animationProgress = 0.0f;
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("HEAD"))
    private void onRenderHead(GuiGraphicsExtractor graphics, Font font, int tickCount,
            DisplayMode displayMode, boolean changeCursorOnInsertions, CallbackInfo ci) {
        astera$transformPushed = false;
        if (ClickGuiFunction.INSTANCE.getChatAnimations().getValue() && animationProgress < 1.0f) {
            long timePassed = System.currentTimeMillis() - lastMessageTime;
            animationProgress = Math.min(1.0f, timePassed / 200.0f); // 200ms animasyon

            float easing = 1.0f - (float) Math.pow(1.0 - animationProgress, 3); // Cubic out
            float offsetX = -20f * (1.0f - easing); // Soldan kayma efekti

            graphics.pose().pushMatrix();
            graphics.pose().translate(offsetX, 0f);
            astera$transformPushed = true;
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("TAIL"))
    private void onRenderTail(GuiGraphicsExtractor graphics, Font font, int tickCount,
            DisplayMode displayMode, boolean changeCursorOnInsertions, CallbackInfo ci) {
        if (astera$transformPushed) {
            graphics.pose().popMatrix();
            astera$transformPushed = false;
        }
    }
}
