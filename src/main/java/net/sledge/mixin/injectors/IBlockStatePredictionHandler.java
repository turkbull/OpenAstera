package net.sledge.mixin.injectors;

import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BlockStatePredictionHandler.class)
public interface IBlockStatePredictionHandler {
    @Invoker("startPredicting")
    BlockStatePredictionHandler asteraStartPredicting();

    @Invoker("currentSequence")
    int asteraCurrentSequence();
}
