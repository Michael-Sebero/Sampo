package com.michaelsebero.sampo.mixin.bugfix;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/// [MC-123654](https://bugs.mojang.com/browse/MC-123654): below 4 chunks of render distance the sky, sun, moon and
/// stars are not drawn, and the sunrise does not tint the fog. [MC-41822](https://bugs.mojang.com/browse/MC-41822):
/// below 6 chunks the End sky shows black squares and triangles.
///
/// Both come from the sky pass's projection, whose far plane is twice the render distance: the sun and moon are 100
/// blocks away and the corners of the End sky box 173, so at low render distances they are cut off. Vanilla hides the
/// sky entirely below 4 chunks instead. The sky pass now always gets a far plane that holds the whole sky, and the
/// render distance checks are lifted. Sky, sun and moon are drawn with fog off or fogged to the sky color, so the
/// longer far plane shows nothing that the render distance should hide.
@Mixin(EntityRenderer.class)
public abstract class EntityRendererLowRenderDistanceSkyMixin {

	/// Holds the End sky box (corners at `100 * sqrt(3)`) and the sun and moon (100 away, up to 30 across).
	@Unique
	private static final float SAMPO$SKY_FAR_PLANE = 256.0F;

	@ModifyExpressionValue(method = "renderWorldPass", at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;renderDistanceChunks:I", ordinal = 0))
	private int sampo$alwaysRenderSky(final int renderDistanceChunks) {
		return Math.max(renderDistanceChunks, 4);
	}

	@ModifyExpressionValue(method = "updateFogColor", at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;renderDistanceChunks:I", ordinal = 1))
	private int sampo$alwaysTintFogAtSunrise(final int renderDistanceChunks) {
		return Math.max(renderDistanceChunks, 4);
	}

	@ModifyArg(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/glu/Project;gluPerspective(FFFF)V", ordinal = 0, remap = false), index = 3)
	private float sampo$skyFarPlane(final float farPlane) {
		return Math.max(farPlane, SAMPO$SKY_FAR_PLANE);
	}
}
