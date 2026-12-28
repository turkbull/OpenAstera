package net.sledge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class MixinHumanoidArmorLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>, A extends HumanoidModel<S>> {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void astera$cancelArmorRender(PoseStack matrices, SubmitNodeCollector queue, int packedLight, S renderState,
            float limbAngle, float limbDistance, CallbackInfo ci) {
        if (renderState instanceof AvatarRenderState
                && NoRenderFunction.INSTANCE.getEnabled()
                && NoRenderFunction.INSTANCE.getNoArmor().getValue()) {
            ci.cancel();
        }
    }
}
