package net.sledge.mixin;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

@Mixin(MappableRingBuffer.class)
public class MixinMappableRingBuffer {
    @Shadow
    @Final
    @Mutable
    private GpuBuffer[] buffers;

    @Shadow
    @Final
    @Mutable
    private GpuFence[] fences;

    @Shadow
    @Final
    private int size;

    @Shadow
    private int current;

    @Unique
    private Supplier<String> astera$label;

    @Unique
    private int astera$usage;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void astera$captureInitParams(Supplier<String> label, int usage, int size, CallbackInfo ci) {
        this.astera$label = label;
        this.astera$usage = usage;
    }

    @Inject(method = "currentBuffer", at = @At("HEAD"))
    private void astera$growRingIfFenceInCurrentSubmit(CallbackInfoReturnable<GpuBuffer> cir) {
        GpuFence fence = this.fences[this.current];
        if (fence != null && !fence.awaitCompletion(0L)) {
            int oldLen = this.buffers.length;
            int addCount = oldLen;
            int newLen = oldLen + addCount;

            GpuBuffer[] newBuffers = new GpuBuffer[newLen];
            GpuFence[] newFences = new GpuFence[newLen];
            GpuDevice device = RenderSystem.getDevice();

            for (int i = 0; i < addCount; i++) {
                final int idx = oldLen + i;
                Supplier<String> baseLabel = this.astera$label;
                newBuffers[i] = device.createBuffer(
                    () -> (baseLabel != null ? baseLabel.get() : "MappableRingBuffer") + " #" + idx,
                    this.astera$usage,
                    (long) this.size
                );
                newFences[i] = null;
            }

            for (int i = 0; i < oldLen; i++) {
                int srcIdx = (this.current + i) % oldLen;
                newBuffers[addCount + i] = this.buffers[srcIdx];
                newFences[addCount + i] = this.fences[srcIdx];
            }

            this.buffers = newBuffers;
            this.fences = newFences;
            this.current = 0;
        }
    }

    @Inject(method = "rotate", at = @At("HEAD"), cancellable = true)
    private void astera$rotateDynamic(CallbackInfo ci) {
        if (this.fences[this.current] != null) {
            this.fences[this.current].close();
        }
        this.fences[this.current] = RenderSystem.getDevice().createCommandEncoder().createFence();
        this.current = (this.current + 1) % this.buffers.length;
        ci.cancel();
    }

    @Inject(method = "close", at = @At("HEAD"), cancellable = true)
    private void astera$closeDynamic(CallbackInfo ci) {
        for (int i = 0; i < this.buffers.length; i++) {
            this.buffers[i].close();
            if (this.fences[i] != null) {
                this.fences[i].close();
            }
        }
        ci.cancel();
    }
}
