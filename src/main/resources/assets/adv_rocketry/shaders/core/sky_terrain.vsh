#version 150
in vec3 Position;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Offset;
uniform float Radius;
out vec4 vertexColor;
out vec3 toPoint;
void main() {
    vec3 point = Position + Offset;
    point.y -= dot(point.xz, point.xz) / (2.0 * Radius);
    gl_Position = ProjMat * ModelViewMat * vec4(point, 1.0);
    vertexColor = Color;
    toPoint = point;
}
