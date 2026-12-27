#version 150
uniform vec4 ColorModulator;
uniform vec3 Light;
uniform vec3 HazeColor;
uniform float Haze;
uniform float HazeStart;
in vec4 vertexColor;
uniform vec4 Sun;
in vec3 toPoint;
in vec3 normal;
out vec4 fragColor;
void main() {
    float haze = 1.0 - exp(-max(0.0, length(toPoint) - HazeStart) * Haze);
    float day = smoothstep(-0.05, 0.28, dot(normalize(normal), Sun.xyz));
    vec3 light = mix(Light, vec3(day), Sun.w);
    fragColor = vec4(mix(vertexColor.rgb * light, HazeColor, haze), ColorModulator.a);
}
