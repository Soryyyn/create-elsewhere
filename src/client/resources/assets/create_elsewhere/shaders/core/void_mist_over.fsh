#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D MistSampler;
uniform sampler2D MistDepthSampler;

layout(location = 0) out vec4 fragColor;

// The mist is drawn with fewer pixels than the screen has. Of the four round this one, those count that saw something as far away as
// what is here, so that no mist from behind a block lies over its edges.
void main() {
    ivec2 last = textureSize(MistSampler, 0) - 1;
    vec2 covers = vec2(textureSize(InSampler, 0)) / vec2(last + 1);
    float depth = texelFetch(InSampler, ivec2(gl_FragCoord.xy), 0).r;
    vec2 place = gl_FragCoord.xy / covers - 0.5;
    vec2 first = floor(place), part = place - first;
    vec4 mist = vec4(0.0);
    float wall = 0.0, sum = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 next = vec2(float(i & 1), float(i >> 1));
        ivec2 pixel = clamp(ivec2(first + next), ivec2(0), last);
        float saw = texelFetch(InSampler, ivec2((vec2(pixel) + 0.5) * covers), 0).r;
        vec2 near = mix(1.0 - part, part, next);
        float weight = (near.x * near.y + 0.0001) / (0.02 + abs(depth - saw) / max(max(depth, saw), 0.000001));
        mist += weight * texelFetch(MistSampler, pixel, 0);
        wall += weight * texelFetch(MistDepthSampler, pixel, 0).r;
        sum += weight;
    }
    mist /= sum;
    if (mist.a < 0.002)
        discard;

    // the colours are so dark that their steps would show as rings
    float grain = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    fragColor = vec4(mist.rgb + (grain - 0.5) / 255.0, mist.a);

    // what is see-through comes later, and must not show where nothing else does
    gl_FragDepth = max(depth, wall / sum);
}
