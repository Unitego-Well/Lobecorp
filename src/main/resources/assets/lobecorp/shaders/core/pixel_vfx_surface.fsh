#version 330 core

#moj_import <minecraft:globals.glsl>
#moj_import <lobecorp:pixel_vfx.glsl>

in vec2 surfaceUv;
in vec2 surfaceWorld;
flat in float surfacePhase;
out vec4 fragColor;

layout(std140) uniform PhotonCustomMaterial {
    float AlphaDither;
    float ColorDither;
    float ColorLevels;
    float Erosion;
    vec2 GridDensity;
    float GridSpace;
    vec4 HighlightColor;
    vec4 MidColor;
    vec4 OutlineColor;
    float OutlineEnabled;
    float PixelMode;
    vec4 ShadowColor;
    float ShapeMode;
};

float shapeDistance(vec2 uv) {
    vec2 point = uv * 2.0 - 1.0;
    float radius = length(point);
    if (ShapeMode < 0.5) {
        float along = point.x - mix(-0.22, 0.22, surfacePhase);
        float taper = max(1.0 - abs(along) / 0.72, 0.0);
        float arc = 0.06 - 0.56 * along * along + 0.12 * (surfacePhase - 0.5);
        return max(abs(point.y - arc) - 0.22 * taper, abs(along) - 0.72);
    }
    float angle = atan(point.y, point.x + 0.000001) - surfacePhase * 1.04719755;
    float ring = min(abs(radius - 0.77) - 0.039, abs(radius - 0.58) - 0.026);
    float sigil = abs(radius - (0.37 + 0.15 * cos(6.0 * angle))) - 0.038;
    return min(ring, sigil);
}

float sampleDistance(vec2 uv, float cellWidth) {
    return pixelErodedDistance(shapeDistance(uv), Erosion, cellWidth);
}

float surfaceTone(vec2 uv, float distanceToEdge) {
    return clamp(0.65 - distanceToEdge * 4.5 + 0.28 * cos(uv.x * 7.0 - surfacePhase * 6.2831853), 0.0, 1.0);
}

float surfaceOpacity(float distanceToEdge) {
    return clamp(0.76 - distanceToEdge * 5.0, 0.0, 1.0);
}

void main() {
    float distanceToEdge = shapeDistance(surfaceUv);
    float aa = max(fwidth(distanceToEdge), 0.0001);
    float opacity = surfaceOpacity(distanceToEdge) * (1.0 - smoothstep(-aa, aa, distanceToEdge));
    float tone = surfaceTone(surfaceUv, distanceToEdge);
    if (PixelMode >= 0.5) {
        vec2 density = max(round(GridDensity), vec2(1.0));
        vec2 origin = vec2(0.0);
        vec2 position = surfaceUv;
        mat2 cellToUv = mat2(1.0);
        if (GridSpace >= 0.5) {
            origin = CameraOffset.xz - vec2(CameraBlockPos.xz & ivec2(3));
            position = surfaceWorld;
            mat2 worldDerivatives = mat2(dFdx(surfaceWorld), dFdy(surfaceWorld));
            if (abs(determinant(worldDerivatives)) > 0.0000000001) {
                cellToUv = mat2(dFdx(surfaceUv), dFdy(surfaceUv)) * inverse(worldDerivatives);
            }
        }
        ivec2 cell = pixelCell(position, origin, density);
        vec2 center = pixelCenter(cell, origin, density);
        vec2 uv = GridSpace < 0.5 ? center : surfaceUv + cellToUv * (center - surfaceWorld);
        vec2 offsetX = cellToUv[0] / density.x;
        vec2 offsetY = cellToUv[1] / density.y;
        float cellWidth = 2.0 * max(length(offsetX), length(offsetY));
        distanceToEdge = sampleDistance(uv, cellWidth);
        if (distanceToEdge > 0.0) {
            discard;
        }
        float threshold = pixelBayer(cell);
        if (OutlineEnabled >= 0.5 && pixelOutline(vec4(
            sampleDistance(uv + offsetX, cellWidth), sampleDistance(uv - offsetX, cellWidth),
            sampleDistance(uv + offsetY, cellWidth), sampleDistance(uv - offsetY, cellWidth)))) {
            fragColor = OutlineColor;
            return;
        }
        opacity = pixelAlpha(surfaceOpacity(distanceToEdge), threshold, AlphaDither);
        tone = surfaceTone(uv, distanceToEdge);
        tone = pixelQuantize(tone, ColorLevels, mix(0.5, threshold, clamp(ColorDither, 0.0, 1.0)));
    }
    if (opacity <= 0.0) {
        discard;
    }
    fragColor = vec4(pixelPalette(tone, ShadowColor.rgb, MidColor.rgb, HighlightColor.rgb), opacity);
}
