package net.sledge.mixin;

import dev.astera.AsteraClient;
import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.client.ChatEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class MixinClientPacketListener {
    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    public void onSendChat(String message, CallbackInfo ci) {
        ChatEvent.Send event = new ChatEvent.Send(message);
        EventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            ci.cancel();
        }

        if (message.startsWith(AsteraClient.COMMAND_MANAGER.getPrefix())) {
            AsteraClient.COMMAND_MANAGER.execute(message);
            ci.cancel();
        }
    }

}
