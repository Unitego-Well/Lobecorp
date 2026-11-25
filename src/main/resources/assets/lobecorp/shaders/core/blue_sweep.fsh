#version 330 core

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec3 photonBaseColor;

out vec4 fragColor;

void main() {
    float age = photonBaseColor.r;
    float along = texCoord0.x;
    float across = texCoord0.y;
    float head = mix(0.14, 1.0, smoothstep(0.0, 0.52, age));
    float tail = 0.89 * smoothstep(0.45, 1.0, age);
    float visibility = smoothstep(tail - 0.015, tail + 0.09, along)
                     * (1.0 - smoothstep(head - 0.07, head, along));
    float thickness = 0.36 + 0.64 * smoothstep(tail, head, along);
    float feather = max(fwidth(across), 0.01);
    float blade = 1.0 - smoothstep(0.08, 0.23, across);
    float body = 1.0 - smoothstep(0.07, thickness, across);
    float outerEdge = smoothstep(0.0, feather * 1.5, across);
    float fade = 1.0 - smoothstep(0.52, 1.0, age);
    float alpha = visibility * outerEdge * max(body * 0.66, blade) * fade;
    if (alpha < 0.005) {
        discard;
    }

    float edgeBrightness = blade * (1.0 - smoothstep(0.5, 0.86, age));
    vec3 blue = vec3(0.12, 0.42, 0.95);
    vec3 ice = vec3(0.82, 0.96, 1.0);
    vec4 color = vec4(mix(blue, ice, edgeBrightness), alpha) * ColorModulator;
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
