package dev.astera.api.utils.render

import dev.astera.impl.modules.core.FontFunction
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypeFactory
import net.minecraft.resources.Identifier

object Layers {
    fun getTtfFontLayer(texture: Identifier): RenderType {
        val pipeline = if (FontFunction.antiAliasing.getValue()) {
            Pipelines.TTF_FONT_AA_PIPELINE
        } else {
            Pipelines.TTF_FONT_NO_AA_PIPELINE
        }

        return RenderTypeFactory.create(
            if (FontFunction.antiAliasing.getValue()) "astera_ttf_text_aa" else "astera_ttf_text_no_aa",
            RenderSetup.nonOitBuilder(pipeline)
                .withTexture("Sampler0", texture)
                .createRenderSetup()
        )
    }

    fun getTtfFontLayer(atlas: dev.astera.api.utils.render.font.TtfGlyphAtlas): RenderType {
        val pipeline = if (FontFunction.antiAliasing.getValue()) {
            Pipelines.TTF_FONT_AA_PIPELINE
        } else {
            Pipelines.TTF_FONT_NO_AA_PIPELINE
        }

        return RenderTypeFactory.create(
            if (FontFunction.antiAliasing.getValue()) "astera_ttf_text_aa" else "astera_ttf_text_no_aa",
            RenderSetup.nonOitBuilder(pipeline)
                .withTexture("Sampler0", atlas.textureId) { atlas.sampler() }
                .createRenderSetup()
        )
    }
}
