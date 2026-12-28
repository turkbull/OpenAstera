package dev.astera.impl.modules.visual

import dev.astera.api.core.BooleanConfigs
import dev.astera.api.core.Category
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import dev.astera.api.event.EventHandler
import dev.astera.api.event.impl.client.ParticleEvent
import net.minecraft.core.particles.ParticleTypes

object NoRenderFunction : Module(
    "NoRender",
    "Prevents rendering certain overlays and effects.",
    Category.VISUAL
) {
    val hurtCam = NumberConfigs("HurtCam", "Multiplier applied to the hurt camera tilt.", 0.0, 0.0, 1.0, 2)
    val noBob = BooleanConfigs("NoBob", "Disables view bobbing.", true)
    val tileEntity = NumberConfigs("TileEntity", "Maximum block entity render distance.", 0.0, 0.0, 75.0, 0)
    val noFire = BooleanConfigs("NoFire", "Disables the fire overlay.", true)
    val noBackground = BooleanConfigs("NoBackground", "Disables screen backgrounds while in-game.", true)
    val noTotemParticle = BooleanConfigs("NoPopParticle", "Disables totem pop particles.", false)
    val noPotionParticle = BooleanConfigs("NoPotParticle", "Disables potion effect particles.", false)
    val noFirework = BooleanConfigs("NoFirework", "Disables firework particles.", false)
    val noWaterParticle = BooleanConfigs("NoWaterParticle", "Disables water-related particles.", true)
    val noExplosion = BooleanConfigs("NoExplosion", "Disables explosion particles.", true)
    val noBlockBreak = BooleanConfigs("NoBreakParticle", "Disables block breaking particles.", false)
    val noLiquid = BooleanConfigs("NoLiquid", "Disables underwater overlays.", false)
    val noWall = BooleanConfigs("NoWall", "Disables inside-wall overlays.", false)
    val noVignette = BooleanConfigs("NoVignette", "Disables the vignette overlay.", true)
    val noCrosshair = BooleanConfigs("NoCrosshair", "Disables the crosshair.", false)
    val noTotem = BooleanConfigs("NoTotem", "Disables the totem activation animation.", true)
    val noBossBar = BooleanConfigs("NoBoss", "Disables boss bars.", true)
    val noPortal = BooleanConfigs("NoPortalOverlay", "Disables the portal overlay.", true)
    val noPotIcon = BooleanConfigs("NoPotIcon", "Disables potion status icons.", true)
    val noFog = BooleanConfigs("NoFog", "Disables fog rendering.", true)
    val noArmor = BooleanConfigs("NoArmor", "Disables player armor rendering.", false)
    val noNausea = BooleanConfigs("NoNausea", "Disables the nausea overlay.", true)
    val noPumpkin = BooleanConfigs("NoPumpkin", "Disables the pumpkin overlay.", false)
    val noPowderedSnow = BooleanConfigs("NoPowdered", "Disables the powdered snow overlay.", false)

    init {
        registerSettings(
            hurtCam,
            noBob,
            tileEntity,
            noFire,
            noBackground,
            noTotemParticle,
            noPotionParticle,
            noFirework,
            noWaterParticle,
            noExplosion,
            noBlockBreak,
            noLiquid,
            noWall,
            noVignette,
            noCrosshair,
            noTotem,
            noBossBar,
            noPortal,
            noPotIcon,
            noFog,
            noArmor,
            noNausea,
            noPumpkin,
            noPowderedSnow
        )
    }

    @EventHandler
    fun onParticle(event: ParticleEvent) {
        if (mc.level == null || mc.player == null) return

        val shouldCancel = when (event.particle.type) {
            ParticleTypes.EXPLOSION,
            ParticleTypes.EXPLOSION_EMITTER -> noExplosion.getValue()

            ParticleTypes.TOTEM_OF_UNDYING -> noTotemParticle.getValue()
            ParticleTypes.ENTITY_EFFECT -> noPotionParticle.getValue()
            ParticleTypes.FIREWORK -> noFirework.getValue()

            ParticleTypes.RAIN,
            ParticleTypes.DRIPPING_DRIPSTONE_WATER,
            ParticleTypes.DRIPPING_WATER,
            ParticleTypes.FALLING_DRIPSTONE_WATER,
            ParticleTypes.FALLING_WATER -> noWaterParticle.getValue()

            else -> false
        }

        if (shouldCancel) {
            event.cancel()
        }
    }
}
