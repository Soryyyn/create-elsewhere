#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <create_elsewhere:mist.glsl>

uniform isamplerBuffer MistFaces;

layout(location = 0) out vec3 at;
layout(location = 1) out vec4 colour;

// the corners of a cube, four for each side, as in Minecraft's clouds
const int CORNERS_X = 0xF03CC3, CORNERS_Y = 0x6666F0, CORNERS_Z = 0xC3F066;
const float SHADES[6] = float[](1.0, 1.0, 0.8, 0.8, 0.9, 0.9);

void main() {
    ivec4 face = texelFetch(MistFaces, gl_VertexIndex / 4);
    vec2 cell = vec2(face.xy);
    int side = face.z, steps = face.w, corner = gl_VertexIndex % 4;
    // upside down, each face would be seen from behind
    int index = max(side, 1) * 4 + (Shape.x > 0.0 ? corner : 3 - corner);
    float high = float((CORNERS_Y >> index & 1) == 1 ? steps >> 3 : steps & 7);
    vec2 inCell = vec2(CORNERS_X >> index & 1, CORNERS_Z >> index & 1);
    at = Corner.xyz + vec3((cell.x + inCell.x) * CELL, Shape.x * Shape.y * high, (cell.y + inCell.y) * CELL);
    colour = mix(Low, High, high / Shape.z);
    colour.rgb *= SHADES[side];
    // the one flat face lies a little under the lowest hills, all the way to where the mist ends
    if (side == 0)
        at = vec3((2.0 * inCell.x - 1.0) * Shape.w, Corner.y - 0.3 * Shape.x, (2.0 * inCell.y - 1.0) * Shape.w);
    gl_Position = ProjMat * ModelViewMat * vec4(at, 1.0);
}
