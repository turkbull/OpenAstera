package net.sledge.mixin;

import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.world.AttackBlockEvent;
import dev.astera.api.event.impl.world.PlaceBlockEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.astera.api.manager.RotationManager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MultiPlayerGameMode.class)
public class MixinMultiPlayerGameMode {
    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void onStartDestroyBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        AttackBlockEvent event = new AttackBlockEvent(pos);
        EventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void onUseItemOn(net.minecraft.client.player.LocalPlayer player, InteractionHand hand,
            BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
        PlaceBlockEvent event = new PlaceBlockEvent(player, hand, hitResult);
        EventBus.INSTANCE.post(event);
        if (event.getCancelled()) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Redirect(method = "lambda$useItem$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getYRot()F"), require = 0)
    private float astera$useItemYRot(Player player) {
        if (RotationManager.shouldApplyToItemUse(player)) {
            return RotationManager.getActiveYaw();
        }
        return player.getYRot();
    }

    @Redirect(method = "lambda$useItem$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getXRot()F"), require = 0)
    private float astera$useItemXRot(Player player) {
        if (RotationManager.shouldApplyToItemUse(player)) {
            return RotationManager.getActivePitch();
        }
        return player.getXRot();
    }
}
