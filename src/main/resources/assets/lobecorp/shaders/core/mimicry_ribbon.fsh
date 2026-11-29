#version 330 core

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float u = clamp(texCoord0.x, 0.0, 1.0);
    float v = clamp(texCoord0.y, 0.0, 1.0);
    float edgeAge = clamp(vertexColor.r, 0.0, 1.0);
    float strokeAge = clamp(vertexColor.g, 0.0, 1.0);

    // 轻微液态血墨 UV 流向扭曲，让手绘炭墨笔触在空中自然流动
    float flowN = sin(u * 18.0 - edgeAge * 7.0 + v * 6.0) * 0.5
                + sin(u * 39.0 + v * 22.0) * 0.5;
    vec2 warpedUv = clamp(vec2(u + flowN * 0.012 * edgeAge, v + flowN * 0.016 * edgeAge), 0.001, 0.999);

    vec4 albedo = texture(Sampler0, warpedUv);
    if (albedo.a < 0.02) {
        discard;
    }

    // 灼红切边 Alpha 侵蚀消散（不整片发灰变透）
    float erodeN = clamp(sin(v * 26.0 + u * 14.0) * 0.35 + sin(v * 64.0 - u * 28.0) * 0.25 + 0.5, 0.0, 1.0);
    float fade = smoothstep(0.28, 1.0, max(edgeAge, strokeAge * 0.85));
    float field = u * 0.58 + erodeN * 0.42 + albedo.a * 0.22;
    float thresh = fade * 1.15;
    float keep = smoothstep(thresh - 0.14, thresh + 0.05, field);
    float alpha = albedo.a * keep * (1.0 - smoothstep(0.86, 1.0, edgeAge));
    if (alpha < 0.02) {
        discard;
    }

    vec3 rgb = albedo.rgb;

    // 侵蚀切边处的暗绯红灼烧余晖
    float glowEdge = smoothstep(thresh - 0.14, thresh + 0.02, field)
                   * (1.0 - smoothstep(thresh + 0.02, thresh + 0.14, field))
                   * smoothstep(0.05, 0.35, fade);
    rgb = clamp(rgb + vec3(0.82, 0.10, 0.08) * glowEdge, 0.0, 1.0);

    fragColor = vec4(rgb, clamp(alpha, 0.0, 1.0)) * ColorModulator;
}
