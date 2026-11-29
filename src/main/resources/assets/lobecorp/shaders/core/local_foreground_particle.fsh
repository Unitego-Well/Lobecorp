#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
uniform sampler2D Sampler0;
uniform sampler2D SceneDepth;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;
flat in vec4 foregroundCenter;
flat in mat4 inverseProjection;
flat in float depthSign;
out vec4 fragColor;
void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    float sceneDepth = texelFetch(SceneDepth, pixel, 0).r;
    if ((gl_FragCoord.z - sceneDepth) * depthSign > 0.0) {
        vec2 ndc = gl_FragCoord.xy / vec2(textureSize(SceneDepth, 0)) * 2.0 - 1.0;
        float ndcZ = depthSign > 0.0 ? sceneDepth * 2.0 - 1.0 : sceneDepth;
        vec4 scene = inverseProjection * vec4(ndc, ndcZ, 1.0);
        vec3 offset = scene.xyz / scene.w - foregroundCenter.xyz;
        if (dot(offset, offset) > foregroundCenter.w * foregroundCenter.w) {
            discard;
        }
    }
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
