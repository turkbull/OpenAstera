package dev.astera.api.utils.render

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.SubmitNodeCollector

class WorldContext(
    val matrix: PoseStack,
    val renderQueue: SubmitNodeCollector
)
