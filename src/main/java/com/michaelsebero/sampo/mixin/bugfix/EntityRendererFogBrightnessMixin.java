package com.michaelsebero.sampo.mixin.bugfix;

import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// [MC-31681](https://bugs.mojang.com/browse/MC-31681), [MC-118971](https://bugs.mojang.com/browse/MC-118971): fog and
/// the sky darken when the camera is indoors, under trees or inside a block.
///
/// Every tick vanilla eases `fogColor1` towards the light level at the camera, blended towards 1 by render distance,
/// and multiplies the fog and clear color by it. At 32 chunks the light level has no weight; below that, a roof
/// overhead dims the whole sky. The multiplier is kept at 1, as at 32 chunks and as since 1.13.
@Mixin(EntityRenderer.class)
public abstract class EntityRendererFogBrightnessMixin {

	@Shadow
	private float fogColor1;

	@Inject(method = "updateRenderer", at = @At("RETURN"))
	private void sampo$ignoreCameraLight(final CallbackInfo callbackInfo) {
		fogColor1 = 1.0F;
	}
}
