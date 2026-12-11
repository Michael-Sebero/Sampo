// Sampo colored light. Imported into Embeddium Legacy's terrain vertex shader right after terrain_lighting.glsl.
//
// The lightmap color of a vertex is split into what sky light alone would give and what block light adds on top.
// Only the block-light part is tinted, by the hue carried in a_SampoLightTint, so daylight stays white while a red
// lamp lights its surroundings red. A tint with alpha 0 means "no colored light here" and leaves vanilla's color.

vec4 _sampo_light_color(ivec2 lightCoord) {
    vec4 full = _light_color(lightCoord);

#if defined(SAMPO_COLORED_LIGHT) && !defined(CELERITAS_NO_LIGHTMAP)
    vec4 tint = a_SampoLightTint;

    if (tint.a > 0.5) {
        vec3 skyOnly = _light_color(ivec2(0, lightCoord.y)).rgb;
        vec3 blockPart = max(full.rgb - skyOnly, vec3(0.0));
        full.rgb = skyOnly + blockPart * tint.rgb;
    }
#endif

    return full;
}
