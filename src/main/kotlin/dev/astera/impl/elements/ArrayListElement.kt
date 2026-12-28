package dev.astera.impl.elements

import dev.astera.api.core.Category
import dev.astera.api.core.HudElement
import dev.astera.api.core.AlignmentX
import dev.astera.api.core.AlignmentY
import dev.astera.api.core.ColorConfigs
import dev.astera.impl.manager.ModuleManager
import dev.astera.api.utils.render.RenderUtils
import dev.astera.api.utils.render.AnimationUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color

object ArrayListElement : HudElement("ArrayList", "Displays enabled modules", 2f, 12f, 100f, 10f) {
    
    private val moduleAnimations = mutableMapOf<String, AnimationUtils.Animation>()
    private val infoColor = ColorConfigs("Info Color", "Color used for ArrayList module info", Color(185, 185, 185, 255).rgb, true, false, false)

    init {
        registerSettings(infoColor)
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        val allModules = ModuleManager.modules
        
        allModules.forEach { module ->
            if (module.category == Category.CORE || module.category == Category.HUD) return@forEach
            
            val anim = moduleAnimations.getOrPut(module.name) { 
                AnimationUtils.Animation(0f, 0f, 0.15f) 
            }
            
            anim.target = if (module.enabled && module.arrayListVisible) 1f else 0f
            anim.update()
        }

        val visibleModules = allModules.filter {
            val anim = moduleAnimations[it.name]
            (anim != null && anim.value > 0.01f) &&
            it.category != Category.CORE && it.category != Category.HUD 
        }.sortedByDescending { module ->
            RenderUtils.getTextWidth(module.getDisplayName())
        }

        if (visibleModules.isEmpty()) return

        val itemHeight = RenderUtils.getTextHeight().coerceAtLeast(9f) + 2f
        var maxWidth = 0f
        
        visibleModules.forEach { module ->
            val textWidth = RenderUtils.getTextWidth(module.getDisplayName()).toFloat()
            if (textWidth > maxWidth) maxWidth = textWidth
        }
        width = maxWidth
        height = visibleModules.size * itemHeight

        var currentY = if (alignmentY == AlignmentY.BOTTOM) getY() + height - itemHeight else getY()
        val isRight = alignmentX == AlignmentX.RIGHT
        val isBottom = alignmentY == AlignmentY.BOTTOM
        visibleModules.forEach { module ->
            val anim = moduleAnimations[module.name] ?: return@forEach
            val progress = anim.value
            val displayName = module.getDisplayName()
            
            val textWidth = RenderUtils.getTextWidth(displayName).toFloat()
            
            val slideOffset = if (isRight) {
                (1f - progress) * (textWidth + 10f)
            } else {
                (progress - 1f) * (textWidth + 10f)
            }
            
            val renderX = getX() + (if (isRight) width - textWidth else 0f) + slideOffset
            drawModuleName(graphics, module.name, displayName, renderX, currentY, progress)
            
            if (isBottom) currentY -= itemHeight else currentY += itemHeight
        }
    }

    private fun drawModuleName(
        graphics: GuiGraphicsExtractor,
        moduleName: String,
        displayName: String,
        x: Float,
        y: Float,
        progress: Float
    ) {
        val alpha = (progress * 255f).toInt().coerceIn(0, 255)
        val infoStart = if (displayName.startsWith(moduleName)) moduleName.length else displayName.length
        val namePart = displayName.substring(0, infoStart)
        val infoPart = displayName.substring(infoStart)

        RenderUtils.drawGradientText(graphics, namePart, x, y, y.toInt(), true, alpha)
        if (infoPart.isEmpty()) {
            return
        }

        val infoX = x + RenderUtils.getTextWidthFloat(namePart)
        RenderUtils.drawText(graphics, infoPart, infoX, y, withAlpha(infoColor.getColor(), alpha), true)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
    }
}
