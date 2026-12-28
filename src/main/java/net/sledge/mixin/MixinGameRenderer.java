package net.sledge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer {
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void astera$cancelBobView(CameraRenderState cameraState, PoseStack matrices, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoBob().getValue()) {
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method = "bobHurt", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;damageTiltStrength:D"))
    private double astera$modifyHurtTilt(double original) {
        if (NoRenderFunction.INSTANCE.getEnabled()) {
            return original * NoRenderFunction.INSTANCE.getHurtCam().getValue();
        }
        return original;
    }
}
