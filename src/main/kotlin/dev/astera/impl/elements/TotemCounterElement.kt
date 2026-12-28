package dev.astera.impl.elements

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.HudElement
import dev.astera.api.utils.render.RenderUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

object TotemCounterElement : HudElement("TotemCounter", "Displays totem count", 50f, 20f, 18f, 18f) {
    private val showIcon = BooleanConfigs("Icon", "Render a totem icon instead of plain text", true)

    init {
        registerSettings(showIcon)
    }

    override fun refreshDimensions() {
        if (showIcon.getValue()) {
            width = 18f
            height = 18f
            return
        }

        val text = countTotems().toString()
        width = RenderUtils.getTextWidth(text).toFloat()
        height = RenderUtils.getTextHeight()
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        val player = mc.player ?: return
        val text = countTotems().toString()
        refreshDimensions()

        val x = getX().toInt()
        val y = getY().toInt()

        if (showIcon.getValue()) {
            val totem = ItemStack(Items.TOTEM_OF_UNDYING)
            graphics.item(totem, x, y)
            graphics.itemDecorations(mc.font, totem, x, y, text)
            return
        }

        RenderUtils.drawGradientText(graphics, text, x.toFloat(), y.toFloat(), y)
    }

    private fun countTotems(): Int {
        val player = mc.player ?: return 0
        var count = 0

        for (slot in 0 until 36) {
            val stack = player.inventory.getItem(slot)
            if (stack.item == Items.TOTEM_OF_UNDYING) {
                count += stack.count
            }
        }

        val offhand = player.offhandItem
        if (offhand.item == Items.TOTEM_OF_UNDYING) {
            count += offhand.count
        }

        return count
    }
}
