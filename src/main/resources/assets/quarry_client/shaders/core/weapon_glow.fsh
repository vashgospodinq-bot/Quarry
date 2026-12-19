#version 330
uniform sampler2D HandDepth;
layout(std140) uniform GlowSettings {
    vec4 tint;
    vec4 effect;
};
out vec4 fragColor;

const vec2 rays[8] = vec2[8](
    vec2(1,0), vec2(-1,0), vec2(0,1), vec2(0,-1),
    vec2(.707,.707), vec2(-.707,.707), vec2(.707,-.707), vec2(-.707,-.707)
);

float coverage(vec2 uv) {
    return 1.0 - step(0.999999, textureLod(HandDepth, uv, 0.0).r);
}

void main() {
    vec2 size = vec2(textureSize(HandDepth, 0));
    vec2 uv = gl_FragCoord.xy / size;
    if (coverage(uv) > 0.5) {
        fragColor = vec4(tint.rgb, tint.a);
        return;
    }
    vec2 radius = max(1.0, effect.x * size.y / 1080.0 * effect.z) / size;
    float edge = 0.0;
    float halo = 0.0;
    for (int i = 0; i < 8; ++i) {
        vec2 stepUV = rays[i] * radius;
        edge = max(edge, coverage(uv + stepUV));
        if (effect.y > 0.0) {
            halo += coverage(uv + 1.6 * stepUV) * .26;
            halo += coverage(uv + 2.6 * stepUV) * .09;
        }
    }
    vec3 rim = mix(tint.rgb, vec3(1.0), .34);
    fragColor = vec4(mix(tint.rgb, rim, edge), max(edge * .98, min(halo * effect.y, .82)));
}
