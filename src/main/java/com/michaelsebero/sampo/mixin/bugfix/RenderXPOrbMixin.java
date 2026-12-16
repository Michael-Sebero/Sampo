package com.michaelsebero.sampo.mixin.bugfix;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderXPOrb;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/// [MC-108003](https://bugs.mojang.com/browse/MC-108003): experience orbs turn dark when seen from above or below.
///
/// The orb is a sprite turned to face the camera and lit like an item, with its normal pointing up the sprite. Once
/// the sprite tilts to face a camera above or below it, that normal tilts away from the item lights overhead and the
/// orb darkens. The normal is now counter-rotated so it points straight up in the world, which is what it does when
/// the orb is seen from the side, so the orb is shaded the same from every angle.
@Mixin(RenderXPOrb.class)
public abstract class RenderXPOrbMixin {

	@WrapOperation(method = "doRender(Lnet/minecraft/entity/item/EntityXPOrb;DDDFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BufferBuilder;normal(FFF)Lnet/minecraft/client/renderer/BufferBuilder;"))
	private BufferBuilder sampo$worldUpNormal(final BufferBuilder buffer, final float x, final float y, final float z, final Operation<BufferBuilder> original) {
		final RenderManager renderManager = Minecraft.getMinecraft().getRenderManager();
		// The sprite's tilt about X, as doRender applies it
		final float pitch = (renderManager.options.thirdPersonView == 2 ? -1 : 1) * -renderManager.playerViewX * (float) (Math.PI / 180);

		return original.call(buffer, 0.0F, MathHelper.cos(pitch), -MathHelper.sin(pitch));
	}
}
