package dev.astera.impl.modules.movement

import dev.astera.api.core.Category
import dev.astera.api.core.Module
import dev.astera.api.utils.client.InventoryUtil
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.Items

object KeyPearlFunction : Module("KeyPearl", "Throws a pearl when enabled.", Category.MOVEMENT) {
    override fun onEnable() {
        val player = mc.player
        if (player == null) {
            disable()
            return
        }

        val oldSlot = player.inventory.selectedSlot
        val hotbarPearlSlot = InventoryUtil.findItem(Items.ENDER_PEARL, InventoryUtil.HOTBAR_START, InventoryUtil.HOTBAR_END)

        if (hotbarPearlSlot != -1) {
            player.inventory.selectedSlot = hotbarPearlSlot
            mc.gameMode?.useItem(player, InteractionHand.MAIN_HAND)
            player.inventory.selectedSlot = oldSlot
            disable()
            return
        }

        val inventoryPearlSlot = InventoryUtil.findItemInInventory(Items.ENDER_PEARL)
        if (inventoryPearlSlot != -1) {
            InventoryUtil.swapSlots(inventoryPearlSlot, oldSlot)
            mc.gameMode?.useItem(player, InteractionHand.MAIN_HAND)
            InventoryUtil.swapSlots(inventoryPearlSlot, oldSlot)
        }

        disable()
    }
}
