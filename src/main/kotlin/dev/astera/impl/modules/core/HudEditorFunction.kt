package dev.astera.impl.modules.core

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.Category
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.impl.gui.screens.HUD_PANEL
import dev.astera.api.utils.render.AnimationUtils
import net.minecraft.util.Mth

object HudEditorFunction : Module("HudEditor", "Opens the HUD editor", Category.CORE) {
    val scale = NumberConfigs("Scale", "Scales HUD elements.", 1.0, 0.5, 2.0, 2)
    val parallax = BooleanConfigs("Parallax", "Moves HUD elements slightly with camera movement", false)
    val parallaxStrength = NumberConfigs("ParallaxStrength", "HUD parallax movement strength", 2.0, 0.0, 10.0, 1) { parallax.getValue() }

    private var initializedParallax = false
    private var anchorYaw = 0f
    private var anchorPitch = 0f
    private var parallaxX = 0f
    private var parallaxY = 0f

    init {
        registerSettings(scale, parallax, parallaxStrength)
    }

    override fun onEnable() {
        mc.gui.setScreen(HUD_PANEL())
        disable()
    }

    fun updateParallax() {
        val player = mc.player
        if (!parallax.getValue() || player == null) {
            resetParallax()
            return
        }

        val partialTick = mc.deltaTracker.getGameTimeDeltaPartialTick(false)
        val currentYaw = Mth.rotLerp(partialTick, player.yRotO, player.yRot)
        val currentPitch = Mth.lerp(partialTick, player.xRotO, player.xRot)

        if (!initializedParallax) {
            anchorYaw = currentYaw
            anchorPitch = currentPitch
            initializedParallax = true
            return
        }

        val returnFactor = AnimationUtils.frameFactor(PARALLAX_RETURN_SPEED)
        anchorYaw += Mth.wrapDegrees(currentYaw - anchorYaw) * returnFactor
        anchorPitch += (currentPitch - anchorPitch) * returnFactor

        val strength = parallaxStrength.getValue().toFloat()
        val maxOffset = strength * 4f
        val yawGap = Mth.wrapDegrees(currentYaw - anchorYaw)
        val pitchGap = currentPitch - anchorPitch
        val targetX = (-yawGap * strength).coerceIn(-maxOffset, maxOffset)
        val targetY = (-pitchGap * strength).coerceIn(-maxOffset, maxOffset)

        parallaxX = AnimationUtils.animate(parallaxX, targetX, PARALLAX_FOLLOW_SPEED, PARALLAX_THRESHOLD)
        parallaxY = AnimationUtils.animate(parallaxY, targetY, PARALLAX_FOLLOW_SPEED, PARALLAX_THRESHOLD)
    }

    fun getParallaxX(): Float = parallaxX

    fun getParallaxY(): Float = parallaxY

    private fun resetParallax() {
        initializedParallax = false
        anchorYaw = 0f
        anchorPitch = 0f
        parallaxX = 0f
        parallaxY = 0f
    }

    private const val PARALLAX_FOLLOW_SPEED = 0.3f
    private const val PARALLAX_RETURN_SPEED = 0.2f
    private const val PARALLAX_THRESHOLD = 0.005f
}
