package net.sledge.mixin;

import dev.astera.AsteraClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonInfo;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MixinMouse {

    @Inject(method = "onButton", at = @At("HEAD"))
    private void onButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
        if (action == InputConstants.PRESS && Minecraft.getInstance().gui.screen() == null) {
            AsteraClient.MODULE_MANAGER.onMousePressed(buttonInfo.button());
        }
    }
}
