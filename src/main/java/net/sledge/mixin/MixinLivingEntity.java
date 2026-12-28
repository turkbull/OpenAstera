package net.sledge.mixin;

import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.player.DeathEvent;
import dev.astera.api.event.impl.player.TravelEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import dev.astera.api.manager.Manager;
import dev.astera.api.manager.RotationManager;
import dev.astera.impl.modules.core.AntiCheatFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class MixinLivingEntity {
    @Inject(method = "die", at = @At("HEAD"))
    public void onDie(DamageSource source, CallbackInfo ci) {
        if ((Object) this instanceof Player) {
            EventBus.INSTANCE.post(new DeathEvent((Player) (Object) this));
        }
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void astera$travelPreHook(Vec3 movement, CallbackInfo ci) {
        if ((Object) this != Minecraft.getInstance().player)
            return;
        TravelEvent event = new TravelEvent(0, movement);
        EventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            ci.cancel();
            ((LivingEntity) (Object) this).move(net.minecraft.world.entity.MoverType.SELF,
                    ((LivingEntity) (Object) this).getDeltaMovement());
        }
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void astera$travelPostHook(Vec3 movement, CallbackInfo ci) {
        if ((Object) this != Minecraft.getInstance().player)
            return;
        EventBus.INSTANCE.post(new TravelEvent(1, movement));
    }

    @Redirect(method = "updateFallFlyingMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    public Vec3 calcGlidingVelocity(LivingEntity instance) {
        RotationManager rotationManager = Manager.rotationManager;

        if (rotationManager.getRotations().isEmpty() || (Object) instance != Minecraft.getInstance().player)
            return instance.getLookAngle();

        return rotationManager.getRotationVector();
    }

    @Redirect(method = "updateFallFlyingMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getXRot()F"))
    public float calcGlidingPitch(LivingEntity instance) {
        RotationManager rotationManager = Manager.rotationManager;

        if (rotationManager.getRotations().isEmpty() || (Object) instance != Minecraft.getInstance().player)
            return instance.getXRot();

        return rotationManager.getActivePitch();
    }
}
