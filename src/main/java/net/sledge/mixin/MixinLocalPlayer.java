package net.sledge.mixin;

import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.player.InputUpdateEvent;
import dev.astera.api.event.impl.player.PlayerMoveEvent;
import dev.astera.api.event.impl.player.PositionEvent;
import dev.astera.api.event.impl.player.UpdateWalkingPlayerEvent;
import dev.astera.api.event.impl.world.BlockPushEvent;
import dev.astera.api.manager.Manager;
import dev.astera.api.manager.RotationManager;
import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class MixinLocalPlayer {
    @Shadow public ClientInput input;

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = At.Shift.AFTER))
    private void astera$inputUpdateHook(CallbackInfo ci) {
        EventBus.INSTANCE.post(new InputUpdateEvent(this.input));
    }

    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void astera$blockPushHook(double x, double z, CallbackInfo ci) {
        BlockPushEvent event = new BlockPushEvent();
        EventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "sendPosition", at = @At("HEAD"))
    public void sendPosition(CallbackInfo ci) {
        EventBus.INSTANCE.post(new PositionEvent.Pre());
        EventBus.INSTANCE.post(new UpdateWalkingPlayerEvent(0));
    }

    @Inject(method = "sendPosition", at = @At("RETURN"))
    public void sendPositionPost(CallbackInfo ci) {
        EventBus.INSTANCE.post(new PositionEvent.Post());
        EventBus.INSTANCE.post(new UpdateWalkingPlayerEvent(1));
    }

    @Redirect(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"))
    public float sendPositionYRot(LocalPlayer instance) {
        if (Manager.rotationManager.isRotating()) {
            return Manager.rotationManager.getDoYaw();
        }
        return instance.getYRot();
    }

    @Redirect(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getXRot()F"))
    public float sendPositionXRot(LocalPlayer instance) {
        if (Manager.rotationManager.isRotating()) {
            return Manager.rotationManager.getDoPitch();
        }
        return instance.getXRot();
    }


    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Vec3 astera$moveHook(Vec3 movement, MoverType movementType) {
        PlayerMoveEvent event = new PlayerMoveEvent(movementType, movement);
        EventBus.INSTANCE.post(event);
        return event.getMovement();
    }

    @Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
    private void astera$cancelTotemAnimation(ItemStack floatingItem, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled()
                && NoRenderFunction.INSTANCE.getNoTotem().getValue()
                && floatingItem.getItem() == Items.TOTEM_OF_UNDYING) {
            ci.cancel();
        }
    }

}
