package com.michaelsebero.sampo.mixin.bugfix;

import net.minecraft.client.particle.ParticleFirework;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/// [MC-4544](https://bugs.mojang.com/browse/MC-4544): the flash of an exploding firework is drawn too dark.
///
/// The flash takes the light level of the spot where the firework bursts, so at night, high in the sky, it is barely
/// visible. It is a burst of light, so it is now drawn at full brightness like the firework's sparks.
@Mixin(ParticleFirework.Overlay.class)
public abstract class ParticleFireworkOverlayMixin {

	/// Full block and sky light, as lightmap coordinates.
	@Unique
	private static final int SAMPO$FULL_BRIGHT = 240;

	@ModifyArg(method = "renderParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BufferBuilder;lightmap(II)Lnet/minecraft/client/renderer/BufferBuilder;"), index = 0)
	private int sampo$fullSkyLight(final int skyLight) {
		return SAMPO$FULL_BRIGHT;
	}

	@ModifyArg(method = "renderParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BufferBuilder;lightmap(II)Lnet/minecraft/client/renderer/BufferBuilder;"), index = 1)
	private int sampo$fullBlockLight(final int blockLight) {
		return SAMPO$FULL_BRIGHT;
	}
}
