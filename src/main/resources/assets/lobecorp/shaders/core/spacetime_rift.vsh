#version 330 core

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <photon:particle.glsl>

out vec2 planePosition;
out vec3 viewPosition;
out vec2 fogDistance;
flat out vec3 riftState;
flat out vec4 projectionEye;

void main() {
    ParticleData data = getParticleData();
    vec3 position = data.Position;
#ifdef PARTICLE_INSTANCE
    position += ModelOffset;
#endif
    vec4 view = ModelViewMat * vec4(position, 1.0);
    gl_Position = ProjMat * view;
    planePosition = data.UV * 2.0 - 1.0;
    viewPosition = view.xyz;
    fogDistance = vec2(fog_spherical_distance(position), fog_cylindrical_distance(position));
    // The rim emitters read this same particle color when choosing their spawn points.
    vec2 seedBytes = floor(data.Color.gb * 255.0 + 0.5);
    riftState = vec3(data.Color.r, dot(seedBytes, vec2(256.0, 1.0)), 1.0 - data.Color.a);
    projectionEye = inverse(ProjMat) * vec4(0.0, 0.0, 1.0, 0.0);
}
