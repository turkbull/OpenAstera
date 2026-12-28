package dev.astera.impl.elements

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.HudElement
import dev.astera.api.utils.client.InventoryUtil
import dev.astera.api.utils.render.RenderUtils
import dev.astera.impl.modules.core.FontFunction
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import java.awt.Color
import kotlin.math.ceil
import kotlin.math.max

object ItemCounterElement : HudElement(
    "ItemCounter",
    "Displays crystal, totem, XP, obsidian, and gapple counts with item textures",
    100f,
    100f,
    120f,
    20f
) {
    private val orientation = EnumConfigs("Orientation", "Layout direction mode", Orientation.HORIZONTAL)
    private val countStyle = EnumConfigs("Style", "Count display style", CountStyle.SIDE)

    private val showCrystals = BooleanConfigs("Crystals", "Display End Crystal count", true)
    private val showTotems = BooleanConfigs("Totems", "Display Totem of Undying count", true)
    private val showXP = BooleanConfigs("XP", "Display Experience Bottle count", true)
    private val showObsidian = BooleanConfigs("Obsidian", "Display Obsidian count", true)
    private val showGapples = BooleanConfigs("Gapples", "Display Golden Apple count", true)

    private val dynamicColor = BooleanConfigs("Dynamic Color", "Use HUD dynamic accent color for text", true)
    private val countColor = ColorConfigs("Count Color", "Custom text color for item counts", Color(255, 255, 255, 255).rgb, true, false, false) {
        !dynamicColor.getValue()
    }

    enum class Orientation {
        HORIZONTAL,
        VERTICAL,
        GRID
    }

    enum class CountStyle {
        SIDE,
        OVERLAY
    }

    init {
        registerSettings(
            orientation,
            countStyle,
            showCrystals,
            showTotems,
            showXP,
            showObsidian,
            showGapples,
            dynamicColor,
            countColor
        )
    }

    override fun refreshDimensions() {
        val entries = getItemEntries()
        if (entries.isEmpty()) {
            width = 40f
            height = 16f
            return
        }

        val spacing = 6f
        val style = countStyle.getValue()

        fun getItemWidth(entry: ItemEntry): Float {
            return if (style == CountStyle.SIDE) {
                16f + 2f + RenderUtils.getTextWidthFloat(entry.count.toString())
            } else {
                16f
            }
        }

        fun getItemHeight(): Float {
            return max(16f, RenderUtils.getTextHeight())
        }

        when (orientation.getValue()) {
            Orientation.HORIZONTAL -> {
                var totalW = 0f
                entries.forEachIndexed { i, entry ->
                    totalW += getItemWidth(entry)
                    if (i < entries.size - 1) totalW += spacing
                }
                width = totalW
                height = getItemHeight()
            }
            Orientation.VERTICAL -> {
                var maxW = 0f
                entries.forEach { entry ->
                    maxW = max(maxW, getItemWidth(entry))
                }
                width = maxW
                height = entries.size * getItemHeight() + (entries.size - 1) * spacing
            }
            Orientation.GRID -> {
                val cols = 3
                var maxItemW = 0f
                entries.forEach { entry ->
                    maxItemW = max(maxItemW, getItemWidth(entry))
                }
                val rows = ceil(entries.size.toFloat() / cols).toInt()
                width = (cols * maxItemW) + ((cols - 1) * spacing)
                height = (rows * getItemHeight()) + ((rows - 1) * spacing)
            }
        }
    }

    override fun onRender(graphics: GuiGraphicsExtractor) {
        refreshDimensions()
        val entries = getItemEntries()
        if (entries.isEmpty()) return

        val baseX = getX()
        val baseY = getY()
        val spacing = 6f
        val style = countStyle.getValue()

        var currentX = baseX
        var currentY = baseY

        fun getItemWidth(entry: ItemEntry): Float {
            return if (style == CountStyle.SIDE) {
                16f + 2f + RenderUtils.getTextWidthFloat(entry.count.toString())
            } else {
                16f
            }
        }

        val orientationMode = orientation.getValue()
        val itemH = max(16f, RenderUtils.getTextHeight())

        if (orientationMode == Orientation.GRID) {
            val cols = 3
            var maxItemW = 0f
            entries.forEach { entry ->
                maxItemW = max(maxItemW, getItemWidth(entry))
            }

            entries.forEachIndexed { index, entry ->
                val col = index % cols
                val row = index / cols

                val itemX = baseX + col * (maxItemW + spacing)
                val itemY = baseY + row * (itemH + spacing)

                drawItemEntry(graphics, entry, itemX, itemY)
            }
            return
        }

        entries.forEachIndexed { index, entry ->
            val itemW = getItemWidth(entry)

            drawItemEntry(graphics, entry, currentX, currentY)

            if (orientationMode == Orientation.HORIZONTAL) {
                currentX += itemW + spacing
            } else {
                currentY += itemH + spacing
            }
        }
    }

    private fun drawItemEntry(graphics: GuiGraphicsExtractor, entry: ItemEntry, x: Float, y: Float) {
        val itemX = x.toInt()
        val itemY = y.toInt()

        graphics.item(entry.stack, itemX, itemY)

        val countStr = entry.count.toString()

        if (countStyle.getValue() == CountStyle.OVERLAY) {
            graphics.itemDecorations(mc.font, entry.stack, itemX, itemY, countStr)
        } else {
            val fontYOffset = if (FontFunction.enabled) FontFunction.currentAutoYOffset() else 0.0f
            val textX = x + 18f
            val textY = y + 8f - (RenderUtils.getTextHeight() / 2f) + fontYOffset

            if (dynamicColor.getValue()) {
                RenderUtils.drawGradientText(graphics, countStr, textX, textY, textY.toInt())
            } else {
                RenderUtils.drawText(graphics, countStr, textX, textY, countColor.getColor())
            }
        }
    }

    private fun getItemEntries(): List<ItemEntry> {
        val entries = mutableListOf<ItemEntry>()
        val player = mc.player

        if (showCrystals.getValue()) {
            entries.add(
                ItemEntry(
                    stack = ItemStack(Items.END_CRYSTAL),
                    count = if (player != null) InventoryUtil.countItem(Items.END_CRYSTAL) else 64
                )
            )
        }

        if (showTotems.getValue()) {
            entries.add(
                ItemEntry(
                    stack = ItemStack(Items.TOTEM_OF_UNDYING),
                    count = if (player != null) InventoryUtil.countItem(Items.TOTEM_OF_UNDYING) else 12
                )
            )
        }

        if (showXP.getValue()) {
            entries.add(
                ItemEntry(
                    stack = ItemStack(Items.EXPERIENCE_BOTTLE),
                    count = if (player != null) InventoryUtil.countItem(Items.EXPERIENCE_BOTTLE) else 64
                )
            )
        }

        if (showObsidian.getValue()) {
            entries.add(
                ItemEntry(
                    stack = ItemStack(Items.OBSIDIAN),
                    count = if (player != null) InventoryUtil.countItem(Items.OBSIDIAN) else 64
                )
            )
        }

        if (showGapples.getValue()) {
            val count = if (player != null) {
                InventoryUtil.countItem(Items.GOLDEN_APPLE) + InventoryUtil.countItem(Items.ENCHANTED_GOLDEN_APPLE)
            } else 32

            val enchantedCount = if (player != null) InventoryUtil.countItem(Items.ENCHANTED_GOLDEN_APPLE) else 0
            val regCount = if (player != null) InventoryUtil.countItem(Items.GOLDEN_APPLE) else 32
            val stackItem = if (enchantedCount > 0 && regCount == 0) Items.ENCHANTED_GOLDEN_APPLE else Items.GOLDEN_APPLE

            entries.add(
                ItemEntry(
                    stack = ItemStack(stackItem),
                    count = count
                )
            )
        }

        return entries
    }

    private data class ItemEntry(
        val stack: ItemStack,
        val count: Int
    )
}
