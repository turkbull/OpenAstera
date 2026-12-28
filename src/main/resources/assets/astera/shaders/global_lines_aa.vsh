#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec3 Normal;
layout(location = 3) in float LineWidth;

layout(location = 0) out vec4 vertexColor;
layout(location = 1) flat out float halfWidth;
layout(location = 2) noperspective out float edgeDistance;
layout(location = 3) out float sphericalVertexDistance;
layout(location = 4) out float cylindricalVertexDistance;

const float VIEW_SHRINK = 1.0 - (1.0 / 256.0);

void main() {
    vec4 viewStart = ModelViewMat * vec4(Position, 1.0);
    vec4 viewEnd   = ModelViewMat * vec4(Position + Normal, 1.0);

    vec4 linePosStart = ProjMat * vec4(viewStart.xyz * VIEW_SHRINK, viewStart.w);
    vec4 linePosEnd   = ProjMat * vec4(viewEnd.xyz * VIEW_SHRINK, viewEnd.w);

    vec3 ndc1 = linePosStart.xyz / linePosStart.w;
    vec3 ndc2 = linePosEnd.xyz   / linePosEnd.w;

    vec2 screenDelta = (ndc2.xy - ndc1.xy) * ScreenSize;
    float len = length(screenDelta);
    vec2 dir = len > 0.0001 ? (screenDelta / len) : vec2(1.0, 0.0);
    vec2 lineNormal = vec2(-dir.y, dir.x);

    halfWidth = LineWidth * 0.5;
    float expand = halfWidth + 1.0;

    float side = ((gl_VertexID & 1) == 0) ? 1.0 : -1.0;

    vec2 offset = lineNormal * side * (expand * 2.0) / ScreenSize;

    gl_Position = vec4((ndc1 + vec3(offset, 0.0)) * linePosStart.w, linePosStart.w);
    edgeDistance = side * expand;

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = Color;
}
