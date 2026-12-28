package net.sledge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public abstract class MixinScreenEffectRenderer {
    @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    private static void astera$cancelFireOverlay(PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                                 TextureAtlasSprite sprite, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoFire().getValue()) {
            ci.cancel();
        }
    }

    @Inject(method = "submitWater", at = @At("HEAD"), cancellable = true)
    private static void astera$cancelWaterOverlay(PlayerRenderState.WaterOverlay waterOverlay, PoseStack poseStack,
                                                  SubmitNodeCollector nodeCollector, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoLiquid().getValue()) {
            ci.cancel();
        }
    }

    @Inject(method = "submitBlockSprite", at = @At("HEAD"), cancellable = true)
    private static void astera$cancelInWallOverlay(Identifier atlasLocation, float u0, float v0, float u1,
                                                  float v1, PoseStack poseStack, SubmitNodeCollector nodeCollector,
                                                  int color, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoWall().getValue()) {
            ci.cancel();
        }
    }
}
