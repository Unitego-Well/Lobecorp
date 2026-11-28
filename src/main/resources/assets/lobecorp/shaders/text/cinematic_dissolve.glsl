if (effectProgress <= 0.0001) return current;
if (effectProgress >= 0.999) return vec4(0.0);
float seed = mod(glyphIndex, 8.0) / 7.0;
vec2 span = abs(atlasBasis * vec2(1.0));
vec2 pixels = max(vec2(4.0), span * vec2(textureSize(Sampler0, 0)));
vec2 p = (floor(uv * pixels) + 0.5) / pixels;
float neck = exp(-pow(abs((p.x - mix(0.28, 0.72, seed)) / 0.065), 2.0));
float front = 0.0;
float tail = 0.0;
for (int offset = 0; offset <= 4; ++offset) {
    vec2 at = p - vec2(0.0, float(offset) * 0.055);
    float connected = shape(at + vec2(0.0, 0.07)).a + shape(at - vec2(0.0, 0.07)).a;
    float winding = sin(at.x * 15.0 + seed * 6.0 + sin(at.y * 9.0)) * 0.12;
    float arrival = clamp(0.18 + (1.0 - at.y) * 0.62 + winding + abs(at.x - mix(0.24, 0.76, seed)) * 0.19 - connected * 0.055, 0.04, 0.78);
    if (offset == 0) {
        front = arrival;
        if (current.a >= 0.1 || neck <= 0.05) break;
    } else {
        float attached = shape(at).a * smoothstep(arrival, arrival + 0.05, effectProgress) * (1.0 - smoothstep(arrival + 0.12, arrival + 0.21, effectProgress));
        tail = max(tail, attached * neck * (1.0 - float(offset) / 5.0));
    }
}
float wet = smoothstep(front - 0.025, front + 0.025, effectProgress);
float edge = 1.0 - smoothstep(0.0, 0.045, abs(effectProgress - front));
vec3 crimson = mix(vec3(0.26, 0.006, 0.025), vec3(0.58, 0.035, 0.065), edge * 0.75);
float retained = current.a * (1.0 - smoothstep(front + 0.14, front + 0.19, effectProgress));
float alpha = max(retained, tail);
return vec4(retained < tail ? crimson : mix(current.rgb, crimson, wet), alpha < 0.035 ? 0.0 : alpha);
