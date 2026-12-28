package dev.astera.api.utils.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.InteractionHand
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.sledge.mixin.accessors.ClientPlayerInteractionManagerAccessor
import java.util.EnumSet
import java.util.function.BiPredicate
import java.util.function.Consumer
import java.util.function.Predicate

object InventoryUtil {
    private val mc = Minecraft.getInstance()

    const val HOTBAR_START = 0
    const val HOTBAR_END = 8
    const val INVENTORY_START = 9
    const val INVENTORY_END = 35
    const val OFFHAND_SLOT = 40

    val NONE = Result(-1, ItemStack.EMPTY, ResultType.NONE)

    val HOTBAR_SCOPE: EnumSet<ResultType> = EnumSet.of(ResultType.OFFHAND, ResultType.HOTBAR)
    val INVENTORY_SCOPE: EnumSet<ResultType> = EnumSet.of(ResultType.OFFHAND, ResultType.INVENTORY)
    val FULL_SCOPE: EnumSet<ResultType> = EnumSet.of(ResultType.OFFHAND, ResultType.HOTBAR, ResultType.INVENTORY)

    private val STRATEGIES = listOf<SwapStrategy>(
        // HoldingStrategy.INSTANCE,
        // HotbarStrategy.INSTANCE,
        // InventoryStrategy.INSTANCE
    )

    fun cursor(): ItemStack {
        return mc.player?.containerMenu?.carried ?: ItemStack.EMPTY
    }

    fun selected(): Int {
        return mc.player?.inventory?.selectedSlot ?: 0
    }

    fun inPlayerInventoryMenu(): Boolean {
        val player = mc.player ?: return false
        return player.containerMenu === player.inventoryMenu
    }

    fun click(slot: Int, button: Int, type: ContainerInput) {
        val id = mc.player?.containerMenu?.containerId ?: return
        mc.gameMode?.handleContainerInput(id, slot, button, type, mc.player!!)
    }

    fun withSwap(result: Result, action: Runnable) {
        withSwap(result, Consumer { action.run() })
    }

    fun withSwap(result: Result, action: Consumer<Result>) {
        val lastSlot = selected()
        if (swap(result)) {
            action.accept(result)
            swapBack(result, lastSlot)
        }
    }

    fun swap(to: Int) {
        if (to < 0 || to > 8) return
        mc.player?.inventory?.selectedSlot = to
    }

    private var lastClickTick = -1
    private var clicksThisTick = 0
    private const val MAX_CLICKS_PER_TICK = 6

    fun canSendContainerClick(): Boolean {
        val player = mc.player ?: return false
        val currentTick = player.tickCount
        if (currentTick != lastClickTick) {
            lastClickTick = currentTick
            clicksThisTick = 0
        }
        return clicksThisTick < MAX_CLICKS_PER_TICK
    }

    fun registerContainerClick() {
        val player = mc.player ?: return
        val currentTick = player.tickCount
        if (currentTick != lastClickTick) {
            lastClickTick = currentTick
            clicksThisTick = 0
        }
        clicksThisTick++
    }

    fun switchSlot(mode: String, slot: Int, previousSlot: Int) {
        val player = mc.player ?: return
        val gameMode = mc.gameMode ?: return
        val connection = mc.connection ?: return

        if (mode.equals("None", ignoreCase = true)) return
        if (slot == -1 || previousSlot == -1 || slot == previousSlot) return

        if (mode.equals("Normal", ignoreCase = true)
            && player.isUsingItem
            && player.usedItemHand == InteractionHand.MAIN_HAND
        ) {
            player.releaseUsingItem()
        }

        when (mode.uppercase()) {
            "NORMAL" -> {
                player.inventory.selectedSlot = slot
                (gameMode as ClientPlayerInteractionManagerAccessor).invokeSyncSelectedSlot()
            }

            "SILENT" -> connection.send(ServerboundSetCarriedItemPacket(slot))
            "ALTERNATIVE", "INVENTORY" -> {
                if (slot in HOTBAR_START..HOTBAR_END) {
                    connection.send(ServerboundSetCarriedItemPacket(slot))
                } else {
                    swap("Swap", slot, previousSlot)
                }
            }
        }
    }

    fun switchBack(mode: String, slot: Int, previousSlot: Int) {
        val player = mc.player ?: return
        val gameMode = mc.gameMode ?: return
        val connection = mc.connection ?: return

        if (mode.equals("None", ignoreCase = true)) return
        if (slot == -1 || previousSlot == -1 || slot == previousSlot) return

        when (mode.uppercase()) {
            "NORMAL" -> {
                player.inventory.selectedSlot = previousSlot
                (gameMode as ClientPlayerInteractionManagerAccessor).invokeSyncSelectedSlot()
            }

            "SILENT" -> {
                connection.send(ServerboundSetCarriedItemPacket(previousSlot))
            }

            "ALTERNATIVE", "INVENTORY" -> {
                if (slot in HOTBAR_START..HOTBAR_END) {
                    connection.send(ServerboundSetCarriedItemPacket(previousSlot))
                } else {
                    swap("Swap", slot, previousSlot)
                }
            }
        }
    }

    fun swap(mode: String, slot: Int, targetSlot: Int) {
        val player = mc.player ?: return
        val gameMode = mc.gameMode ?: return
        val containerId = player.containerMenu.containerId

        if (!canSendContainerClick()) return

        when (mode) {
            "Pickup" -> {
                registerContainerClick()
                gameMode.handleContainerInput(containerId, indexToSlot(slot), 0, ContainerInput.PICKUP, player)
                if (canSendContainerClick()) {
                    registerContainerClick()
                    gameMode.handleContainerInput(containerId, indexToSlot(targetSlot), 0, ContainerInput.PICKUP, player)
                }
                if (canSendContainerClick()) {
                    registerContainerClick()
                    gameMode.handleContainerInput(containerId, indexToSlot(slot), 0, ContainerInput.PICKUP, player)
                }
            }

            "Swap" -> {
                registerContainerClick()
                gameMode.handleContainerInput(containerId, indexToSlot(slot), targetSlot, ContainerInput.SWAP, player)
            }
        }
    }

    fun swapToOffhand(slot: Int): Boolean {
        val player = mc.player ?: return false
        val gameMode = mc.gameMode ?: return false
        if (player.containerMenu !== player.inventoryMenu) return false
        if (slot !in HOTBAR_START..INVENTORY_END) return false
        if (!cursor().isEmpty) return false
        if (!canSendContainerClick()) return false

        registerContainerClick()
        gameMode.handleContainerInput(
            player.containerMenu.containerId,
            indexToSlot(slot),
            OFFHAND_SLOT,
            ContainerInput.SWAP,
            player
        )
        return true
    }

    fun indexToSlot(index: Int): Int {
        if (index in HOTBAR_START..HOTBAR_END) {
            return 36 + index
        }
        if (index == OFFHAND_SLOT) {
            return 45
        }
        return index
    }

    fun findFastestItem(blockState: BlockState, start: Int, end: Int): Int {
        val player = mc.player ?: return -1
        var bestScore = -1.0
        var bestSlot = -1

        for (i in start..end) {
            val score = player.inventory.getItem(i).getDestroySpeed(blockState).toDouble()
            if (score > bestScore) {
                bestScore = score
                bestSlot = i
            }
        }

        return bestSlot
    }

    fun swap(result: Result): Boolean {
        for (strategy in STRATEGIES) {
            if (strategy.swap(result)) return true
        }
        return false
    }

    fun swapBack(result: Result, last: Int): Boolean {
        for (strategy in STRATEGIES) {
            if (strategy.swapBack(last, result)) return true
        }
        return false
    }

    fun find(target: Item, scopes: EnumSet<ResultType>): Result {
        return find(Predicate { stack: ItemStack -> stack.`is`(target) }, scopes)
    }

    fun find(predicate: Predicate<ItemStack>, scopes: EnumSet<ResultType>): Result {
        return find(BiPredicate { item: ItemStack, scope: ResultType -> scopes.contains(scope) && predicate.test(item) })
    }

    fun find(predicate: BiPredicate<ItemStack, ResultType>): Result {
        val offhand = mc.player?.offhandItem ?: ItemStack.EMPTY
        if (predicate.test(offhand, ResultType.OFFHAND)) {
            return Result.fromOffhand(offhand)
        }

        for (i in 0 until 36) {
            val item = mc.player?.inventory?.getItem(i) ?: ItemStack.EMPTY
            val type = if (i < 9) ResultType.HOTBAR else ResultType.INVENTORY
            if (predicate.test(item, type)) {
                return Result(i, item, type)
            }
        }

        return NONE
    }

    fun findItem(item: Item): Int {
        return findItem(item, HOTBAR_START, INVENTORY_END)
    }

    fun findItemInInventory(item: Item): Int {
        return findItem(item, INVENTORY_START, INVENTORY_END)
    }

    fun findItem(item: Item, start: Int, end: Int): Int {
        val player = mc.player ?: return -1

        for (i in end downTo start) {
            if (player.inventory.getItem(i).item == item) {
                return i
            }
        }

        return -1
    }

    fun findInventory(item: Item, count: Int): Int {
        val player = mc.player ?: return -1

        for (i in INVENTORY_END downTo INVENTORY_START) {
            val stack = player.inventory.getItem(i)
            if (stack.item != item) continue
            if (stack.count < count) continue
            return i
        }

        return -1
    }

    fun inInventoryScreen(): Boolean {
        val screen = mc.gui.screen()
        return screen is InventoryScreen ||
            screen is CreativeModeInventoryScreen ||
            screen is AbstractContainerScreen<*>
    }

    fun swapSlots(fromSlot: Int, toSlot: Int) {
        swap("Pickup", fromSlot, toSlot)
    }

    fun countItem(item: Item): Int {
        val player = mc.player ?: return 0
        var count = 0

        for (i in 0 until 36) {
            val stack = player.inventory.getItem(i)
            if (stack.item == item) {
                count += stack.count
            }
        }

        if (player.offhandItem.item == item) {
            count += player.offhandItem.count
        }

        return count
    }

    fun findBestSword(start: Int = HOTBAR_START, end: Int = HOTBAR_END): Int {
        val priority = listOf(
            Items.NETHERITE_SWORD,
            Items.DIAMOND_SWORD,
            Items.IRON_SWORD,
            Items.GOLDEN_SWORD,
            Items.STONE_SWORD,
            Items.WOODEN_SWORD
        )

        for (item in priority) {
            val slot = findItem(item, start, end)
            if (slot != -1) return slot
        }

        return -1
    }
}

enum class ResultType {
    NONE, OFFHAND, HOTBAR, INVENTORY
}

class Result(val slot: Int, val item: ItemStack, val type: ResultType) {
    companion object {
        fun fromOffhand(item: ItemStack): Result {
            return Result(-1, item, ResultType.OFFHAND)
        }
    }
}

interface SwapStrategy {
    fun swap(result: Result): Boolean
    fun swapBack(last: Int, result: Result): Boolean
}
