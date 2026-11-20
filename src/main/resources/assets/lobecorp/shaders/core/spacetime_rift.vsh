#version 330 core

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <photon:particle.glsl>

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec2 texCoord0;
flat out vec2 ageAndSeed;

void main() {
    ParticleData data = getParticleData();
    vec3 position = data.Position;
#ifdef PARTICLE_INSTANCE
    position += ModelOffset;
#endif
    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);
    sphericalVertexDistance = fog_spherical_distance(position);
    cylindricalVertexDistance = fog_cylindrical_distance(position);
    texCoord0 = data.UV;
    ageAndSeed = data.Color.rg;
}
