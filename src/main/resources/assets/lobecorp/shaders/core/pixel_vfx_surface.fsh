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

float polygonRingDistance(vec2 point, float radius, float sides, float halfWidth) {
    float sector = 6.2831853 / sides;
    float angle = atan(point.y, point.x + 0.000001);
    float localAngle = mod(angle + sector * 0.5, sector) - sector * 0.5;
    float edgeDistance = length(point) * cos(localAngle) - radius * cos(sector * 0.5);
    return abs(edgeDistance) - halfWidth;
}

vec2 rotatePoint(vec2 point, float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return vec2(point.x * c - point.y * s, point.x * s + point.y * c);
}

float slashDistance(vec2 point) {
    vec2 center = vec2(0.0, -0.72);
    vec2 offset = point - center;
    float radius = length(offset);
    float angle = atan(offset.x, offset.y);
    float sweep = mix(-0.32, 0.28, surfacePhase);
    float relAngle = angle - sweep;
    float span = 0.68;
    float normAngle = relAngle / span;
    float taper = pow(max(1.0 - normAngle * normAngle, 0.0), 0.75);
    float headBias = smoothstep(-1.0, 0.35, normAngle);
    float outerRadius = 1.18 + 0.05 * sin(relAngle * 5.0 - surfacePhase * 6.2831853);
    float thickness = (0.04 + 0.30 * taper) * mix(0.62, 1.12, headBias);
    float innerRadius = outerRadius - thickness;

    float streakNoise = pixelValueNoise(vec2(relAngle * 11.0 - surfacePhase * 10.0, radius * 16.0));
    float fineNoise = pixelValueNoise(vec2(relAngle * 24.0 - surfacePhase * 18.0, radius * 28.0));
    float trailMask = smoothstep(0.35, -0.95, normAngle);
    float tear = (streakNoise * 0.65 + fineNoise * 0.35 - 0.42) * 0.14 * (0.35 + trailMask * 1.15);

    float radialDist = max(radius - outerRadius, innerRadius - radius + tear);
    float endDist = (abs(relAngle) - span) * 0.85;
    float mainSlash = max(radialDist, endDist);

    float echoOuter = innerRadius - 0.045;
    float echoThickness = 0.042 * taper * (0.4 + 0.6 * trailMask);
    float echoSlash = max(max(radius - echoOuter, (echoOuter - echoThickness) - radius + tear * 0.5), endDist + 0.06);

    return min(mainSlash, echoSlash);
}

float circleDistance(vec2 point) {
    float radius = length(point);
    float angle = atan(point.y, point.x + 0.000001);
    float cwAngle = angle - surfacePhase * 1.5707963;
    float ccwAngle = angle + surfacePhase * 2.0943951;
    float pulse = 1.0 + 0.06 * sin(surfacePhase * 12.5663706);

    float outerRim = abs(radius - 0.88) - 0.022;
    float outerInnerRim = abs(radius - 0.74) - 0.018;
    float tickWave = cos(cwAngle * 24.0);
    float runeTicks = max(abs(radius - 0.81) - 0.055, (0.48 - tickWave) * 0.065);
    float outerBand = min(min(outerRim, outerInnerRim), runeTicks);

    vec2 starPointA = rotatePoint(point, surfacePhase * 2.0943951);
    vec2 starPointB = rotatePoint(point, surfacePhase * 2.0943951 + 1.04719755);
    float hexagram = min(
        polygonRingDistance(starPointA, 0.68, 3.0, 0.021),
        polygonRingDistance(starPointB, 0.68, 3.0, 0.021)
    );
    float midRing = abs(radius - 0.50) - 0.017;

    float cardinalAngle = mod(ccwAngle + 0.78539816, 1.5707963) - 0.78539816;
    vec2 nodePos = vec2(cos(cardinalAngle), sin(cardinalAngle)) * radius - vec2(0.68, 0.0);
    float cardinalNodes = length(nodePos) - 0.052 * pulse;

    vec2 corePoint = rotatePoint(point, -surfacePhase * 3.1415926);
    float coreDiamond = polygonRingDistance(corePoint, 0.22 * pulse, 4.0, 0.022);
    float coreDot = radius - 0.075 * pulse;

    float combined = min(outerBand, min(hexagram, midRing));
    combined = min(combined, min(cardinalNodes, min(coreDiamond, coreDot)));
    return combined;
}

float shapeDistance(vec2 uv) {
    vec2 point = uv * 2.0 - 1.0;
    if (ShapeMode < 0.5) {
        return slashDistance(point);
    }
    return circleDistance(point);
}

float sampleDistance(vec2 uv, float cellWidth) {
    return pixelErodedDistance(shapeDistance(uv), Erosion, cellWidth);
}

float surfaceTone(vec2 uv, float distanceToEdge) {
    vec2 point = uv * 2.0 - 1.0;
    if (ShapeMode < 0.5) {
        vec2 offset = point - vec2(0.0, -0.72);
        float radius = length(offset);
        float angle = atan(offset.x, offset.y) - mix(-0.32, 0.28, surfacePhase);
        float edgeCore = smoothstep(0.92, 1.18, radius);
        float headGlow = smoothstep(-0.65, 0.45, angle);
        float streaks = pixelValueNoise(vec2(angle * 16.0 - surfacePhase * 14.0, radius * 22.0));
        float interior = clamp(-distanceToEdge * 5.2, 0.0, 1.0);
        return clamp(0.18 + edgeCore * 0.52 + headGlow * 0.20 + interior * 0.22 + (streaks - 0.5) * 0.24, 0.0, 1.0);
    }
    float radius = length(point);
    float angle = atan(point.y, point.x + 0.000001);
    float radialWave = 0.5 + 0.5 * sin(radius * 18.0 - surfacePhase * 12.5663706);
    float angularShimmer = 0.5 + 0.5 * cos(angle * 6.0 + surfacePhase * 6.2831853);
    float coreBoost = smoothstep(0.32, 0.0, radius) * 0.35;
    float interior = clamp(-distanceToEdge * 14.0, 0.0, 1.0);
    return clamp(0.24 + interior * 0.48 + radialWave * 0.16 + angularShimmer * 0.12 + coreBoost, 0.0, 1.0);
}

float surfaceOpacity(float distanceToEdge) {
    if (ShapeMode < 0.5) {
        return clamp(0.82 - distanceToEdge * 6.5, 0.0, 1.0);
    }
    return clamp(0.80 - distanceToEdge * 9.0, 0.0, 1.0);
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
