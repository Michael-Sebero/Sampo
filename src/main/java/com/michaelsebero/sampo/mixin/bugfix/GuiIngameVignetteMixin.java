package com.michaelsebero.sampo.mixin.bugfix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.util.math.MathHelper;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// [MC-75465](https://bugs.mojang.com/browse/MC-75465): the darkness vignette does not follow the light level while
/// the HUD is hidden.
///
/// Vanilla eases the vignette towards the light level each time it draws it, so it stands still while the HUD is
/// hidden (and then fades in from a stale value) and adapts faster the higher the frame rate. It now eases once per
/// game tick, as since 1.13, and drawing it only reads the value.
@Mixin(GuiIngame.class)
public abstract class GuiIngameVignetteMixin {

	@Shadow
	public float prevVignetteBrightness;

	@Shadow
	@Final
	protected Minecraft mc;

	@Redirect(method = "renderVignette", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/GuiIngame;prevVignetteBrightness:F", opcode = Opcodes.PUTFIELD))
	private void sampo$noUpdateWhileDrawing(final GuiIngame gui, final float value) {
	}

	@Inject(method = "updateTick", at = @At("TAIL"))
	private void sampo$updateVignette(final CallbackInfo callbackInfo) {
		if (mc.player == null || mc.world == null)
			return;

		final float darkness = MathHelper.clamp(1.0F - mc.player.getBrightness(), 0.0F, 1.0F);
		prevVignetteBrightness += (darkness - prevVignetteBrightness) * 0.01F;
	}
}
