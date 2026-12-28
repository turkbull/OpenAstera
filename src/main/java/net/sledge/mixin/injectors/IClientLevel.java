package net.sledge.mixin.injectors;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ClientLevel.class)
public interface IClientLevel {
    @Invoker("getBlockStatePredictionHandler")
    BlockStatePredictionHandler asteraGetBlockStatePredictionHandler();
}
