package dev.astera.api.utils.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteOrder;
import java.util.Optional;
import java.util.OptionalDouble;

public final class AsteraImmediateRenderer {
    private static final long DEFAULT_BUFFER_SIZE = 1024 * 1024;
    private static final boolean LITTLE_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;
    private static final Vector4f UNIT_SCALE = new Vector4f(1, 1, 1, 1);
    private static final Vector3f ZERO_OFFSET = new Vector3f(0, 0, 0);

    private static final Channel POS_COLOR_QUADS =
            new Channel(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS);
    private static final Channel POS_TEX_COLOR_QUADS =
            new Channel(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS);
    private static final Channel POS_COLOR_NORMAL_LINE_WIDTH_LINES =
            new Channel(DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH, PrimitiveTopology.LINES);

    private AsteraImmediateRenderer() {
    }

    public static PosColorQuads beginPosColorQuads(RenderPipeline pipeline) {
        return new PosColorQuads(POS_COLOR_QUADS.begin(pipeline, null));
    }

    public static PosTexColorQuads beginPosTexColorQuads(RenderPipeline pipeline, Identifier texture) {
        return new PosTexColorQuads(POS_TEX_COLOR_QUADS.begin(pipeline, texture));
    }

    public static Lines beginLines(RenderPipeline pipeline) {
        return new Lines(POS_COLOR_NORMAL_LINE_WIDTH_LINES.begin(pipeline, null));
    }

    public static void endFrame() {
        POS_COLOR_QUADS.endFrame();
        POS_TEX_COLOR_QUADS.endFrame();
        POS_COLOR_NORMAL_LINE_WIDTH_LINES.endFrame();
    }

    public static void resetAll() {
        POS_COLOR_QUADS.reset();
        POS_TEX_COLOR_QUADS.reset();
        POS_COLOR_NORMAL_LINE_WIDTH_LINES.reset();
        try {
            dev.astera.api.utils.render.font.FontUtils.INSTANCE.reset();
        } catch (Throwable ignored) {
        }
    }

    public static final class PosColorQuads {
        private final Channel channel;

        private PosColorQuads(Channel channel) {
            this.channel = channel;
        }

        public void vertex(Matrix4f matrix, float x, float y, float z, int color) {
            channel.putPosition(matrix, x, y, z);
            channel.putColor(color);
            channel.finishVertex();
        }

        public void end() {
            channel.drawAndReset();
        }
    }

    public static final class PosTexColorQuads {
        private final Channel channel;

        private PosTexColorQuads(Channel channel) {
            this.channel = channel;
        }

        public void vertex(Matrix4f matrix, float x, float y, float z, float u, float v, int color) {
            channel.putPosition(matrix, x, y, z);
            channel.putUv(u, v);
            channel.putColor(color);
            channel.finishVertex();
        }

        public void end() {
            channel.drawAndReset();
        }
    }

    public static final class Lines {
        private final Channel channel;
        private final Vector3f normalTmp = new Vector3f();

        private Lines(Channel channel) {
            this.channel = channel;
        }

        public void vertex(Matrix4f matrix, PoseStack.Pose pose, float x, float y, float z, int color, float nx, float ny, float nz, float width) {
            channel.putPosition(matrix, x, y, z);
            channel.putColor(color);
            pose.transformNormal(nx, ny, nz, normalTmp).normalize();
            channel.putNormal(normalTmp.x, normalTmp.y, normalTmp.z);
            channel.putLineWidth(width);
            channel.finishVertex();
        }

        public void end() {
            channel.drawAndReset();
        }
    }

    private static final class Channel {
        private final AsteraRingBuffer ringBuffer;
        private final VertexFormat format;
        private final PrimitiveTopology mode;
        private final int stride;
        private final int positionOffset;
        private final int colorOffset;
        private final int uvOffset;
        private final int normalOffset;
        private final int lineWidthOffset;
        private final Vector3f posTmp = new Vector3f();

        private boolean building;
        private long currentOffset;
        private long frameOffset;
        private long batchStartOffset;
        private int vertexCount;
        private boolean frameUsed;
        private long vertexBaseAddr;
        private RenderPipeline pipeline;
        private Identifier texture;

        private Channel(VertexFormat format, PrimitiveTopology mode) {
            this.ringBuffer = new AsteraRingBuffer(DEFAULT_BUFFER_SIZE, GpuBuffer.USAGE_VERTEX);
            this.format = format;
            this.mode = mode;
            this.stride = format.getVertexSize();
            this.positionOffset = resolveOffset(format, "Position");
            this.colorOffset = resolveOffset(format, "Color");
            this.uvOffset = resolveOffset(format, "UV0");
            this.normalOffset = resolveOffset(format, "Normal");
            this.lineWidthOffset = resolveOffset(format, "LineWidth");
        }

        private static int resolveOffset(VertexFormat format, String elementName) {
            VertexFormatElement element = format.getElement(elementName);
            return element != null ? element.offset() : -1;
        }

        private void reset() {
            building = false;
            currentOffset = 0L;
            frameOffset = 0L;
            batchStartOffset = 0L;
            vertexCount = 0;
            vertexBaseAddr = 0L;
            frameUsed = false;
            pipeline = null;
            texture = null;
            ringBuffer.recreateBuffers();
        }

        private void checkBufferRecreated() {
            if (ringBuffer.checkAndResetRecreated()) {
                currentOffset = 0L;
                frameOffset = 0L;
                batchStartOffset = 0L;
                vertexCount = 0;
                vertexBaseAddr = 0L;
            }
        }

        private Channel begin(RenderPipeline pipeline, Identifier texture) {
            if (building) {
                reset();
            }
            checkBufferRecreated();
            building = true;
            currentOffset = frameOffset;
            batchStartOffset = frameOffset;
            vertexCount = 0;
            this.pipeline = pipeline;
            this.texture = texture;
            ringBuffer.tryMap();
            checkBufferRecreated();
            return this;
        }

        private void putPosition(Matrix4f matrix, float x, float y, float z) {
            if (positionOffset < 0 || !ensureCapacity()) {
                return;
            }
            matrix.transformPosition(x, y, z, posTmp);
            long p = vertexBaseAddr + positionOffset;
            MemoryUtil.memPutFloat(p, posTmp.x);
            MemoryUtil.memPutFloat(p + 4L, posTmp.y);
            MemoryUtil.memPutFloat(p + 8L, posTmp.z);
        }

        private void putColor(int color) {
            if (colorOffset < 0 || !ensureCapacity()) {
                return;
            }
            int abgr = ARGB.toABGR(color);
            long p = vertexBaseAddr + colorOffset;
            MemoryUtil.memPutInt(p, LITTLE_ENDIAN ? abgr : Integer.reverseBytes(abgr));
        }

        private void putUv(float u, float v) {
            if (uvOffset < 0 || !ensureCapacity()) {
                return;
            }
            long p = vertexBaseAddr + uvOffset;
            MemoryUtil.memPutFloat(p, u);
            MemoryUtil.memPutFloat(p + 4L, v);
        }

        private void putNormal(float nx, float ny, float nz) {
            if (normalOffset < 0 || !ensureCapacity()) {
                return;
            }
            long p = vertexBaseAddr + normalOffset;
            MemoryUtil.memPutByte(p, packNormal(nx));
            MemoryUtil.memPutByte(p + 1L, packNormal(ny));
            MemoryUtil.memPutByte(p + 2L, packNormal(nz));
        }

        private void putLineWidth(float width) {
            if (lineWidthOffset < 0 || !ensureCapacity()) {
                return;
            }
            MemoryUtil.memPutFloat(vertexBaseAddr + lineWidthOffset, width);
        }

        private void finishVertex() {
            if (!building || vertexBaseAddr == 0L) {
                return;
            }
            long completedVertexBaseAddr = vertexBaseAddr;
            currentOffset += stride;
            vertexCount++;
            if (mode == PrimitiveTopology.LINES) {
                long duplicateVertexBaseAddr = MemoryUtil.memAddress(ringBuffer.getMappedBuffer()) + currentOffset;
                MemoryUtil.memCopy(completedVertexBaseAddr, duplicateVertexBaseAddr, stride);
                currentOffset += stride;
                vertexCount++;
            }
            vertexBaseAddr = 0L;
        }

        private boolean ensureCapacity() {
            if (!building) {
                return false;
            }
            checkBufferRecreated();
            if (vertexBaseAddr != 0L) {
                return true;
            }
            long requiredBytes = mode == PrimitiveTopology.LINES ? stride * 2L : stride;
            ringBuffer.ensureCapacity(currentOffset + requiredBytes);
            if (!ringBuffer.isMapped()) {
                ringBuffer.tryMap();
            }
            checkBufferRecreated();
            vertexBaseAddr = MemoryUtil.memAddress(ringBuffer.getMappedBuffer()) + currentOffset;
            return true;
        }

        private void drawAndReset() {
            boolean submittedDraw = false;
            long completedOffset = currentOffset;
            try {
                if (vertexCount <= 0) {
                    return;
                }
                if (ringBuffer.isMapped()) {
                    ringBuffer.unmap();
                }

                GpuTextureView colorView = AsteraRenderSystem.resolveColorView();
                GpuTextureView depthView = AsteraRenderSystem.resolveDepthView();
                if (colorView == null) {
                    return;
                }

                GpuBufferSlice dynamicUniforms = RenderSystem.getDynamicUniforms().writeTransform(
                        RenderSystem.getModelViewMatrixCopy(),
                        UNIT_SCALE,
                        ZERO_OFFSET,
                        TextureTransform.DEFAULT_TEXTURING.createMatrix()
                );

                try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                        () -> "OpenAstera Immediate Draw",
                        RenderPassLayouts.COLOR_DEPTH,
                        colorView,
                        Optional.empty(),
                        depthView,
                        OptionalDouble.empty())
                ) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
                    RenderSystem.bindDefaultUniforms(pass);
                    pass.setUniform("DynamicTransforms", dynamicUniforms);
                    GpuBuffer gpuBuffer = ringBuffer.getGpuBuffer();
                    if (gpuBuffer == null || gpuBuffer.isClosed()) {
                        return;
                    }
                    pass.setVertexBuffer(0, new GpuBufferSlice(gpuBuffer, 0, gpuBuffer.size()));

                    if (texture != null) {
                        TextureHandle textureObject = Minecraft.getInstance().getTextureManager().getTexture(texture);
                        if (textureObject != null && textureObject.textureView() != null && textureObject.sampler() != null) {
                            pass.setUniform("Sampler0", textureObject.textureView(), textureObject.sampler());
                        }
                    }

                    if (mode == PrimitiveTopology.LINES || mode == PrimitiveTopology.QUADS) {
                        int indexCount = mode.indexCount(vertexCount);
                        if (indexCount > 0) {
                            RenderSystem.AutoStorageIndexBuffer autoIndices = RenderSystem.getSequentialBuffer(mode);
                            GpuBuffer ibo = autoIndices.getBuffer(indexCount);
                            pass.setIndexBuffer(ibo, autoIndices.type());
                            pass.drawIndexed(indexCount, 1, 0, Math.toIntExact(batchStartOffset / stride), 0);
                            submittedDraw = true;
                        }
                    } else {
                        pass.draw(vertexCount, 1, Math.toIntExact(batchStartOffset / stride), 0);
                        submittedDraw = true;
                    }
                }
            } finally {
                if (ringBuffer.isMapped()) {
                    ringBuffer.unmap();
                }
                if (submittedDraw) {
                    frameUsed = true;
                    if (completedOffset >= ringBuffer.size() - 4096) {
                        frameOffset = 0L;
                        ringBuffer.rotate();
                    } else {
                        frameOffset = completedOffset;
                    }
                }
                building = false;
                currentOffset = frameOffset;
                batchStartOffset = frameOffset;
                vertexCount = 0;
                vertexBaseAddr = 0L;
                pipeline = null;
                texture = null;
            }
        }

        private void endFrame() {
            if (ringBuffer.isMapped()) {
                ringBuffer.unmap();
            }
            if (frameUsed) {
                ringBuffer.rotate();
            }
            frameUsed = false;
            frameOffset = 0L;
            currentOffset = 0L;
            batchStartOffset = 0L;
        }

        private static byte packNormal(float value) {
            float clamped = Math.clamp(value, -1.0f, 1.0f);
            return (byte) ((int) (clamped * 127.0f) & 0xFF);
        }
    }
}
