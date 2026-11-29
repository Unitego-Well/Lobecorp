#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>
in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;
uniform sampler2D Sampler2;
uniform sampler2D ForegroundCenters;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec2 texCoord0;
out vec4 vertexColor;
flat out vec4 foregroundCenter;
flat out mat4 inverseProjection;
flat out float depthSign;
float centerWord(int index) {
    int width = textureSize(ForegroundCenters, 0).x;
    uvec4 bytes = uvec4(round(texelFetch(ForegroundCenters, ivec2(index % width, index / width), 0) * 255.0));
    return uintBitsToFloat(bytes.r | (bytes.g << 8u) | (bytes.b << 16u) | (bytes.a << 24u));
}
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    texCoord0 = UV0;
    vertexColor = Color * sample_lightmap(Sampler2, UV2);
    int first = (gl_VertexID / 4) * 4;
    foregroundCenter = vec4((ModelViewMat * vec4(centerWord(first), centerWord(first + 1), centerWord(first + 2), 1.0)).xyz, centerWord(first + 3));
    inverseProjection = inverse(ProjMat);
    depthSign = ProjMat[2][2] > 0.0 ? -1.0 : 1.0;
}
