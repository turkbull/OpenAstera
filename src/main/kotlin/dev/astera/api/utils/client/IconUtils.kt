package dev.astera.api.utils.client

import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import net.sledge.mixin.accessors.WindowAccessor
import org.lwjgl.sdl.SDLSurface
import org.lwjgl.sdl.SDLVideo
import java.io.InputStream

object IconUtils {
    private const val SDL_PIXELFORMAT_ARGB8888 = 376840196

    fun applyIcon() {
        try {
            val mc = Minecraft.getInstance()
            val iconPath = Identifier.fromNamespaceAndPath("astera", "textures/icon.png")
            val resource = mc.resourceManager.getResource(iconPath)

            if (resource.isEmpty) return

            val inputStream: InputStream = resource.get().open()
            val nativeImage = NativeImage.read(inputStream)
            try {
                val pitch = nativeImage.width * 4
                val surface = SDLSurface.SDL_CreateSurfaceFrom(
                    nativeImage.width,
                    nativeImage.height,
                    SDL_PIXELFORMAT_ARGB8888,
                    nativeImage.pixelBytes,
                    pitch
                ) ?: return
                try {
                    val windowHandle = (mc.window as Any as WindowAccessor).window
                    SDLVideo.SDL_SetWindowIcon(windowHandle, surface)
                } finally {
                    SDLSurface.SDL_DestroySurface(surface)
                }
            } finally {
                nativeImage.close()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
