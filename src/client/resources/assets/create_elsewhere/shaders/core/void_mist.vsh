#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

// a point on the way from the eye through this pixel is at + depth * further, both divided by w
layout(location = 0) out vec4 at;
layout(location = 1) flat out vec4 further;

void main() {
    vec2 corner = vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2) * 2.0 - 1.0;
    mat4 back = inverse(ProjMat * ModelViewMat);
    gl_Position = vec4(corner, 0.0, 1.0);
    at = back * vec4(corner, 0.0, 1.0);
    further = back[2];
}
