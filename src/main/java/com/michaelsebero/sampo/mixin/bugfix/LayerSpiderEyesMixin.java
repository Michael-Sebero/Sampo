package com.michaelsebero.sampo.mixin.bugfix;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.layers.LayerSpiderEyes;
import net.minecraft.entity.monster.EntitySpider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// [MC-69696](https://bugs.mojang.com/browse/MC-69696): fire on burning spiders and cave spiders is drawn too dark.
///
/// A burning entity is drawn at full brightness, and its fire after it with the same lightmap. The glowing eyes
/// layer switches to full brightness for the eyes and then resets the lightmap to the entity's light level, not to
/// what it was, so the fire that follows is as dark as the spot the mob stands in. The lightmap the layer found is
/// put back instead.
@Mixin(LayerSpiderEyes.class)
public abstract class LayerSpiderEyesMixin {

	@Unique
	private float sampo$lightmapX;

	@Unique
	private float sampo$lightmapY;

	@Inject(method = "doRenderLayer(Lnet/minecraft/entity/monster/EntitySpider;FFFFFFF)V", at = @At("HEAD"))
	private void sampo$saveLightmap(final EntitySpider entity, final float limbSwing, final float limbSwingAmount, final float partialTicks, final float ageInTicks, final float netHeadYaw, final float headPitch, final float scale, final CallbackInfo callbackInfo) {
		sampo$lightmapX = OpenGlHelper.lastBrightnessX;
		sampo$lightmapY = OpenGlHelper.lastBrightnessY;
	}

	@Inject(method = "doRenderLayer(Lnet/minecraft/entity/monster/EntitySpider;FFFFFFF)V", at = @At("RETURN"))
	private void sampo$restoreLightmap(final EntitySpider entity, final float limbSwing, final float limbSwingAmount, final float partialTicks, final float ageInTicks, final float netHeadYaw, final float headPitch, final float scale, final CallbackInfo callbackInfo) {
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, sampo$lightmapX, sampo$lightmapY);
	}
}
