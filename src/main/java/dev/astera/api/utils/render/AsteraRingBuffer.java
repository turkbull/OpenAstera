package dev.astera.api.utils.render;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public final class AsteraRingBuffer implements AutoCloseable {
    private static final int BUFFER_COUNT = 8;

    private final int usage;
    private final GpuBuffer[] buffers = new GpuBuffer[BUFFER_COUNT];
    private final int[] sizes = new int[BUFFER_COUNT];
    private final List<GpuBuffer> retiredBuffers = new ArrayList<>();

    private GpuBufferSlice.MappedView mappedBuffer;
    private int current;
    private boolean mapped;
    private long frameId = Long.MIN_VALUE;

    public AsteraRingBuffer(long size, int usage) {
        int initialSize = checkedBufferSize(size);
        this.usage = GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_COPY_SRC | usage;
        for (int i = 0; i < buffers.length; i++) {
            buffers[i] = createBuffer(i, initialSize);
            sizes[i] = initialSize;
        }
    }

    public int size() {
        return sizes[current];
    }

    public boolean isMapped() {
        return mapped;
    }

    public ByteBuffer getMappedBuffer() {
        if (mappedBuffer == null) {
            throw new IllegalStateException("AsteraRingBuffer is not mapped");
        }
        return mappedBuffer.data();
    }

    public void ensureCapacity(long requiredBytes) {
        if (requiredBytes > size()) {
            resizeCurrent(growSize(size(), requiredBytes));
        }
    }

    public void tryMap() {
        if (mapped) {
            return;
        }
        beginFrameIfNeeded();
        GpuBuffer buffer = getGpuBuffer();
        if (buffer == null || buffer.isClosed()) {
            recreateBuffers();
            buffer = getGpuBuffer();
        }
        try {
            mappedBuffer = buffer.map(false, true);
            mapped = true;
        } catch (Throwable t) {
            recreateBuffers();
            mappedBuffer = getGpuBuffer().map(false, true);
            mapped = true;
        }
    }

    public void unmap() {
        if (!mapped) {
            return;
        }
        mappedBuffer.close();
        mappedBuffer = null;
        mapped = false;
    }

    public void rotate() {
        beginFrameIfNeeded();
        current = (current + 1) % buffers.length;
    }

    public GpuBuffer getGpuBuffer() {
        GpuBuffer buffer = buffers[current];
        if (buffer == null || buffer.isClosed()) {
            recreateBuffers();
            buffer = buffers[current];
        }
        return buffer;
    }

    private boolean recreated;

    public boolean checkAndResetRecreated() {
        if (recreated) {
            recreated = false;
            return true;
        }
        return false;
    }

    public void recreateBuffers() {
        if (mapped) {
            unmap();
        }
        for (int i = 0; i < buffers.length; i++) {
            if (buffers[i] != null && !buffers[i].isClosed()) {
                try {
                    buffers[i].close();
                } catch (Throwable ignored) {}
            }
            buffers[i] = createBuffer(i, sizes[i] > 0 ? sizes[i] : (1024 * 1024));
        }
        retiredBuffers.clear();
        current = 0;
        recreated = true;
    }

    @Override
    public void close() {
        if (mapped) {
            unmap();
        }
        for (GpuBuffer buffer : buffers) {
            buffer.close();
        }
        closeRetiredBuffers();
    }

    private void resizeCurrent(int nextSize) {
        int oldSize = sizes[current];
        if (nextSize <= oldSize) {
            return;
        }

        ByteBuffer preservedMappedData = null;
        int preservedBytes = Math.min(oldSize, nextSize);
        if (mapped && preservedBytes > 0) {
            ByteBuffer source = mappedBuffer.data();
            preservedMappedData = MemoryUtil.memAlloc(preservedBytes);
            MemoryUtil.memCopy(MemoryUtil.memAddress(source), MemoryUtil.memAddress(preservedMappedData), preservedBytes);
        }

        if (mapped) {
            unmap();
        }

        GpuBuffer oldBuffer = buffers[current];
        buffers[current] = createBuffer(current, nextSize);
        sizes[current] = nextSize;

        if (preservedMappedData != null) {
            try {
                tryMap();
                MemoryUtil.memCopy(MemoryUtil.memAddress(preservedMappedData), MemoryUtil.memAddress(mappedBuffer.data()), preservedBytes);
            } finally {
                MemoryUtil.memFree(preservedMappedData);
            }
        } else if (preservedBytes > 0) {
            RenderSystem.getDevice()
                    .createCommandEncoder()
                    .copyToBuffer(oldBuffer.slice(0, preservedBytes), buffers[current].slice(0, preservedBytes));
        }

        retiredBuffers.add(oldBuffer);
    }

    private void beginFrameIfNeeded() {
        long currentFrameId = AsteraRenderSystem.getRenderFrameId();
        if (frameId == currentFrameId) {
            return;
        }
        frameId = currentFrameId;
        closeRetiredBuffers();
    }

    private void closeRetiredBuffers() {
        if (retiredBuffers.isEmpty()) {
            return;
        }
        retiredBuffers.forEach(GpuBuffer::close);
        retiredBuffers.clear();
    }

    private GpuBuffer createBuffer(int index, int size) {
        return RenderSystem.getDevice().createBuffer(() -> "astera-ring-buffer #" + index, usage, size);
    }

    private static int checkedBufferSize(long size) {
        int checkedSize = Math.toIntExact(size);
        if (checkedSize <= 0) {
            throw new IllegalArgumentException("size must be positive");
        }
        return checkedSize;
    }

    private static int growSize(int currentSize, long requiredBytes) {
        int requiredSize = checkedBufferSize(requiredBytes);
        int nextSize = currentSize;
        while (requiredSize > nextSize) {
            nextSize = Math.multiplyExact(nextSize, 2);
        }
        return nextSize;
    }
}
