#version 330 core

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <photon:particle.glsl>

out vec2 surfaceUv;
out vec2 surfaceWorld;
flat out float surfacePhase;

void main() {
    ParticleData data = getParticleData();
    vec3 position = data.Position;
#ifdef PARTICLE_INSTANCE
    position += ModelOffset;
#endif
    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);
    surfaceUv = data.UV;
    surfaceWorld = position.xz;
    surfacePhase = 1.0 - data.Color.a;
}
