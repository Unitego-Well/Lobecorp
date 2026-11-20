#version 330 core

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
flat in vec2 ageAndSeed;

out vec4 fragColor;

const int BANK_POINTS = 9;
const vec2 BRANCH_ENDS[6] = vec2[6](
    vec2(-0.82, -0.39), vec2(-0.34, -0.76), vec2(0.55, -0.69),
    vec2(-0.76, 0.50), vec2(0.12, 0.79), vec2(0.82, 0.33)
);
const int BRANCH_ROOTS[6] = int[6](1, 3, 6, 2, 5, 7);
const float OPENING_WIDTH[9] = float[9](0.0, 0.077, 0.115, 0.195, 0.245, 0.199, 0.145, 0.084, 0.0);
const vec2 FACE_LIGHT = vec2(-0.6, -0.8);

float variation(uint seed, int key) {
    uint hash = seed + uint(key) * 0x9e3779b9u;
    hash = (hash ^ (hash >> 16u)) * 0x7feb352du;
    hash = (hash ^ (hash >> 15u)) * 0x846ca68bu;
    return float((hash ^ (hash >> 16u)) & 65535u) / 65535.0;
}

vec2 bankPoint(uint seed, int index, float side, vec2 opening) {
    int key = index + (side > 0.0 ? 13 : 27);
    float center = (variation(seed, index) - 0.5) * 0.17;
    float width = OPENING_WIDTH[index] * mix(0.71, 1.28, variation(seed, key));
    float offset = index > 0 && index < BANK_POINTS - 1 ? (variation(seed, key + 32) - 0.5) * 0.10 : 0.0;
    return vec2(-0.64 + float(index) * 0.16 + offset, center + width * side) * opening;
}

float segmentProgress(vec2 point, vec2 start, vec2 along) {
    return clamp(dot(point - start, along) / max(dot(along, along), 0.000001), 0.0, 1.0);
}

void measureBank(vec2 point, vec2 start, vec2 end, inout vec2 surface, inout bool inside) {
    vec2 along = end - start;
    vec2 normal = vec2(-along.y, along.x) / max(length(along), 0.0001);
    float distanceToEdge = length(point - (start + along * segmentProgress(point, start, along)));
    if (distanceToEdge < surface.x) {
        surface = vec2(distanceToEdge, dot(normal, FACE_LIGHT));
    }
    if ((start.y > point.y) != (end.y > point.y)) {
        float crossing = start.x + (point.y - start.y) * along.x / along.y;
        if (point.x < crossing) {
            inside = !inside;
        }
    }
}

vec3 openingSurface(vec2 point, uint seed, vec2 opening) {
    vec2 upper = bankPoint(seed, 0, -1.0, opening);
    vec2 lower = upper;
    vec2 surface = vec2(3.0, 0.0);
    bool inside = false;
    for (int index = 1; index < BANK_POINTS; ++index) {
        vec2 nextUpper = bankPoint(seed, index, -1.0, opening);
        vec2 nextLower = bankPoint(seed, index, 1.0, opening);
        measureBank(point, nextUpper, upper, surface, inside);
        measureBank(point, lower, nextLower, surface, inside);
        upper = nextUpper;
        lower = nextLower;
    }
    return vec3(inside ? -surface.x : surface.x, surface.y, 1.0);
}

void measureBranch(vec2 point, vec2 start, vec2 end, vec2 widths, vec2 travel, inout vec3 surface) {
    vec2 along = end - start;
    float fraction = segmentProgress(point, start, along);
    vec2 fromSpine = point - (start + along * fraction);
    float distanceToSpine = length(fromSpine);
    float distanceToEdge = distanceToSpine - mix(widths.x, widths.y, fraction);
    if (distanceToEdge < surface.x) {
        float facing = dot(fromSpine, FACE_LIGHT) / max(distanceToSpine, 0.0001);
        float brightness = mix(0.92, 0.20, smoothstep(0.1, 1.0, mix(travel.x, travel.y, fraction)));
        surface = vec3(distanceToEdge, facing, brightness);
    }
}

void addBranch(vec2 point, uint seed, int branch, float age, float closing, vec2 opening, inout vec3 surface) {
    int key = 75 + branch * 19;
    float delay = mix(0.13, 0.23, variation(seed, key));
    float duration = mix(0.16, 0.25, variation(seed, key + 1));
    float growth = smoothstep(delay, delay + duration, age) * closing;
    if (growth <= 0.0) {
        return;
    }

    vec2 root = bankPoint(seed, BRANCH_ROOTS[branch], branch < 3 ? -1.0 : 1.0, opening);
    vec2 end = BRANCH_ENDS[branch] * mix(0.84, 1.02, variation(seed, key + 2));
    vec2 direction = end - root;
    vec2 across = normalize(vec2(-direction.y, direction.x));
    float rootWidth = mix(0.059, 0.087, variation(seed, key + 3));
    vec2 previous = root;
    float previousWidth = rootWidth;
    vec2 forkRoot = root;

    for (int step = 1; step <= 5; ++step) {
        float start = float(step - 1) * 0.2;
        if (growth <= start) {
            break;
        }
        float finish = float(step) * 0.2;
        float bend = step == 5 ? 0.0 : (variation(seed, key + 3 + step) - 0.5) * 0.24;
        vec2 next = mix(root, end, finish) + across * bend;
        float width = mix(rootWidth * (1.0 - finish), 0.004, finish) * mix(0.72, 1.24, variation(seed, key + 8 + step));
        float reveal = clamp((growth - start) * 5.0, 0.0, 1.0);
        measureBranch(point, previous, mix(previous, next, reveal), vec2(previousWidth, width * reveal),
                      vec2(start, mix(start, finish, reveal)), surface);
        if (step == 3) {
            forkRoot = next;
        }
        previous = next;
        previousWidth = width;
    }

    float fork = clamp((growth - 0.60) * 2.5, 0.0, 1.0);
    if (fork > 0.0) {
        float side = variation(seed, key + 14) < 0.5 ? -1.0 : 1.0;
        vec2 elbow = forkRoot + direction * 0.16 + across * side * mix(0.080, 0.13, variation(seed, key + 15));
        vec2 tip = elbow + direction * 0.14 + across * side * mix(0.045, 0.090, variation(seed, key + 16));
        float first = min(fork * 2.0, 1.0);
        measureBranch(point, forkRoot, mix(forkRoot, elbow, first), vec2(rootWidth * 0.39, 0.015 * first),
                      vec2(0.46, mix(0.46, 0.75, first)), surface);
        if (fork > 0.5) {
            float second = fork * 2.0 - 1.0;
            measureBranch(point, elbow, mix(elbow, tip, second), vec2(0.015, 0.003 * second),
                          vec2(0.75, mix(0.75, 1.0, second)), surface);
        }
    }
}

void main() {
    float age = ageAndSeed.x;
    uint seed = uint(round(ageAndSeed.y * 255.0));
    float flatten = 1.0 - smoothstep(0.85, 1.0, age);
    vec2 opening = vec2(smoothstep(0.0, 0.14, age), smoothstep(0.025, 0.19, age)) * vec2(sqrt(flatten), flatten);
    if (opening.x < 0.015 || opening.y < 0.012) {
        discard;
    }

    float tilt = mix(0.29, 0.53, variation(seed, 68));
    vec2 point = mat2(cos(tilt), -sin(tilt), sin(tilt), cos(tilt)) * (texCoord0 * 2.0 - 1.0);
    vec3 surface = openingSurface(point, seed, opening);
    float closing = 1.0 - smoothstep(0.77, 0.96, age);
    for (int branch = 0; branch < 6; ++branch) {
        addBranch(point, seed, branch, age, closing, opening, surface);
    }

    float distanceToEdge = surface.x;
    float antialias = clamp(fwidth(distanceToEdge) * 0.65, 0.0012, 0.015);
    float interior = 1.0 - smoothstep(-antialias, antialias, distanceToEdge);
    float litFace = smoothstep(-0.28, 0.92, surface.y);
    float faceWidth = mix(0.018, 0.074, litFace);
    float bevel = 1.0 - smoothstep(faceWidth * 0.34, faceWidth, max(0.0, -distanceToEdge));
    float rimWidth = mix(0.002, 0.008, surface.z);
    float rim = 1.0 - smoothstep(rimWidth, rimWidth + antialias, abs(distanceToEdge));
    float halo = exp(-max(0.0, distanceToEdge) * 83.0) * (1.0 - smoothstep(0.025, 0.064, distanceToEdge));
    float pulse = 0.88 + 0.12 * sin(age * 24.0 + variation(seed, 69) * 6.28318);
    float intensity = surface.z * pulse * mix(0.22, 1.0, flatten);

    vec3 bottom = vec3(0.003, 0.004, 0.010);
    vec3 wall = vec3(0.012, 0.076, 0.270) * bevel * mix(0.28, 1.0, litFace) * intensity;
    vec3 blue = (vec3(0.12, 1.05, 2.00) * rim + vec3(0.01, 0.17, 0.80) * halo * (1.0 - interior)) * intensity;
    float coverage = max(interior, max(halo * intensity * 0.40, rim * intensity));
    if (coverage < 0.004) {
        discard;
    }

    vec4 color = vec4(mix(vec3(0.0), bottom + wall, interior) + blue, coverage) * ColorModulator;
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
