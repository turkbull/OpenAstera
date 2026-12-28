package net.sledge.mixin;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.astera.api.event.EventBus;
import dev.astera.api.event.impl.client.Render3DEvent;
import dev.astera.api.utils.render.ProjectionUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class MixinWorldRenderer {
    @Unique
    private Matrix4f astera$modelViewMatrix;

    @Inject(method = "render", at = @At("HEAD"))
    private void astera$captureProjection(GraphicsResourceAllocator allocator, boolean renderOutline,
            CameraRenderState cameraState, GpuBufferSlice fogBuffer, boolean consistentDepthRequired,
            CallbackInfo ci) {
        Matrix4f modelViewMatrix = new Matrix4f(RenderSystem.getModelViewMatrixCopy()).mul(cameraState.viewRotationMatrix);
        this.astera$modelViewMatrix = modelViewMatrix;
        ProjectionUtils.INSTANCE.getProjectionMatrix().set(cameraState.projectionMatrix);
        ProjectionUtils.INSTANCE.getModelViewMatrix().set(modelViewMatrix);
        ProjectionUtils.INSTANCE.getPositionMatrix().identity();
        ProjectionUtils.captureCamera(cameraState.pos);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void astera$onRender3D(GraphicsResourceAllocator allocator, boolean renderOutline,
            CameraRenderState cameraState, GpuBufferSlice fogBuffer, boolean consistentDepthRequired,
            CallbackInfo ci) {
        Matrix4f modelViewMatrix = this.astera$modelViewMatrix != null
                ? this.astera$modelViewMatrix
                : new Matrix4f(RenderSystem.getModelViewMatrixCopy()).mul(cameraState.viewRotationMatrix);
        PoseStack stack = new PoseStack();
        stack.mulPose(modelViewMatrix);
        DeltaTracker deltaTracker = Minecraft.getInstance().getDeltaTracker();
        EventBus.INSTANCE.post(new Render3DEvent(
                stack,
                deltaTracker.getGameTimeDeltaPartialTick(true),
                new Matrix4f(cameraState.projectionMatrix)
        ));
    }
}
