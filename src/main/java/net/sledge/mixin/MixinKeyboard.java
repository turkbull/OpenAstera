package net.sledge.mixin;

import dev.astera.AsteraClient;
import dev.astera.api.event.EventBus;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class MixinKeyboard {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    public void onKey(long l, int action, KeyEvent keyEvent, CallbackInfo ci) {
        if (action == InputConstants.PRESS && Minecraft.getInstance().gui.screen() == null) {
            AsteraClient.MODULE_MANAGER.onKeyPressed(keyEvent.key());
        }

        dev.astera.api.event.impl.client.KeyEvent event = new dev.astera.api.event.impl.client.KeyEvent(keyEvent.key(),
                0, action);
        EventBus.INSTANCE.post(event);

        if (event.getCancelled()) {
            ci.cancel();
        }
    }
}