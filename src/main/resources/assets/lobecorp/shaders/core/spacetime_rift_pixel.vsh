#version 330 core
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <photon:particle.glsl>

out vec2 surfaceUv;
flat out vec3 riftState;

void main() {
    ParticleData data = getParticleData();
    vec3 position = data.Position;
#ifdef PARTICLE_INSTANCE
    position += ModelOffset;
#endif
    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);
    surfaceUv = data.UV;
    vec2 seedBytes = floor(data.Color.gb * 255.0 + 0.5);
    riftState = vec3(data.Color.r, dot(seedBytes, vec2(256.0, 1.0)), 1.0 - data.Color.a);
}
