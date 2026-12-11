package com.michaelsebero.sampo.mixin;

import com.michaelsebero.sampo.client.light.ColoredLightManager;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.SPacketChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Tells colored light when a chunk's blocks have arrived. On the client, Forge's chunk load event fires while the
/// chunk is still empty; only after this method has run does it hold the blocks the server sent.
@Mixin(NetHandlerPlayClient.class)
public abstract class NetHandlerPlayClientMixin {

	@Inject(method = "handleChunkData", at = @At("TAIL"))
	private void sampo$onChunkData(final SPacketChunkData packet, final CallbackInfo callbackInfo) {
		ColoredLightManager.onChunkData(packet.getChunkX(), packet.getChunkZ());
	}
}
