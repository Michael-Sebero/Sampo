package com.michaelsebero.sampo.mixin.bugfix;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/// [MC-123654](https://bugs.mojang.com/browse/MC-123654): clouds are turned off below 4 chunks of render distance,
/// whatever the cloud setting says. The setting now applies at every render distance.
@Mixin(GameSettings.class)
public abstract class GameSettingsLowRenderDistanceCloudsMixin {

	@ModifyExpressionValue(method = "shouldRenderClouds", at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;renderDistanceChunks:I"))
	private int sampo$cloudsAtAnyRenderDistance(final int renderDistanceChunks) {
		return Math.max(renderDistanceChunks, 4);
	}
}
