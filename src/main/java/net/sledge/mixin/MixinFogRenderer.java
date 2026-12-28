package net.sledge.mixin;

import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class MixinFogRenderer {
    private static final float NO_FOG_DISTANCE = Float.MAX_VALUE;

    @Inject(method = "setupFog", at = @At("RETURN"))
    private void astera$disableFog(Camera camera, int renderDistance, DeltaTracker deltaTracker, float darkenWorldAmount,
                                   ClientLevel level, boolean shouldCreateBossFog, CallbackInfoReturnable<FogData> cir) {
        if (!NoRenderFunction.INSTANCE.getEnabled() || !NoRenderFunction.INSTANCE.getNoFog().getValue()) {
            return;
        }

        FogData fogData = cir.getReturnValue();
        fogData.environmentalStart = NO_FOG_DISTANCE;
        fogData.environmentalEnd = NO_FOG_DISTANCE;
        fogData.renderDistanceStart = NO_FOG_DISTANCE;
        fogData.renderDistanceEnd = NO_FOG_DISTANCE;
        fogData.skyEnd = NO_FOG_DISTANCE;
        fogData.cloudEnd = NO_FOG_DISTANCE;
    }
}
