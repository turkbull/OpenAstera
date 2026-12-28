package net.sledge.mixin;

import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.client.ParticleEvent;
import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class MixinParticleEngine {
    @Inject(method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void astera$onCreateParticle(ParticleOptions particle, double x, double y, double z, double velocityX,
            double velocityY, double velocityZ, CallbackInfoReturnable<Particle> cir) {
        ParticleEvent event = new ParticleEvent(particle);
        EventBus.INSTANCE.post(event);

        if (event.getCancelled()) {
            cir.cancel();
        }
    }
}
