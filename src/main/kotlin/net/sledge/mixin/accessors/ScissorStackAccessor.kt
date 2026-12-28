package net.sledge.mixin.accessors

import net.minecraft.client.gui.navigation.ScreenRectangle
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Invoker

@Mixin(targets = ["net.minecraft.client.gui.GuiGraphicsExtractor\$ScissorStack"])
interface ScissorStackAccessor {
    @Invoker("peek")
    fun astera_peek(): ScreenRectangle?
}
