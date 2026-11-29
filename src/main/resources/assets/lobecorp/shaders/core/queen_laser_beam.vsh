#version 330 core

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <photon:particle.glsl>

out vec2 beamUv;
out vec4 beamColor;
out vec3 viewNormal;
out vec3 viewDir;

void main() {
    ParticleData data = getParticleData();
    vec3 position = data.Position;
#ifdef PARTICLE_INSTANCE
    position += ModelOffset;
#endif
    vec4 viewPos = ModelViewMat * vec4(position, 1.0);
    gl_Position = ProjMat * viewPos;
    beamUv = data.UV;
    beamColor = data.Color;
    viewNormal = normalize(mat3(ModelViewMat) * data.Normal);
    viewDir = normalize(-viewPos.xyz);
}
