package dev.astera.api.event.impl.client

import dev.astera.api.event.Event
import net.minecraft.client.gui.GuiGraphicsExtractor

class Render2DEvent(val context: GuiGraphicsExtractor, val delta: Float) : Event()
