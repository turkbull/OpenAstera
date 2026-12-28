package dev.astera.impl.modules.combat

import dev.astera.api.core.*
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.Render3DEvent
import dev.astera.api.event.impl.client.UpdateEvent
import dev.astera.api.event.impl.player.PositionEvent
import dev.astera.api.manager.RotationManager
import dev.astera.api.utils.client.InventoryUtil
import dev.astera.api.utils.client.PacketUtil
import dev.astera.api.utils.player.rotation.Rotation
import dev.astera.api.utils.render.WorldRenderUtils
import dev.astera.impl.modules.core.AntiCheatFunction
import net.minecraft.tags.ItemTags
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.component.SwingAnimation
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.*
import net.minecraft.world.level.Level
import net.sledge.mixin.accessors.ClientPlayerInteractionManagerAccessor
import net.sledge.mixin.accessors.LivingEntityAccessor
import java.awt.Color

object KillAuraFunction : Module(
    "KillAura",
    "Automatically attacks entities if they meet specified requirements.",
    Category.COMBAT
) {
    val autoSwitch = EnumConfigs("Switch", "Mode for automatically switching to a weapon", SwitchMode.REQUIRE)
    val hitDelay = EnumConfigs("HitDelay", "Delay between attacks", HitDelay.VANILLA)
    val speed = NumberConfigs("Speed", "Speed for custom hit delay", 20.0, 0.1, 20.0, 1) { hitDelay.getValue() == HitDelay.CUSTOM }
    val rotate = EnumConfigs("Rotate", "Rotation mode", RotateMode.HOLD)
    val swing = EnumConfigs("Swing", "Hand to swing", SwingMode.MAINHAND)
    val range = NumberConfigs("Range", "Maximum attack range", 6.0, 0.0, 12.0, 1)
    val raytrace = BooleanConfigs("Raytrace", "Only attack visible entities", false)
    val wallsRange = NumberConfigs("WallsRange", "Maximum range through walls", 5.0, 0.0, 12.0, 1) { !raytrace.getValue() }
    val ticksExisted = NumberConfigs("TicksExisted", "Minimum ticks existed for target", 50.0, 0.0, 240.0, 0)

    val targetsGroup = GroupConfigs("Targets", "Entity target settings")
    val players = BooleanConfigs("Players", "Target players", true)
    val friends = BooleanConfigs("Friends", "Target friends", false)
    val animals = BooleanConfigs("Animals", "Target animals", false)
    val hostiles = BooleanConfigs("Hostiles", "Target hostiles", true)
    val invisibles = BooleanConfigs("Invisibles", "Target invisible entities", false)

    val renderGroup = GroupConfigs("Render", "Target rendering settings")
    val renderMode = EnumConfigs("RenderMode", "Rendering style", RenderMode.BOTH)
    val fillColor = ColorConfigs("FillColor", "Fill color", Color(255, 0, 0, 50).rgb) { renderMode.getValue() != RenderMode.NONE && renderMode.getValue() != RenderMode.OUTLINE }
    val outlineColor = ColorConfigs("OutlineColor", "Outline color", Color(255, 0, 0, 150).rgb) { renderMode.getValue() != RenderMode.NONE && renderMode.getValue() != RenderMode.FILL }

    private val pauseEat = BooleanConfigs("PauseEat", "Pause while eating.", false)

    var target: Entity? = null
    private var lastAttackTime = 0L
    private var targetSearchTick = Int.MIN_VALUE
    private var cachedTarget: Entity? = null

    init {
        targetsGroup.registerSettings(players, friends, animals, hostiles, invisibles)
        renderGroup.registerSettings(renderMode, fillColor, outlineColor)
        registerSettings(autoSwitch, hitDelay, speed, rotate, swing, pauseEat, range, raytrace, wallsRange, ticksExisted, targetsGroup, renderGroup)
    }

    override fun onDisable() {
        target = null
        cachedTarget = null
        targetSearchTick = Int.MIN_VALUE
        RotationManager.clear(this)
    }

    private fun updateTarget(player: Player, level: Level): Entity? {
        val currentTick = player.tickCount
        if (currentTick == targetSearchTick) return cachedTarget

        val searchRange = range.getValue()
        val minTicks = ticksExisted.getValue().toInt()
        val potentialTargets = level.getEntitiesOfClass(Entity::class.java, player.boundingBox.inflate(searchRange)) { entity ->
            entity != player &&
                entity.isAlive &&
                (entity !is LivingEntity || entity.health > 0f) &&
                entity.tickCount >= minTicks &&
                isValidTarget(entity) &&
                canTarget(entity)
        }

        val found = potentialTargets.minByOrNull { player.distanceToSqr(it) }
        cachedTarget = found
        target = found
        targetSearchTick = currentTick
        return found
    }

    @EventHandler(priority = Int.MAX_VALUE)
    fun onPositionPre(event: PositionEvent.Pre) {
        val player = mc.player ?: return
        val level = mc.level ?: return

        if (AntiCheatFunction.shouldPauseOnEat(pauseEat)) {
            target = null
            cachedTarget = null
            RotationManager.clear(this)
            return
        }

        val targetEntity = updateTarget(player, level) ?: run {
            RotationManager.clear(this)
            return
        }

        // Weapon check
        if (autoSwitch.getValue() == SwitchMode.REQUIRE && !isWeapon(player.mainHandItem)) {
            RotationManager.clear(this)
            return
        }

        val mode = rotate.getValue()
        if (mode == RotateMode.NONE || mode == RotateMode.PACKET) {
            RotationManager.clear(this)
            return
        }

        val willAttack = shouldAttack(targetEntity)

        // Don't hijack rotation while flying with Elytra or using an item (eating, shooting bow, blocking, etc.)
        // unless we are actually striking this tick!
        if (player.isFallFlying && !willAttack) {
            RotationManager.clear(this)
            return
        }

        if (player.isUsingItem && !willAttack) {
            RotationManager.clear(this)
            return
        }

        // NORMAL mode: only rotate when actually attacking
        if (mode == RotateMode.NORMAL && !willAttack) {
            RotationManager.clear(this)
            return
        }

        // Request rotation BEFORE RotationManager.pre (which runs at Int.MAX_VALUE - 1 in the same tick)
        val aimPoint = targetEntity.boundingBox.center
        val rotations = Rotation.getRotations(player.eyePosition, aimPoint)
        val auraPriority = RotationManager.Prior.getPrior(RotationManager.Prior.Aura)
        RotationManager.request(rotations, this, RotationManager.RequestKind.ATTACK, priority = auraPriority, snap = AntiCheatFunction.movementFix.getValue())
    }

    @EventHandler
    fun onUpdate(event: UpdateEvent) {
        val player = mc.player ?: return
        val level = mc.level ?: return

        if (AntiCheatFunction.shouldPauseOnEat(pauseEat)) {
            target = null
            cachedTarget = null
            RotationManager.clear(this)
            return
        }

        val targetEntity = updateTarget(player, level) ?: run {
            RotationManager.clear(this)
            return
        }

        // Attack requirement checks
        if (autoSwitch.getValue() == SwitchMode.REQUIRE && !isWeapon(player.mainHandItem)) {
            target = null
            RotationManager.clear(this)
            return
        }

        if (shouldAttack(targetEntity)) {
            val mode = rotate.getValue()
            if (mode == RotateMode.PACKET) {
                val aimPoint = targetEntity.boundingBox.center
                val rotations = Rotation.getRotations(player.eyePosition, aimPoint)
                RotationManager.silent(rotations[0], rotations[1]) {
                    attack(targetEntity)
                }
            } else {
                attack(targetEntity)
                if (mode == RotateMode.NORMAL) {
                    RotationManager.clear(this)
                }
            }
        }
    }

    fun canTarget(entity: Entity): Boolean {
        val player = mc.player ?: return false
        val aimPoint = entity.boundingBox.center
        val distToHitbox = player.eyePosition.distanceTo(aimPoint)

        val maxRange = range.getValue()
        val maxWallsRange = wallsRange.getValue()

        if (distToHitbox > maxRange) return false
        if (!player.hasLineOfSight(entity)) {
            if (raytrace.getValue()) return false
            if (distToHitbox > maxWallsRange) return false
        }
        return true
    }

    fun isValidTarget(entity: Entity): Boolean {
        val player = mc.player ?: return false
        if (entity == player) return false
        if (entity is Player) {
            if (!players.getValue()) return false
            if (dev.astera.api.manager.FriendManager.isFriend(entity.name.string)) return friends.getValue()
            return if (entity.isInvisible) invisibles.getValue() else true
        }
        if (entity is LivingEntity) {
            if (entity.isInvisible && !invisibles.getValue()) return false
            val isHostile = entity is Enemy
            return if (isHostile) hostiles.getValue() else animals.getValue()
        }
        return false
    }

    private fun shouldAttack(targetEntity: Entity): Boolean {
        val player = mc.player ?: return false

        val aimPoint = targetEntity.boundingBox.center
        val distToHitbox = player.eyePosition.distanceTo(aimPoint)

        if (distToHitbox > range.getValue()) {
            return false
        }

        // Delay check
        val delayReady = when (hitDelay.getValue()) {
            HitDelay.NONE -> true
            HitDelay.VANILLA -> isVanillaDelayReady(player)
            HitDelay.CUSTOM -> System.currentTimeMillis() - lastAttackTime >= (1000.0 - speed.getValue() * 50.0).toLong()
        }

        if (!delayReady) return false

        // Sync with Criticals Jump mode: pause when on ground (triggering jump), then attack as soon as player is airborne!
        if (CriticalsFunction.enabled && CriticalsFunction.mode.getValue() == CriticalsFunction.Mode.Jump) {
            if (CriticalsFunction.shouldWaitJump(player)) {
                return false
            }
        }

        return true
    }

    private fun isVanillaDelayReady(player: Player, isMaceSmash: Boolean = false): Boolean {
        if (isMaceSmash) {
            return player.getAttackStrengthScale(0.5f) >= 0.7f || player.fallDistance > 2.5
        }
        val weaponSlot = if (autoSwitch.getValue() == SwitchMode.SILENT || autoSwitch.getValue() == SwitchMode.NORMAL) {
            findWeapon()
        } else {
            player.inventory.selectedSlot
        }

        if (weaponSlot == -1 || weaponSlot == player.inventory.selectedSlot) {
            return player.getAttackStrengthScale(0.5f) >= 0.95f
        }

        val weaponStack = player.inventory.getItem(weaponSlot)
        val attackSpeed = getWeaponAttackSpeed(weaponStack)
        val requiredMs = (1000.0 / attackSpeed).toLong()
        val elapsedMs = System.currentTimeMillis() - lastAttackTime

        if (elapsedMs < requiredMs - 25) return false

        val requiredTicks = 20.0f / attackSpeed
        val ticker = (player as LivingEntityAccessor).attackStrengthTicker + 0.5f
        val tickScale = (ticker / requiredTicks).coerceIn(0.0f, 1.0f)

        return tickScale >= 0.95f
    }

    private fun getWeaponAttackSpeed(stack: ItemStack): Float {
        if (stack.isEmpty) return 4.0f
        if (stack.`is`(ItemTags.SWORDS)) return 1.6f
        if (stack.`is`(Items.MACE)) return 0.6f
        if (stack.`is`(Items.TRIDENT)) return 1.1f
        if (stack.`is`(ItemTags.AXES)) {
            return when (stack.item) {
                Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.GOLDEN_AXE -> 1.0f
                Items.IRON_AXE -> 0.9f
                Items.STONE_AXE, Items.WOODEN_AXE -> 0.8f
                else -> 1.0f
            }
        }
        return 4.0f
    }

    private fun isWeapon(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        return stack.`is`(ItemTags.SWORDS) || stack.`is`(ItemTags.AXES) || stack.`is`(Items.MACE) || stack.`is`(Items.TRIDENT)
    }

    private fun findWeapon(): Int {
        val player = mc.player ?: return -1

        val bestSword = InventoryUtil.findBestSword(InventoryUtil.HOTBAR_START, InventoryUtil.HOTBAR_END)
        if (bestSword != -1) return bestSword

        for (i in InventoryUtil.HOTBAR_START..InventoryUtil.HOTBAR_END) {
            val stack = player.inventory.getItem(i)
            if (isWeapon(stack)) return i
        }
        return -1
    }

    private fun attack(entity: Entity) {
        val player = mc.player ?: return
        val gameMode = mc.gameMode ?: return

        val previousSlot = player.inventory.selectedSlot
        val weaponSlot = findWeapon()

        val shouldSwap = weaponSlot != -1 && weaponSlot != previousSlot
        val isSilent = shouldSwap && autoSwitch.getValue() == SwitchMode.SILENT
        val isNormal = shouldSwap && autoSwitch.getValue() == SwitchMode.NORMAL

        if (isSilent || isNormal) {
            switchSlot(weaponSlot)
        }

        try {
            gameMode.attack(player, entity)

            when (swing.getValue()) {
                SwingMode.MAINHAND -> player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false)
                SwingMode.OFFHAND -> player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false)
                SwingMode.BOTH -> {
                    player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false)
                    player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false)
                }
                SwingMode.PACKET -> PacketUtil.sendSwing(InteractionHand.MAIN_HAND)
                else -> {}
            }
        } finally {
            if (isSilent) {
                switchSlot(previousSlot)
            }
        }

        lastAttackTime = System.currentTimeMillis()
    }

    private fun switchSlot(slot: Int) {
        val player = mc.player ?: return
        val gameMode = mc.gameMode ?: return
        player.inventory.selectedSlot = slot
        (gameMode as ClientPlayerInteractionManagerAccessor).invokeSyncSelectedSlot()
    }

    @EventHandler
    fun onRender3D(event: Render3DEvent) {
        val entity = target ?: return
        if (renderMode.getValue() == RenderMode.NONE) return

        val box = entity.boundingBox
        if (renderMode.getValue() == RenderMode.FILL || renderMode.getValue() == RenderMode.BOTH) {
            WorldRenderUtils.drawBoxFilled(event.matrix, box, Color(fillColor.getColor(), true))
        }
        if (renderMode.getValue() == RenderMode.OUTLINE || renderMode.getValue() == RenderMode.BOTH) {
            WorldRenderUtils.drawBox(event.matrix, box, Color(outlineColor.getColor(), true), 1.5)
        }
    }

    enum class SwitchMode { NONE, NORMAL, SILENT, REQUIRE }
    enum class HitDelay { NONE, VANILLA, CUSTOM }
    enum class RotateMode { NONE, NORMAL, HOLD, PACKET }
    enum class SwingMode { NONE, PACKET, MAINHAND, OFFHAND, BOTH }
    enum class RenderMode { NONE, FILL, OUTLINE, BOTH }
}
