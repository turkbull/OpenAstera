package dev.astera.impl.elements

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.HudElement
import dev.astera.api.utils.render.font.FontUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemStack
import java.awt.Color

object ArmorHudElement : HudElement("ArmorHud", "Displays equipped armor", 70f, 70f, 72f, 16f) {
    private val showDurability = BooleanConfigs("Durability", "Show armor durability percent", true)
    private val horizontal = BooleanConfigs("Horizontal", "Render armor horizontally", true)

    init {
        registerSettings(showDurability, horizontal)
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        val player = mc.player ?: return
        val armor = arrayOf(
            player.getItemBySlot(EquipmentSlot.HEAD),
            player.getItemBySlot(EquipmentSlot.CHEST),
            player.getItemBySlot(EquipmentSlot.LEGS),
            player.getItemBySlot(EquipmentSlot.FEET)
        )

        val itemSize = 12
        val spacing = 6
        val items = armor.size

        if (horizontal.getValue()) {
            width = (items * itemSize + (items - 1) * spacing).toFloat()
            height = (itemSize + if (showDurability.getValue()) 4 else 0).toFloat()
        } else {
            width = (itemSize + if (showDurability.getValue()) 8 else 0).toFloat()
            height = (items * itemSize + (items - 1) * spacing + if (showDurability.getValue()) 4 else 0).toFloat()
        }

        val x = getX().toInt()
        val y = getY().toInt()

        armor.forEachIndexed { index, stack ->
            val offsetX = if (horizontal.getValue()) index * (itemSize + spacing) else 0
            val offsetY = if (horizontal.getValue()) 0 else index * (itemSize + spacing)

            graphics.item(stack, x + offsetX, y + offsetY)

            if (showDurability.getValue() && !stack.isEmpty && stack.maxDamage > 0) {
                drawDurability(graphics, stack, x + offsetX, y + offsetY, itemSize)
            }
        }
    }

    private fun drawDurability(graphics: GuiGraphicsExtractor, stack: ItemStack, x: Int, y: Int, itemSize: Int) {
        val max = stack.maxDamage
        val remaining = max - stack.damageValue
        val percent = ((remaining / max.toFloat()) * 100f).toInt()
        val text = "$percent%"
        val color = when {
            percent > 50 -> Color(0x55, 0xFF, 0x55)
            percent > 25 -> Color(0xFF, 0xFF, 0x55)
            else -> Color(0xFF, 0x55, 0x55)
        }

        val pose = graphics.pose()
        pose.pushMatrix()
        pose.translate(x + itemSize / 2f, y - 3f)
        pose.scale(0.5f, 0.5f)
        FontUtils.drawTextWithShadow(graphics, text, -FontUtils.getWidth(text) / 2f, 0f, color)
        pose.popMatrix()
    }
}
