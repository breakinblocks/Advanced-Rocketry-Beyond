#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D PictureSampler;

layout(std140) uniform ArrivalData {
    vec4 Cover;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = vec4(texture(PictureSampler, texCoord).rgb, Cover.x);
}
