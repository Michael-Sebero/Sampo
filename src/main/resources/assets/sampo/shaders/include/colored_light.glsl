// Sampo colored light. Imported into Embeddium Legacy's terrain vertex shader right after terrain_lighting.glsl.
//
// The lightmap color of a vertex is split into what sky light alone would give and what block light adds on top.
// Only the block-light part is tinted, by the hue carried in a_SampoLightTint, so daylight stays white while a red
// lamp lights its surroundings red. A tint with alpha 0 means "no colored light here" and leaves vanilla's color.
//
// The tint's alpha is the colored light's level (1-15 as 17/255-255/255). Where vanilla block light is brighter than
// that, some of it comes from somewhere the colored light does not reach, and the tint fades towards white in
// proportion, so a faint colored fringe cannot recolor a surface lit by something else.

vec4 _sampo_light_color(ivec2 lightCoord) {
    vec4 full = _light_color(lightCoord);

#if defined(SAMPO_COLORED_LIGHT) && !defined(CELERITAS_NO_LIGHTMAP)
    vec4 tint = a_SampoLightTint;

    if (tint.a > 0.01) {
        float coloredLevel = tint.a * 15.0;
        float blockLevel = float(lightCoord.x) / 16.0;
        // Level 15 (always, unless desaturate is on) applies the tint in full, exactly as without the fade
        float strength = tint.a > 0.999 ? 1.0 : clamp(coloredLevel / max(blockLevel, 1.0), 0.0, 1.0);

        vec3 skyOnly = _light_color(ivec2(0, lightCoord.y)).rgb;
        vec3 blockPart = max(full.rgb - skyOnly, vec3(0.0));
        full.rgb = skyOnly + blockPart * mix(vec3(1.0), tint.rgb, strength);
    }
#endif

    return full;
}
