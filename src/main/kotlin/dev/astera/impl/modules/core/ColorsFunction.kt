package dev.astera.impl.modules.core

import dev.astera.api.core.Category
import dev.astera.api.core.ColorConfigs
import dev.astera.api.core.EnumConfigs
import dev.astera.api.core.Module
import dev.astera.api.core.NumberConfigs
import java.awt.Color

object ColorsFunction : Module("Colors", "Global client colors", Category.CORE, 0, true, isMandatory = true) {
    enum class ColorMode {
        STATIC,
        STEP
    }

    private val globalColor = ColorConfigs("Main Color", "The main color of the client", Color(255, 159, 175, 255).rgb)
    private val mode = EnumConfigs("Mode", "Global color mode", ColorMode.STATIC)
    private val stepColor = ColorConfigs("Step Color", "Secondary step color", Color(84, 174, 255, 255).rgb) {
        mode.getValue() == ColorMode.STEP
    }
    private val stepLength = NumberConfigs("Step Length", "Gradient step length", 0.1, 0.1, 2.0, 1) {
        mode.getValue() == ColorMode.STEP
    }
    private val stepSpeed = NumberConfigs("Step Speed", "Gradient step speed", 1.0, 0.1, 10.0, 1) {
        mode.getValue() == ColorMode.STEP
    }

    init {
        registerSettings(globalColor, mode, stepColor, stepLength, stepSpeed)
    }

    fun isStep(): Boolean = mode.getValue() == ColorMode.STEP

    @JvmStatic
    @JvmOverloads
    fun getColor(offset: Float = 0f): Int {
        val alpha = (globalColor.getValue() ushr 24) and 0xFF
        return getColor(offset, alpha)
    }

    @JvmStatic
    fun getColor(offset: Int): Int = getColor(offset.toFloat())

    @JvmStatic
    fun getColor(offset: Int, alpha: Int): Int = getColor(offset.toFloat(), alpha)

    @JvmStatic
    fun getColor(offset: Float, alpha: Int): Int {
        return resolveColor(offset, alpha).rgb
    }

    fun getStaticColor(): Int = getStaticColor((globalColor.getValue() ushr 24) and 0xFF)

    fun getStaticColor(alpha: Int): Int {
        val base = Color(globalColor.getValue(), true)
        return Color(base.red, base.green, base.blue, alpha.coerceIn(0, 255)).rgb
    }

    private fun resolveColor(offset: Float, alpha: Int): Color {
        val resolved = when (mode.getValue()) {
            ColorMode.STATIC -> Color(globalColor.getValue(), true)
            ColorMode.STEP -> resolveStepColor(offset)
        }
        return withAlpha(resolved, alpha)
    }

    private fun resolveStepColor(offset: Float): Color {
        val length = stepLength.getValue().toFloat().coerceAtLeast(0.1f)
        val speed = stepSpeed.getValue().toFloat()
        val phase = Math.cos(Math.toRadians((offset / length) + ((System.currentTimeMillis() * 0.1) * speed)))
        val progress = ((phase + 1.0) / 2.0).toFloat()
        return interpolate(progress, Color(globalColor.getValue(), true), Color(stepColor.getValue(), true))
    }

    private fun interpolate(progress: Float, start: Color, end: Color): Color {
        val amount = progress.coerceIn(0f, 1f)
        val red = (start.red + (end.red - start.red) * amount).toInt().coerceIn(0, 255)
        val green = (start.green + (end.green - start.green) * amount).toInt().coerceIn(0, 255)
        val blue = (start.blue + (end.blue - start.blue) * amount).toInt().coerceIn(0, 255)
        val alpha = (start.alpha + (end.alpha - start.alpha) * amount).toInt().coerceIn(0, 255)
        return Color(red, green, blue, alpha)
    }

    private fun withAlpha(color: Color, alpha: Int): Color {
        return Color(color.red, color.green, color.blue, alpha.coerceIn(0, 255))
    }
}

