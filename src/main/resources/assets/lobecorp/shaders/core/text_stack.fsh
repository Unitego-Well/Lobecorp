#version 330
#ifdef LIT_FOG
#moj_import <minecraft:fog.glsl>
in vec2 fogDistance;
#endif
uniform sampler2D Sampler0;
in vec2 atlasUV;
in vec2 localUV;
in vec4 tint;
in float phase;
out vec4 fragColor;

vec4 lc_over(vec4 base, vec4 layer, float strength, vec3 blended) {
    float src = clamp(layer.a * strength, 0.0, 1.0);
    float alpha = src + base.a * (1.0 - src);
    vec3 rgb = (1.0 - src) * base.a * base.rgb + src * mix(layer.rgb, blended, base.a);
    return vec4(alpha > 0.0 ? rgb / alpha : vec3(0.0), alpha);
}
vec4 lc_normal(vec4 base, vec4 layer, float s) { return lc_over(base, layer, s, layer.rgb); }
vec4 lc_replace(vec4 base, vec4 layer, float s) { return mix(base, layer, s); }
vec4 lc_add(vec4 base, vec4 layer, float s) { return lc_over(base, layer, s, min(vec3(1.0), base.rgb + layer.rgb)); }
vec4 lc_multiply(vec4 base, vec4 layer, float s) { return lc_over(base, layer, s, base.rgb * layer.rgb); }
vec4 lc_screen(vec4 base, vec4 layer, float s) { return lc_over(base, layer, s, 1.0 - (1.0 - base.rgb) * (1.0 - layer.rgb)); }
vec4 lc_overlay(vec4 base, vec4 layer, float s) {
    vec3 blend = mix(2.0 * base.rgb * layer.rgb, 1.0 - 2.0 * (1.0 - base.rgb) * (1.0 - layer.rgb), step(vec3(0.5), base.rgb));
    return lc_over(base, layer, s, blend);
}
void main() {
    vec4 ink = texture(Sampler0, atlasUV);
#ifdef INTENSITY
    ink = vec4(1.0, 1.0, 1.0, ink.r);
#endif
    float coverage = ink.a * tint.a;
    if (coverage < 0.1) discard;
    vec4 stackBase = vec4(ink.rgb * tint.rgb, 1.0);
    fragColor = stackBase;
    fragColor.a *= coverage;
    if (fragColor.a <= 0.0) discard;
#ifdef LIT_FOG
    fragColor = apply_fog(fragColor, fogDistance.x, fogDistance.y, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
#endif
}
