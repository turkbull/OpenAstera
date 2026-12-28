package net.sledge.mixin;

import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.world.entity.EntityPushEvent;
import dev.astera.api.event.impl.world.entity.LiquidPushEvent;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class MixinEntity {
    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void onPushEntity(Entity entity, CallbackInfo ci) {
        EntityPushEvent event = new EntityPushEvent((Entity) (Object) this, entity);
        EventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "push(DDD)V", at = @At("HEAD"), cancellable = true)
    private void onPush(double x, double y, double z, CallbackInfo ci) {
        LiquidPushEvent event = new LiquidPushEvent();
        EventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            ci.cancel();
        }
    }
}
