package net.sledge.mixin;

import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.client.Render2DEvent;
import dev.astera.impl.manager.HudManager;
import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Hud.class)
public class MixinInGameHud {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    public void onRender(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.getDebugOverlay().showDebugScreen()) {
            EventBus.INSTANCE.post(new Render2DEvent(graphics, graphics.deltaTracker().getGameTimeDeltaPartialTick(true)));
        }
        HudManager.INSTANCE.render(graphics);
    }

    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void astera$cancelStatusEffects(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoPotIcon().getValue()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void astera$cancelCrosshair(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoCrosshair().getValue()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void astera$cancelPortalOverlay(GuiGraphicsExtractor graphics, float nauseaStrength, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoPortal().getValue()) {
            ci.cancel();
        }
    }

    @ModifyArgs(method = "extractCameraOverlays", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractTextureOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;F)V", ordinal = 0))
    private void astera$hidePumpkinOverlay(Args args) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoPumpkin().getValue()) {
            args.set(2, 0.0F);
        }
    }

    @ModifyArgs(method = "extractCameraOverlays", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractTextureOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;F)V", ordinal = 1))
    private void astera$hidePowderedSnowOverlay(Args args) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoPowderedSnow().getValue()) {
            args.set(2, 0.0F);
        }
    }

    @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true)
    private void astera$cancelVignette(GuiGraphicsExtractor graphics, Entity entity, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoVignette().getValue()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractConfusionOverlay", at = @At("HEAD"), cancellable = true)
    private void astera$cancelConfusionOverlay(GuiGraphicsExtractor graphics, float distortionStrength, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoNausea().getValue()) {
            ci.cancel();
        }
    }
}
