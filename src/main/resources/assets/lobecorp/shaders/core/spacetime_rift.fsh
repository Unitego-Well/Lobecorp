#version 330 core

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec2 planePosition;
in vec3 viewPosition;
in vec2 fogDistance;
flat in vec3 riftState;
flat in vec4 projectionEye;
uniform sampler2D SamplerSceneColor;
layout(std140) uniform PhotonCustomMaterial {
    float RiftClockBase;
    float RiftOpeningRate;
};
out vec4 fragColor;

const vec3 INK = vec3(0.008, 0.009, 0.025);
const vec3 INDIGO = vec3(0.055, 0.073, 0.22);
const vec3 COBALT = vec3(0.12, 0.23, 0.81);
const vec3 ICE = vec3(0.77, 1.02, 1.11);
const vec3 DIAL_INK = vec3(0.22, 0.25, 0.39);
const vec3 DIAL_PAPER = vec3(0.71, 0.67, 0.59);
const float RIM_REACH = 0.14;
const float PI = 3.14159265;

uint seed;
float age;
float halfLength;
float shapeAge;
float aa;

float randomAt(int key) {
    uint bits = seed + uint(key) * 0x9e3779b9u;
    bits = (bits ^ (bits >> 16u)) * 0x7feb352du;
    bits = (bits ^ (bits >> 15u)) * 0x846ca68bu;
    return float(bits ^ (bits >> 16u)) * (1.0 / 4294967296.0);
}

mat2 rotateBy(float angle) {
    float cosine = cos(angle), sine = sin(angle);
    return mat2(cosine, sine, -sine, cosine);
}

float covered(float distance) {
    return 1.0 - smoothstep(-aa, aa, distance);
}

float brokenLine(float coordinate, int key) {
    int index = int(floor(coordinate));
    return mix(randomAt(key + index), randomAt(key + index + 1), fract(coordinate));
}

vec3 banksAt(float along) {
    float fraction = clamp(along / (2.0 * halfLength) + 0.5, 0.0, 1.0);
    float spine = (brokenLine(fraction * 5.0, 12) - 0.5) * 0.17
                + (brokenLine(fraction * 14.0, 28) - 0.5) * 0.051;
    float waist = mix(0.38, 0.64, randomAt(8));
    float envelope = max(0.0, min(fraction / waist, (1.0 - fraction) / (1.0 - waist)));
    float width = pow(envelope, 0.74) * mix(0.15, 0.27, randomAt(9));
    float upper = width * (0.58 + 0.75 * brokenLine(fraction * 15.0, 64));
    float lower = width * (0.52 + 0.81 * brokenLine(fraction * 19.0, 90));
    return vec3(spine, upper, lower);
}

float bankSpread(float arrival, float phase) {
    return smoothstep(0.083, 0.40, phase - 0.085 * arrival);
}

float aperture(vec2 point) {
    vec3 banks = banksAt(point.x);
    float arrival = abs(point.x) / halfLength;
    float localOpen = bankSpread(arrival, shapeAge);
    vec2 bounds = banks.x + vec2(-banks.y, banks.z) * localOpen;
    float seam = mix(0.002, 0.006, 1.0 - min(arrival, 1.0));
    float extent = halfLength * smoothstep(0.0, 0.125, shapeAge);
    float upper = bounds.x - point.y - seam;
    float lower = point.y - bounds.y - seam;
    return max(max(upper, lower), abs(point.x) - extent);
}

void taperedCut(vec2 point, vec2 start, vec2 end, vec2 widths, float budget, inout float closest) {
    vec2 delta = end - start;
    float lengthAlong = length(delta);
    if (budget <= 0.0 || lengthAlong < 0.0001) return;
    vec2 tangent = delta / lengthAlong;
    vec2 offset = point - start;
    float along = clamp(dot(offset, tangent), 0.0, min(budget, lengthAlong));
    float width = mix(widths.x, widths.y, along / lengthAlong);
    closest = min(closest, length(offset - tangent * along) - width);
}

void fracture(vec2 point, int branch, inout float closest, bool locateTip, out vec2 tip) {
    int key = 180 + 30 * branch;
    float side = (branch % 2 == 0 ? 1.0 : -1.0) * (randomAt(5) < 0.5 ? -1.0 : 1.0);
    float along = (branch == 0 ? 0.89 : branch == 1 ? -0.85 : branch == 2 ? -0.34 : branch == 3 ? 0.32 : 0.02)
                + (randomAt(key) - 0.5) * 0.22;
    float rootX = along * halfLength;
    vec3 banks = banksAt(rootX);
    float rootWidth = mix(0.043, 0.069, randomAt(key + 1));
    float bankOpen = bankSpread(abs(along), shapeAge);
    vec2 start = vec2(rootX, banks.x + side * bankOpen * (side > 0.0 ? banks.z : banks.y) * 0.64);
    vec2 direction = normalize(vec2((branch == 0 ? 0.9 : branch == 1 ? -0.8 : randomAt(key + 2) - 0.5), side * mix(0.37, 0.95, randomAt(key + 3))));
    float total = (branch == 0 ? 0.59 : branch == 1 ? 0.42 : branch == 2 ? 0.30 : 0.19) * mix(0.80, 1.10, randomAt(key + 4));
    float delay = 0.12 + abs(along) * 0.06 + 0.075 * randomAt(key + 5);
    float budget = total * smoothstep(delay, delay + 0.12 + total * 0.25, shapeAge);
    tip = start;
    if (budget <= 0.0 || (!locateTip && length(point - start) > budget + rootWidth + RIM_REACH)) return;
    rootWidth *= smoothstep(0.0, 0.08, budget);
    float traveled = 0.0;
    for (int index = 0; index < 4; ++index) {
        float segment = total * (index % 2 == 0 ? 0.29 : 0.21);
        vec2 end = start + direction * segment;
        if (locateTip && budget > traveled) tip = start + direction * min(segment, budget - traveled);
        float width = rootWidth * pow(max(0.0, 1.0 - traveled / total), 1.65);
        float endWidth = max(0.0007, rootWidth * pow(max(0.0, 1.0 - (traveled + segment) / total), 1.65));
        taperedCut(point, start, end, vec2(width, endWidth), budget - traveled, closest);
        traveled += segment;
        float turn = (index % 2 == 0 ? 1.0 : -1.0) * side * mix(0.35, 0.72, randomAt(key + 6 + index));
        if (index == 1 && branch < 3) {
            vec2 spur = rotateBy(-turn * 1.6) * direction;
            vec2 elbow = end + spur * total * 0.18;
            taperedCut(point, end, elbow, vec2(endWidth * 0.51, endWidth * 0.22), budget - traveled - 0.015, closest);
            taperedCut(point, elbow, elbow + rotateBy(turn * 0.7) * spur * total * 0.13,
                vec2(endWidth * 0.22, 0.0007), budget - traveled - 0.015 - total * 0.18, closest);
        }
        direction = rotateBy(turn) * direction;
        start = end;
    }
}

float riftDistance(vec2 point) {
    float hole = aperture(point), branches = 2.0;
    int count = 4 + int(randomAt(6) > 0.48);
    vec2 unusedTip;
    for (int i = 0; i < count; ++i) fracture(point, i, branches, false, unusedTip);
    // Round the re-entrant corner where a branch opens into the main cavity.
    float join = max(0.032 - abs(hole - branches), 0.0);
    return min(hole, branches) - join * join / (4.0 * 0.032);
}

// A broken dial sits at the same parallax depth as the stars. The plate stays still while its hand slips back.
vec3 dialPrint(vec2 point) {
    vec3 ink = INK * 0.38;
    float reveal = smoothstep(0.22, 0.46, shapeAge);
    vec2 center = vec2((randomAt(752) - 0.5) * halfLength * 0.34, (randomAt(753) - 0.5) * 0.06);
    vec2 p = point - center;
    float radius = halfLength * 0.34;
    float r = length(p);
    if (reveal <= 0.0 || r > radius + 2.0 * aa) return ink;

    float orientation = randomAt(754) * 2.0 * PI;
    vec2 local = rotateBy(-orientation) * p;
    float intact = smoothstep(-0.005, 0.005, 0.48 * r - local.x + 0.15 * abs(local.y));
    float band = covered(abs(r - radius * 0.95) - 0.0022);
    float marks = 0.0;
    if (r > radius * 0.65) {
        float division = atan(local.y, local.x) * (24.0 / (2.0 * PI));
        float nearest = floor(division + 0.5);
        float major = step(mod(nearest, 3.0), 0.1);
        float across = abs(division - nearest) * (2.0 * PI / 24.0) * r;
        marks = covered(max(across - mix(0.0015, 0.003, major),
                    max(radius * mix(0.83, 0.68, major) - r, r - radius * 0.93)));
    }
    ink = mix(ink, DIAL_INK, reveal * intact * band);
    ink = mix(ink, DIAL_PAPER, reveal * intact * marks * 0.78);

    float beat = age * 3.75;
    float stepIndex = floor(beat);
    float odd = mod(stepIndex, 2.0);
    float turn = 3.0 * floor(stepIndex * 0.5) + odd
               + (1.0 + odd) * smoothstep(0.87, 1.0, fract(beat));
    float angle = orientation - turn * PI / 12.0;
    vec2 axis = vec2(cos(angle), sin(angle));
    float along = dot(p, axis);
    float across = abs(dot(p, vec2(-axis.y, axis.x)));
    float taper = clamp(along / radius, 0.0, 1.0);
    float hand = covered(max(across - mix(0.0045, 0.001, taper),
                             max(-along - radius * 0.14, along - radius * 0.80)));
    float pin = covered(r - 0.006);
    return mix(ink, mix(DIAL_PAPER, ICE, smoothstep(0.58, 0.80, taper)),
               reveal * max(hand, pin));
}

vec3 innerSpace(vec2 point) {
    vec2 grid = point * 9.0;
    ivec2 cell = ivec2(floor(grid));
    int key = 4000 + cell.x * 157 + cell.y * 1331;
    vec2 center = mix(vec2(0.20), vec2(0.80), vec2(randomAt(key), randomAt(key + 1)));
    vec2 offset = abs(fract(grid) - center) / 9.0;
    float pulse = 0.5 + 0.5 * sin(2.0 * PI * (age * mix(1.4, 4.2, randomAt(key + 2)) + randomAt(key + 3)));
    float flare = pulse * pulse * pulse;
    float size = mix(0.0026, 0.016, pow(randomAt(key + 4), 2.0)) * (0.52 + 0.9 * flare);
    float star = sqrt(offset.x) + sqrt(offset.y / 1.4);
    float intensity = covered(star * star - size) * (0.14 + 0.86 * pulse);
    return mix(dialPrint(point), mix(vec3(0.5, 0.68, 1.0), ICE, flare), intensity);
}

vec3 insideRift(vec2 point, vec2 parallax, float depth) {
    float hitDepth = depth;
    vec2 hit = point + parallax * depth;
    bool wall = false;
    float previousDepth = 0.0;
    for (int stepIndex = 1; stepIndex <= 9; ++stepIndex) {
        float sampleDepth = depth * float(stepIndex) / 9.0;
        if (riftDistance(point + parallax * sampleDepth) + sampleDepth * 0.22 >= 0.0) {
            float lo = previousDepth, hi = sampleDepth;
            for (int refine = 0; refine < 3; ++refine) {
                float mid = (lo + hi) * 0.5;
                if (riftDistance(point + parallax * mid) + mid * 0.22 >= 0.0) hi = mid;
                else lo = mid;
            }
            hitDepth = hi;
            hit = point + parallax * hi;
            wall = true;
            break;
        }
        previousDepth = sampleDepth;
    }
    if (!wall) return innerSpace(hit);
    float surface = riftDistance(hit);
    vec2 gradient = vec2(riftDistance(hit + vec2(0.002, 0.0)), riftDistance(hit + vec2(0.0, 0.002))) - surface;
    vec2 inward = -gradient / max(length(gradient), 0.00001);
    float lighting = dot(inward, normalize(vec2(-0.52, 0.85)));
    float band = hitDepth / max(depth, 0.001);
    vec3 color = band < 0.18 ? COBALT : band < 0.52 ? INDIGO * 1.65 : INDIGO * 0.56;
    if (lighting < 0.05) color *= 0.33;
    vec2 printUV = vec2(hit.x, hitDepth + hit.x * 0.19) * 102.0;
    float dotMask = length(fract(printUV) - 0.5);
    color *= mix(1.0, 0.40, (1.0 - smoothstep(0.17, 0.34, dotMask)) * (1.0 - smoothstep(0.0025, 0.010, aa)));
    float patch = brokenLine(hit.x * 18.0 + hit.y * 7.0, 484);
    if (lighting > 0.26 && patch > 0.50 && band < (patch - 0.41) * 0.52) color = ICE;
    float scratch = abs(fract(hit.x * 31.0 + hitDepth * 11.0) - 0.5);
    if (patch > 0.64 && lighting > 0.12 && band < 0.54 && scratch < 0.043) color = ICE * 0.89;
    return color;
}

// Straight-alpha layers. Keep the sampled terrain and the opaque cavity independent.
void overlay(inout vec4 base, vec3 color, float opacity) {
    float a = clamp(opacity, 0.0, 1.0);
    float behind = base.a * (1.0 - a);
    base = vec4((base.rgb * behind + color * a) / max(a + behind, 0.00001), a + behind);
}

void rimEffects(vec2 point, float distance, inout vec4 color) {
    if (distance < -0.04 || distance >= RIM_REACH) return;
    float strength = smoothstep(0.008, 0.18, shapeAge);
    float openingAge = age * RiftOpeningRate;
    float surge = smoothstep(0.20, 0.40, openingAge) * (1.0 - smoothstep(0.44, 0.62, openingAge));
    float breath = 0.5 + 0.5 * sin(age * 5.0 + dot(point, vec2(3.0, -2.0)));
    float reach = RIM_REACH * (0.64 + 0.22 * breath + 0.14 * surge);
    float outside = max(distance, 0.0);
    float halo = 1.0 - smoothstep(0.0, reach, outside);
    float lip = 1.0 - smoothstep(0.0, 0.020 + aa, abs(distance));
    float fringe = smoothstep(-0.033, -0.004, distance);
    vec3 light = mix(COBALT, vec3(0.37, 0.83, 1.0), halo * halo);
    overlay(color, mix(light, ICE, lip * (0.54 + 0.35 * surge)),
            strength * fringe * (0.44 * halo * halo + 0.48 * lip));
    if (distance >= -0.004 || strength <= 0.0) return;
    float side = point.y > banksAt(clamp(point.x, -halfLength, halfLength)).x ? 1.0 : -1.0;
    // Walk the upper bank forward and the lower bank backward. Three groups share a quarter of that circuit.
    float along = clamp(point.x / (2.0 * halfLength) + 0.5, 0.0, 1.0);
    float perimeter = side > 0.0 ? 0.5 * along : 1.0 - 0.5 * along;
    float sector = fract(perimeter + randomAt(810)) * 3.0;
    float span = fract(sector) - 0.5;
    int key = 820 + 17 * int(floor(sector));
    float phase = floor(age * 2.6 + randomAt(key + 1));
    float jump = (randomAt(key + 4 + int(phase)) - 0.5) * 0.10;
    float local = (span + jump) / 0.255 + 0.5;
    if (local < 0.0 || local >= 1.0 || abs(point.x) >= halfLength) return;
    float tile = floor(local * 3.0);
    float height = mix(0.009, 0.029, randomAt(key + 6 + int(tile)));
    float strip = abs(distance + height * (0.85 + 0.45 * sin(tile * 3.9 + phase))) - height * 0.62;
    float block = covered(strip) * (1.0 - smoothstep(0.36, 0.48, abs(fract(local * 3.0) - 0.5)));
    overlay(color, mix(COBALT, ICE, tile == 1.0 ? 0.64 : 0.13), block * strength * 0.88);
}

vec4 displacedScene(vec2 point, vec2 pixelX, vec2 pixelY) {
    float openingAge = age * RiftOpeningRate;
    float pulse = smoothstep(0.34, 0.49, openingAge) * (1.0 - smoothstep(0.50, 0.67, openingAge));
    if (pulse <= 0.0) return vec4(0.0);
    float ignored = 2.0;
    vec2 tip;
    fracture(point, 0, ignored, true, tip);
    vec2 outward = normalize(tip);
    vec2 tangent = vec2(-outward.y, outward.x);
    vec2 delta = point - tip;
    vec2 local = vec2(dot(delta, outward), dot(delta, tangent));
    float band = abs(local.y - 0.12 * local.x) / 0.085 + abs(local.x - 0.045) / 0.28;
    float mask = 1.0 - smoothstep(0.62, 1.0, band);
    if (mask <= 0.0) return vec4(0.0);
    vec2 shift = (tangent + 0.35 * outward) * (local.y < 0.0 ? -1.0 : 1.0) * 0.062 * pulse * mask;
    float det = pixelX.x * pixelY.y - pixelY.x * pixelX.y;
    vec2 pixels = vec2(shift.x * pixelY.y - shift.y * pixelY.x, pixelX.x * shift.y - pixelX.y * shift.x) / det;
    vec2 size = vec2(textureSize(SamplerSceneColor, 0));
    vec2 uv = clamp((gl_FragCoord.xy + pixels) / size, 0.5 / size, 1.0 - 0.5 / size);
    return vec4(textureLod(SamplerSceneColor, uv, 0.0).rgb, mask * pulse);
}

void main() {
    vec2 horizontal = dFdx(planePosition), vertical = dFdy(planePosition);
    vec3 dx = dFdx(viewPosition), dy = dFdy(viewPosition);
    float determinant = horizontal.x * vertical.y - horizontal.y * vertical.x;
    if (abs(determinant) < 1e-12) discard;
    vec3 axisU = (dx * vertical.y - dy * horizontal.y) / determinant;
    vec3 axisV = (dy * horizontal.x - dx * vertical.x) / determinant;
    vec3 normal = normalize(cross(axisV, axisU));
    vec3 parallelSight = projectionEye.z > 0.0 ? -projectionEye.xyz : projectionEye.xyz;
    vec3 sight = abs(projectionEye.w) < 0.00001 ? normalize(parallelSight) : normalize(viewPosition - projectionEye.xyz / projectionEye.w);
    float downward = -dot(sight, normal);
    if (downward <= 0.0) discard;
    shapeAge = riftState.x;
    seed = uint(riftState.y);
    // Keep the old 48-tick clock for glints and pulses during the longer hold.
    age = (RiftClockBase + riftState.z * 91.0) / 48.0;
    if (age < 0.008 || shapeAge < 0.008) discard;
    halfLength = mix(0.37, 0.51, randomAt(3));
    mat2 rotation = rotateBy(2.0 * PI * randomAt(4));
    vec2 point = rotation * planePosition * 1.16;
    aa = clamp(0.46 * (length(horizontal) + length(vertical)) * 1.16, 0.0008, 0.013);
    float distance = riftDistance(point);
    float coverage = covered(distance - 0.003);
    vec3 color = INK;
    vec3 dualU = cross(normal, axisV), dualV = cross(axisU, normal);
    vec2 slide = vec2(dot(sight, dualU) / dot(axisU, dualU), dot(sight, dualV) / dot(axisV, dualV));
    vec2 parallax = rotation * slide * length(axisU) / max(downward, 0.055);
    if (distance <= 0.0) {
        float depth = mix(0.003, 0.19, smoothstep(0.10, 0.42, shapeAge));
        color = insideRift(point, parallax, depth);
        if (shapeAge < 0.15 && brokenLine(point.x * 21.0, 712) > 0.53) color = ICE;
    }
    vec4 surface = vec4(color, coverage);
    rimEffects(point, distance, surface);
    vec4 scene = surface.a < 0.998 ? displacedScene(point, rotation * horizontal * 1.16, rotation * vertical * 1.16) : vec4(0.0);
    if (max(surface.a, scene.a) <= 0.002) discard;
    vec4 fogged = apply_fog(surface * ColorModulator, fogDistance.x, fogDistance.y,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
    overlay(scene, fogged.rgb, fogged.a);
    fragColor = scene;
}
