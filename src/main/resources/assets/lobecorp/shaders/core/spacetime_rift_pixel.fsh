#version 330 core
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <lobecorp:pixel_vfx.glsl>

in vec2 surfaceUv;
flat in vec3 riftState;
layout(std140) uniform PhotonCustomMaterial {
    float RiftClockBase;
    float RiftColorDither;
    float RiftColorLevels;
    float RiftOpeningRate;
    float RiftPixelDensity;
};
out vec4 fragColor;

float randomAt(float key) {
    return pixelHash(vec2(riftState.y, key));
}

float ridge(float station, float key) {
    float index = floor(station);
    return mix(randomAt(key + index), randomAt(key + index + 1.0), fract(station));
}

float spine(float along) {
    return (ridge(along * 5.5, 30.0) - 0.5) * 0.18 + (ridge(along * 21.0, 70.0) - 0.5) * 0.048;
}

float bankWidth(float along, float side, float spread, float extent) {
    float phase = clamp(along / max(extent, 0.001), -1.0, 1.0);
    float shoulder = side > 0.0 ? -0.28 : 0.33;
    float waist = max(0.0, min((phase + 1.0) / (shoulder + 1.0), (1.0 - phase) / (1.0 - shoulder)));
    float key = side > 0.0 ? 310.0 : 510.0;
    float facets = mix(0.13, 0.36, ridge(along * 11.0, key)) + 0.10 * ridge(along * 39.0, key + 57.0);
    return spread * waist * facets;
}

float fracture(vec2 point, vec2 root, vec2 direction, float reach, float cellWidth, float key) {
    vec2 normal = vec2(-direction.y, direction.x);
    vec2 offset = point - root;
    float along = dot(offset, direction);
    float travel = clamp(along, 0.0, reach);
    float progress = travel / max(reach, 0.001);
    float jagged = (ridge(travel * 34.0, key) - 0.5) * 0.021
        + (ridge(travel * 88.0, key + 51.0) - 0.5) * 0.009;
    float across = dot(offset, normal) - jagged * smoothstep(0.0, 0.18, progress);
    float radius = cellWidth * (0.5 + 2.9 * pow(1.0 - progress, 4.0));
    return length(vec2(across, along - travel)) - radius;
}

vec4 samplePixel(ivec2 cell, float density, float opening, float age) {
    vec2 point = pixelCenter(cell, vec2(0.0), vec2(density)) * 2.0 - 1.0;
    float cellWidth = 2.0 / density;
    float extent = 0.64 * smoothstep(0.0, 0.68, opening);
    float spread = smoothstep(0.30, 0.96, opening);
    float offset = point.y - spine(point.x);
    float cut = 0.57 * cellWidth * smoothstep(0.0, 0.15, opening);
    float distance = max(abs(offset) - max(cut, bankWidth(point.x, sign(offset), spread, extent)), abs(point.x) - extent);
    for (int branch = 0; branch < 6; ++branch) {
        float key = 90.0 + float(branch) * 103.0;
        bool tail = branch < 4;
        float outward = branch % 2 == 0 ? -1.0 : 1.0;
        float side = branch % 4 < 2 ? 1.0 : -1.0;
        float root = outward * (tail ? extent - (branch < 2 ? 0.012 : 0.035) : extent * 0.52);
        float growth = smoothstep(0.60 + 0.07 * randomAt(key), 0.98, opening);
        if (growth <= 0.0) continue;
        float angle = radians(mix(15.0, 45.0, randomAt(key + 1.0)));
        vec2 direction = vec2(outward * cos(angle), side * sin(angle));
        vec2 start = vec2(root, spine(root) + side * bankWidth(root, side, spread, extent) * 0.9);
        float reach = growth * (tail ? mix(0.19, 0.32, randomAt(key + 2.0)) : 0.09);
        distance = min(distance, fracture(point, start, direction, reach, cellWidth, key));
        if (branch < 2) {
            float forkAngle = angle + radians(17.0);
            vec2 fork = vec2(outward * cos(forkAngle), side * sin(forkAngle));
            distance = min(distance, fracture(point, start + direction * reach * 0.48, fork, reach * 0.34, cellWidth * 0.65, key + 251.0));
        }
    }
    float edge = distance / cellWidth;
    if (edge > 1.5) return vec4(0.0);
    if (edge > 0.0) {
        float alpha = edge < 0.55 ? 0.72 : edge < 1.05 ? 0.38 : 0.16;
        return vec4(mix(vec3(0.08, 0.58, 0.98), vec3(0.52, 0.94, 1.0), alpha), alpha);
    }
    if (edge <= -3.2) return vec4(0.004, 0.005, 0.010, 1.0);
    float pulse = 0.10 * sin(age * 5.0 + randomAt(float(cell.x + cell.y * 83)) * 6.2831853);
    float threshold = mix(0.5, pixelBayer(cell), clamp(RiftColorDither, 0.0, 1.0) * 0.35);
    float tone = pixelQuantize(clamp(1.0 + edge / 3.2 + pulse * step(0.96, opening), 0.0, 1.0), RiftColorLevels, threshold);
    vec3 color = tone < 0.125 ? vec3(0.004, 0.005, 0.010)
        : tone < 0.375 ? vec3(0.031, 0.047, 0.16)
        : tone < 0.625 ? vec3(0.10, 0.32, 0.86)
        : tone < 0.875 ? vec3(0.10, 0.82, 1.0) : vec3(0.90, 1.0, 1.0);
    return vec4(color, 1.0);
}

void main() {
    float opening = clamp(riftState.x / 0.56, 0.0, 1.0);
    if (opening <= 0.0) discard;
    float age = (RiftClockBase + riftState.z * 91.0) * max(RiftOpeningRate, 0.0) / 48.0;
    float density = RiftPixelDensity > 0.0 ? max(round(RiftPixelDensity), 1.0) : 240.0;
    ivec2 cell = ivec2(floor(surfaceUv * density));
    vec4 shade = samplePixel(cell, density, opening, age);
    if (shade.a <= 0.002) discard;
    fragColor = shade * ColorModulator;
}
