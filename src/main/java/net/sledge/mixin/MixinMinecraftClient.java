package net.sledge.mixin;

import dev.astera.api.event.impl.client.GameLoopEvent;
import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.client.TickEvent;
import dev.astera.api.event.impl.client.UpdateEvent;
import dev.astera.api.utils.client.IconUtils;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(Minecraft.class)
public class MixinMinecraftClient {
    @Inject(method = "tick", at = @At("HEAD"))
    public void onTick(CallbackInfo ci) {
        if (Minecraft.getInstance().player != null) {
            EventBus.INSTANCE.post(new UpdateEvent());
            EventBus.INSTANCE.post(new TickEvent());
        }
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void astera$onInit(net.minecraft.client.main.GameConfig gameConfig, CallbackInfo ci) {
        IconUtils.INSTANCE.applyIcon();
    }

    @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runAllTasks()V", shift = At.Shift.AFTER))
    private void astera$onGameLoop(boolean tick, CallbackInfo ci) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (minecraft.isWindowActive()) {
            EventBus.INSTANCE.post(new GameLoopEvent());
        }
    }

}
