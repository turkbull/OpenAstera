package dev.astera.api.utils.render;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;

public final class AsteraRenderSystem {
    private static long renderFrameId;

    private AsteraRenderSystem() {
    }

    public static void beginRenderFrame() {
        renderFrameId++;
    }

    public static long getRenderFrameId() {
        return renderFrameId;
    }

    public static GpuTextureView resolveColorView() {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTextureView();
    }

    public static GpuTextureView resolveDepthView() {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget().getDepthTextureView();
    }
}
