#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(std140) uniform TerrainData {
    vec4 OffsetRadius;
    vec4 Sun;
    vec4 LightHaze;
    vec4 HazeColorStart;
    vec4 DepthData;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;

layout(location = 0) out vec4 vertexColor;
layout(location = 1) out vec3 toPoint;
layout(location = 2) out vec3 normal;

void main() {
    float Radius = OffsetRadius.w;
    vec3 point = Position + OffsetRadius.xyz;
    float along = length(point.xz);
    vec2 direction = along > 0.0 ? point.xz / along : vec2(0.0);
    float angle = along / Radius;
    float dip = sin(angle * 0.5);
    normal = vec3(direction.x * sin(angle), 1.0 - 2.0 * dip * dip, direction.y * sin(angle));
    point = vec3(normal.x * Radius, point.y - 2.0 * Radius * dip * dip, normal.z * Radius);
    gl_Position = ProjMat * ModelViewMat * vec4(point, 1.0);
    gl_Position.z = gl_Position.w * DepthData.x + DepthData.y;
    vertexColor = Color;
    toPoint = point;
}
