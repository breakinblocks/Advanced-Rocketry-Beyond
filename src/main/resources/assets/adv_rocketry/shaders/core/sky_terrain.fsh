#version 150
uniform vec4 ColorModulator;
uniform vec3 Light;
uniform vec3 HazeColor;
uniform float Haze;
uniform float HazeStart;
in vec4 vertexColor;
in vec3 toPoint;
out vec4 fragColor;
void main() {
    float haze = 1.0 - exp(-max(0.0, length(toPoint) - HazeStart) * Haze);
    fragColor = vec4(mix(vertexColor.rgb * Light, HazeColor, haze), ColorModulator.a);
}
