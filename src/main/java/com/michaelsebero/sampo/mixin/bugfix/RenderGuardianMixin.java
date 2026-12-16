package com.michaelsebero.sampo.mixin.bugfix;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderGuardian;
import net.minecraft.entity.monster.EntityGuardian;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// [MC-79867](https://bugs.mojang.com/browse/MC-79867): a guardian's beam makes nearby entities look too bright.
///
/// The beam turns off lighting and face culling and sets the lightmap to full brightness, and leaves all three that
/// way, so every entity drawn after it loses its shading. They are put back once the beam is drawn.
@Mixin(RenderGuardian.class)
public abstract class RenderGuardianMixin {

	@Unique
	private float sampo$lightmapX;

	@Unique
	private float sampo$lightmapY;

	@Inject(method = "doRender(Lnet/minecraft/entity/monster/EntityGuardian;DDDFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/OpenGlHelper;setLightmapTextureCoords(IFF)V"))
	private void sampo$saveLightmap(final EntityGuardian entity, final double x, final double y, final double z, final float entityYaw, final float partialTicks, final CallbackInfo callbackInfo) {
		sampo$lightmapX = OpenGlHelper.lastBrightnessX;
		sampo$lightmapY = OpenGlHelper.lastBrightnessY;
	}

	@Inject(method = "doRender(Lnet/minecraft/entity/monster/EntityGuardian;DDDFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;popMatrix()V", shift = At.Shift.AFTER))
	private void sampo$restoreState(final EntityGuardian entity, final double x, final double y, final double z, final float entityYaw, final float partialTicks, final CallbackInfo callbackInfo) {
		GlStateManager.enableLighting();
		GlStateManager.enableCull();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, sampo$lightmapX, sampo$lightmapY);
	}
}
