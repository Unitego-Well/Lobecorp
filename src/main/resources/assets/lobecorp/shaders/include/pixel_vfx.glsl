ivec2 pixelCell(vec2 position, vec2 origin, vec2 density) {
    return ivec2(floor((position - origin) * density));
}

vec2 pixelCenter(ivec2 cell, vec2 origin, vec2 density) {
    return origin + (vec2(cell) + 0.5) / density;
}

float pixelBayer(ivec2 cell) {
    const int ranks[16] = int[16](0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5);
    ivec2 tile = cell & ivec2(3);
    return (float(ranks[tile.y * 4 + tile.x]) + 0.5) / 16.0;
}

float pixelQuantize(float tone, float levels, float threshold) {
    float steps = max(round(levels) - 1.0, 1.0);
    return clamp(floor(clamp(tone, 0.0, 1.0) * steps + 1.0 - threshold) / steps, 0.0, 1.0);
}

vec3 pixelPalette(float tone, vec3 shadow, vec3 mid, vec3 highlight) {
    return mix(mix(shadow, mid, min(tone * 2.0, 1.0)), highlight, max(tone * 2.0 - 1.0, 0.0));
}

float pixelErodedDistance(float distanceToEdge, float erosion, float cellWidth) {
    return distanceToEdge + max(erosion, 0.0) * cellWidth;
}

bool pixelOutline(vec4 neighborDistances) {
    return any(greaterThan(neighborDistances, vec4(0.0)));
}

float pixelAlpha(float opacity, float threshold, float strength) {
    return mix(opacity, step(threshold, opacity), clamp(strength, 0.0, 1.0));
}

float pixelHash(vec2 cell) {
    vec3 p3 = fract(vec3(cell.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float pixelValueNoise(vec2 position) {
    vec2 base = floor(position);
    vec2 frac = fract(position);
    vec2 smoothFrac = frac * frac * (3.0 - 2.0 * frac);
    float a = pixelHash(base);
    float b = pixelHash(base + vec2(1.0, 0.0));
    float c = pixelHash(base + vec2(0.0, 1.0));
    float d = pixelHash(base + vec2(1.0, 1.0));
    return mix(mix(a, b, smoothFrac.x), mix(c, d, smoothFrac.x), smoothFrac.y);
}
