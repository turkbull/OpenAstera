package net.sledge.mixin;

import dev.astera.api.event.EventBus;
import dev.astera.impl.modules.visual.NoRenderFunction;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.astera.api.event.impl.world.entity.EntitySpawnEvent;

@Mixin(ClientLevel.class)
public class MixinClientLevel {
    @Inject(method = "addEntity", at = @At("HEAD"))
    private void astera$onEntitySpawn(Entity entity, CallbackInfo ci) {
        EventBus.INSTANCE.post(new EntitySpawnEvent(entity));
    }

    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
    private void astera$cancelDestroyBlockEffect(BlockPos blockPos, BlockState state, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoBlockBreak().getValue()) {
            ci.cancel();
        }
    }

    @Inject(method = "addBreakingBlockEffects", at = @At("HEAD"), cancellable = true)
    private void astera$cancelBreakingBlockEffect(BlockPos blockPos, Direction direction, boolean playSound, CallbackInfo ci) {
        if (NoRenderFunction.INSTANCE.getEnabled() && NoRenderFunction.INSTANCE.getNoBlockBreak().getValue()) {
            ci.cancel();
        }
    }
}
