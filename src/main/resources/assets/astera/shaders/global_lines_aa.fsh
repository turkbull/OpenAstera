#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec4 vertexColor;
layout(location = 1) flat in float halfWidth;
layout(location = 2) noperspective in float edgeDistance;
layout(location = 3) in float sphericalVertexDistance;
layout(location = 4) in float cylindricalVertexDistance;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 color = vertexColor * ColorModulator;

    float coverage = clamp(halfWidth - abs(edgeDistance) + 0.5, 0.0, 1.0);
    color.a *= coverage;

    if (color.a < 0.001) {
        discard;
    }

    fragColor = apply_fog(
        color,
        sphericalVertexDistance,
        cylindricalVertexDistance,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd,
        FogColor
    );
}
