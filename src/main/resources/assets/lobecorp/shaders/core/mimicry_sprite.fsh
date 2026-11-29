#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    if (tex.a < 0.02) {
        discard;
    }

    vec4 col = vec4(tex.rgb * vertexColor.rgb, tex.a * vertexColor.a);
    if (col.a < 0.02) {
        discard;
    }

    fragColor = col * ColorModulator;
}
