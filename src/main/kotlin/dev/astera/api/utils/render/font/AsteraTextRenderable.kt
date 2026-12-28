package dev.astera.api.utils.render.font

import com.mojang.renderpearl.api.textures.GpuSampler

interface AsteraTextRenderable {
    fun `astera$sampler`(): GpuSampler
}
