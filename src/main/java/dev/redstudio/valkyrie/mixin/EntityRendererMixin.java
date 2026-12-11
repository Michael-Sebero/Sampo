package dev.redstudio.valkyrie.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.redstudio.valkyrie.handlers.ZoomHandler;
import net.minecraft.client.renderer.*;
import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;

/// Sampo: Valkyrie's fog and cloud overrides were removed; Embeddium Legacy renders clouds and fog.
@Mixin(EntityRenderer.class)
public final class EntityRendererMixin {

	@Redirect(method = "getFOVModifier", at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;fovSetting:F", ordinal = 0))
	private float getFov(final GameSettings settings) {
		return ZoomHandler.changeFovBasedOnZoom(settings.fovSetting);
	}

	@ModifyExpressionValue(method = "renderWorldPass", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;posY:D", ordinal = 1))
	private double forceUnderCheck(final double value) {
		return 0;
	}

	@ModifyExpressionValue(method = "renderWorldPass", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;posY:D", ordinal = 2))
	private double forceAboveCheck(final double value) {
		return 0;
	}
}
