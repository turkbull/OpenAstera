package dev.astera.api.utils.render

import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.resources.Identifier
import java.util.Optional

object Pipelines {
    private val GUI_TTF_FONT_SNIPPET: RenderPipeline.Snippet = RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(Optional.empty<DepthStencilState>())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withShaderDefine("IS_GUI")
        .buildSnippet()

    val GLOBAL_QUADS_PIPELINE: RenderPipeline = RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withLocation(Identifier.fromNamespaceAndPath("astera", "pipelines/global_quads"))
        .withVertexShader("core/position_color")
        .withFragmentShader("core/position_color")
        .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withCull(false)
        .build()

    val GLOBAL_LINES_PIPELINE: RenderPipeline = RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withBindGroupLayout(BindGroupLayouts.FOG)
        .withLocation(Identifier.fromNamespaceAndPath("astera", "pipelines/global_lines"))
        .withVertexShader(Identifier.fromNamespaceAndPath("astera", "global_lines_aa"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("astera", "global_lines_aa"))
        .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
        .withPrimitiveTopology(PrimitiveTopology.LINES)
        .withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withCull(false)
        .build()

    val TTF_FONT_AA_PIPELINE: RenderPipeline = RenderPipeline.builder(GUI_TTF_FONT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath("astera", "pipelines/ttf_font_aa"))
        .withVertexShader(Identifier.fromNamespaceAndPath("astera", "ttf_font"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("astera", "ttf_font_aa"))
        .withCull(false)
        .build()

    val TTF_FONT_NO_AA_PIPELINE: RenderPipeline = RenderPipeline.builder(GUI_TTF_FONT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath("astera", "pipelines/ttf_font_no_aa"))
        .withVertexShader(Identifier.fromNamespaceAndPath("astera", "ttf_font"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("astera", "ttf_font_no_aa"))
        .withCull(false)
        .build()
}
