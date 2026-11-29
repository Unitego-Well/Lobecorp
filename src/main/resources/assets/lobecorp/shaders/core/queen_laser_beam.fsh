#version 330 core

#moj_import <minecraft:globals.glsl>

in vec2 beamUv;
in vec4 beamColor;
in vec3 viewNormal;
in vec3 viewDir;
out vec4 fragColor;

layout(std140) uniform PhotonCustomMaterial {
    vec4 CoreColor;
    vec4 EdgeColor;
    float FlowSpeed;
    float Intensity;
    float LayerMode;
    vec2 StreakScale;
};

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float sum = 0.0;
    float amp = 0.55;
    for (int i = 0; i < 3; i++) {
        sum += amp * valueNoise(p);
        p = p * 2.07 + vec2(13.1, 7.7);
        amp *= 0.5;
    }
    return sum;
}

void main() {
    float time = GameTime * 1200.0;
    float u = beamUv.x;
    float v = beamUv.y;

    float ndv = abs(dot(normalize(viewNormal), normalize(viewDir)));
    float fresnel = pow(1.0 - clamp(ndv, 0.0, 1.0), 1.6);
    float endFade = smoothstep(0.0, 0.04, u) * smoothstep(1.0, 0.92, u);

    vec3 color = CoreColor.rgb;
    float alpha = CoreColor.a;

    if (LayerMode < 0.5) {
        // Inner crisp white-pink core with subtle axial energy pulse
        float pulse = 0.90 + 0.10 * sin(u * 26.0 - time * FlowSpeed * 1.4);
        color = mix(CoreColor.rgb, EdgeColor.rgb, fresnel * 0.65) * pulse;
        alpha = CoreColor.a * endFade;
    } else if (LayerMode < 1.5) {
        // Saturated magenta body with high-speed longitudinal energy streaks
        vec2 flowUv = vec2(u * StreakScale.x - time * FlowSpeed, v * StreakScale.y);
        float streaks = fbm(flowUv);
        float fine = valueNoise(vec2(u * StreakScale.x * 2.4 - time * FlowSpeed * 1.6, v * StreakScale.y * 1.8));
        float energy = clamp(streaks * 0.7 + fine * 0.45, 0.0, 1.0);
        color = mix(EdgeColor.rgb, CoreColor.rgb, smoothstep(0.30, 0.82, energy) * (1.0 - fresnel * 0.45));
        float bodyAlpha = mix(0.42, 0.92, smoothstep(0.22, 0.78, energy)) * (0.65 + 0.35 * ndv);
        alpha = CoreColor.a * bodyAlpha * endFade;
    } else {
        // Outer spiraling plasma ribbons (084 Queen of Hatred magical energy)
        float spiral = fract(v * 3.0 + u * 2.2 - time * FlowSpeed * 0.28);
        float ribbon = 1.0 - abs(spiral * 2.0 - 1.0);
        float noise = fbm(vec2(u * StreakScale.x * 1.5 - time * FlowSpeed * 1.2, v * StreakScale.y));
        float band = smoothstep(0.58, 0.88, ribbon + (noise - 0.5) * 0.35);
        color = mix(EdgeColor.rgb, CoreColor.rgb, band);
        alpha = CoreColor.a * band * (0.45 + 0.55 * fresnel) * endFade;
    }

    alpha *= beamColor.a;
    if (alpha < 0.01) {
        discard;
    }
    fragColor = vec4(color * beamColor.rgb * Intensity, clamp(alpha, 0.0, 1.0));
}
