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

float fbmNoise(vec2 p) {
    float value = 0.0;
    float amp = 0.55;
    for (int i = 0; i < 3; i++) {
        value += amp * pixelValueNoise(p);
        p = p * 2.05 + vec2(17.3, 9.1);
        amp *= 0.5;
    }
    return value;
}

vec2 evalSlashField(vec2 uv) {
    vec2 p = uv * 2.0 - 1.0;
    vec2 center = vec2(0.0, -0.95);
    vec2 offset = p - center;
    float r = length(offset);
    float ang = atan(offset.x, offset.y);
    float sweep = mix(-0.22, 0.22, surfacePhase);
    float relAng = ang - sweep;
    float span = 0.66;
    float normAng = relAng / span;

    float arcMask = pow(max(1.0 - normAng * normAng, 0.0), 0.72);
    float headMask = smoothstep(-0.95, 0.45, normAng);
    float tailMask = smoothstep(0.45, -0.90, normAng);

    float flowA = fbmNoise(vec2(relAng * 7.5 - surfacePhase * 9.0, r * 10.0));
    float flowB = pixelValueNoise(vec2(relAng * 18.0 - surfacePhase * 15.0, r * 18.0));

    float outerR = 1.44 + 0.04 * (flowA - 0.5);
    float thickness = (0.06 + 0.42 * arcMask) * mix(0.65, 1.15, headMask);
    float innerR = outerR - thickness;

    float radialPos = clamp((r - innerR) / max(thickness, 0.001), 0.0, 1.0);
    float tear = (flowA * 0.65 + flowB * 0.35 - 0.48) * 0.48 * tailMask;
    float bodyAlpha = smoothstep(0.0, 0.28, radialPos + tear) * smoothstep(1.08, 0.88, radialPos) * smoothstep(0.0, 0.14, arcMask);

    float outerGlow = exp(-abs(r - (outerR - 0.08)) * 9.5) * arcMask * 0.52;
    float bladeCore = pow(smoothstep(0.55, 0.96, radialPos), 1.8) * arcMask * mix(0.5, 1.2, headMask);

    float emberField = pixelValueNoise(vec2(relAng * 22.0 - surfacePhase * 12.0, r * 24.0));
    float emberMask = smoothstep(0.76, 0.92, emberField) * smoothstep(0.65, 0.0, abs(r - (innerR - 0.04)) * 3.8) * tailMask * arcMask;

    float energy = clamp(bodyAlpha * (0.45 + 0.55 * flowA) + bladeCore * 0.75 + outerGlow * 0.45 + emberMask * 0.9, 0.0, 1.0);
    float alpha = clamp(bodyAlpha * 0.96 + outerGlow * 0.65 + emberMask * 0.95, 0.0, 1.0);
    alpha *= smoothstep(0.0, 0.08, 1.0 - Erosion * 0.5);
    return vec2(energy, alpha);
}

vec2 evalVortexField(vec2 uv) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    float ang = atan(p.y, p.x + 0.000001);
    float pulse = 0.94 + 0.06 * sin(surfacePhase * 12.5663706);
    float rot = surfacePhase * 6.2831853;

    float swirlAngle = ang - rot * 0.65 + log(r + 0.12) * 3.6;
    float arms = 0.5 + 0.5 * cos(swirlAngle * 3.0);
    arms = pow(arms, 1.65);

    vec2 polarFlow = vec2(ang * 2.5 - rot * 0.8, r * 6.5 - surfacePhase * 5.0);
    float nebula = fbmNoise(polarFlow + vec2(arms * 1.4, r * 3.0));

    float radialEnv = smoothstep(0.96, 0.25, r) * smoothstep(0.06, 0.28, r);
    float spiralBody = radialEnv * (0.28 + 0.72 * arms) * (0.45 + 0.75 * nebula);

    float outerHalo = exp(-pow((r - 0.72 * pulse) * 7.5, 2.0)) * (0.55 + 0.45 * nebula);
    float coreGlow = exp(-r * 6.2 / pulse);
    float crossFlare = (exp(-abs(p.x) * 14.0) * exp(-abs(p.y) * 3.2) + exp(-abs(p.y) * 14.0) * exp(-abs(p.x) * 3.2)) * smoothstep(0.75, 0.0, r) * 0.75;

    float moteNoise = pixelValueNoise(vec2(ang * 9.0 + rot * 1.2, r * 14.0));
    float motes = smoothstep(0.80, 0.94, moteNoise) * smoothstep(0.95, 0.35, r) * smoothstep(0.18, 0.45, r);

    float energy = clamp(spiralBody * 0.82 + outerHalo * 0.55 + coreGlow * 1.15 + crossFlare * 0.75 + motes * 0.95, 0.0, 1.0);
    float alpha = clamp(spiralBody * 0.88 + outerHalo * 0.72 + coreGlow * 1.0 + crossFlare * 0.55 + motes * 0.95, 0.0, 1.0);
    alpha *= smoothstep(1.0, 0.82, r);
    return vec2(energy, alpha);
}

vec2 evalField(vec2 uv) {
    if (ShapeMode < 0.5) {
        return evalSlashField(uv);
    }
    return evalVortexField(uv);
}

void main() {
    vec2 sampleUv = surfaceUv;
    ivec2 cell = ivec2(0);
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
        cell = pixelCell(position, origin, density);
        vec2 center = pixelCenter(cell, origin, density);
        sampleUv = GridSpace < 0.5 ? center : surfaceUv + cellToUv * (center - surfaceWorld);
    }

    vec2 field = evalField(sampleUv);
    float tone = field.x;
    float opacity = field.y;

    if (opacity <= 0.03) {
        discard;
    }

    if (PixelMode >= 0.5) {
        float threshold = pixelBayer(cell);
        float colorSteps = max(ColorLevels, 2.0);
        float ditherBias = mix(0.5, threshold, clamp(ColorDither, 0.0, 1.0) * 0.45);
        tone = pixelQuantize(tone, colorSteps, ditherBias);

        float alphaSteps = max(colorSteps + 1.0, 5.0);
        float steppedAlpha = floor(opacity * alphaSteps + 0.35) / alphaSteps;
        opacity = mix(steppedAlpha, pixelAlpha(opacity, threshold, 1.0), clamp(AlphaDither, 0.0, 1.0));
        if (opacity <= 0.03) {
            discard;
        }
    }

    vec3 color = pixelPalette(tone, ShadowColor.rgb, MidColor.rgb, HighlightColor.rgb);
    color += HighlightColor.rgb * smoothstep(0.84, 1.0, tone) * 0.25;
    fragColor = vec4(color, opacity);
}
