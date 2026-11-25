#version 330 core

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec3 photonBaseColor;

out vec4 fragColor;

float ribbon(float across, float center, float width, float feather) {
    return 1.0 - smoothstep(width, width + feather, abs(across - center));
}

float wedge(float along, float across, float start, float end, float opening, float feather) {
    float travel = clamp((along - start) / (end - start), 0.0, 1.0);
    float depth = opening * travel;
    return smoothstep(start, start + 0.01, along) * (1.0 - smoothstep(end - 0.012, end, along))
         * (1.0 - smoothstep(depth - feather, depth + feather, across));
}

void main() {
    float age = photonBaseColor.r;
    float along = texCoord0.x;
    float across = texCoord0.y;
    float head = mix(0.10, 1.0, smoothstep(0.0, 0.50, age));
    float behind = head - along;
    float feather = clamp(fwidth(across), 0.008, 0.055);
    float sweep = smoothstep(-0.006, 0.009, behind) * smoothstep(0.0, 0.10, along);
    float strike = 1.0 - smoothstep(0.55, 0.83, age);
    float taper = smoothstep(0.0, 0.16, behind) * smoothstep(0.17, 0.61, along);
    float center = 0.46;
    float body = ribbon(across, center, 0.44 * taper, feather);
    body *= 1.0 - max(wedge(along, across, 0.43, 0.59, 0.50, feather),
                      wedge(along, across, 0.65, 0.78, 0.37, feather));
    float spine = ribbon(across, center + 0.36 * taper, 0.020, feather);
    float tip = exp(-12.0 * max(behind, 0.0)) * ribbon(across, center, 0.055 + 0.29 * taper, feather);
    float tailGap = smoothstep(0.045, 0.075, abs(along - 0.21));
    float filament = ribbon(across, 0.12 + 0.20 * along, 0.043, feather) * tailGap
                   * (1.0 - smoothstep(0.26, 0.46, along));
    float slash = max(max(body * mix(0.58, 0.90, along), spine * 0.72), max(tip, filament * 0.68));

    float upperTrace = ribbon(across, 0.13, 0.016, feather)
                     * smoothstep(0.13, 0.30, along) * (1.0 - smoothstep(0.55, 0.71, along));
    float lowerTrace = ribbon(across, 0.72 - 0.46 * along, 0.025, feather)
                     * smoothstep(0.72, 0.80, along) * (1.0 - smoothstep(0.93, 1.0, along));
    float afterimage = max(upperTrace, lowerTrace) * smoothstep(0.45, 0.65, age)
                     * (1.0 - smoothstep(0.72, 1.0, age));
    float alpha = sweep * max(slash * strike, 0.42 * afterimage);
    if (alpha < 0.005) {
        discard;
    }

    float facet = smoothstep(0.01, 0.05, across - 0.18 - 0.72 * fract(2.8 * along));
    float silver = clamp(body * (0.19 + 0.23 * facet) + 0.42 * spine + 1.6 * tip, 0.0, 1.0) * strike;
    vec4 color = vec4(mix(vec3(0.62, 0.63, 0.67), vec3(1.0, 0.99, 1.0), silver), alpha) * ColorModulator;
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
