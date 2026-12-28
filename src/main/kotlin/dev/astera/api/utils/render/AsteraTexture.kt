package dev.astera.api.utils.render

import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import net.minecraft.client.renderer.texture.TextureHandle

class AsteraTexture(
    val texture: GpuTexture,
    private val view: GpuTextureView,
    private val gpuSampler: GpuSampler,
    private val closeTexture: Boolean = true,
    private val closeSampler: Boolean = true
) : TextureHandle {
    override fun textureView(): GpuTextureView = view

    override fun sampler(): GpuSampler = gpuSampler

    fun close() {
        if (closeSampler) {
            gpuSampler.close()
        }
        if (closeTexture) {
            view.close()
            texture.close()
        }
    }
}
