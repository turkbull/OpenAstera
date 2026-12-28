package net.sledge.mixin;

import dev.astera.api.manager.Manager;
import dev.astera.api.manager.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void astera$extractRenderState(LivingEntity entity, LivingEntityRenderState state, float tickDelta,
            CallbackInfo ci) {
        if (entity != Minecraft.getInstance().player)
            return;

        RotationManager rotationManager = Manager.rotationManager;

        if (!rotationManager.isRenderTime())
            return;

        float yaw = Mth.wrapDegrees(rotationManager.getRenderYaw());
        float pitch = rotationManager.getRenderPitch();

        state.bodyRot = yaw;
        state.yRot = 0.0F;
        state.xRot = pitch;
    }
}
