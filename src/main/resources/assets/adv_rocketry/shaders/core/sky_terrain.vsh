#version 150
in vec3 Position;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Offset;
uniform float Radius;
out vec4 vertexColor;
out vec3 toPoint;
out vec3 normal;
void main() {
    vec3 point = Position + Offset;
    float along = length(point.xz);
    vec2 direction = along > 0.0 ? point.xz / along : vec2(0.0);
    float angle = along / Radius;
    float dip = sin(angle * 0.5);
    normal = vec3(direction.x * sin(angle), 1.0 - 2.0 * dip * dip, direction.y * sin(angle));
    point = vec3(normal.x * Radius, point.y - 2.0 * Radius * dip * dip, normal.z * Radius);
    gl_Position = ProjMat * ModelViewMat * vec4(point, 1.0);
    vertexColor = Color;
    toPoint = point;
}
