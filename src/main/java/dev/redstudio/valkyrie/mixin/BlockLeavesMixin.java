package dev.redstudio.valkyrie.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.redstudio.valkyrie.config.ValkyrieConfig;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// TODO: So Mojang added  new video settings in newer versions, which is See-Through Leaves, instead of the leaves having black spots it has colored but still darker pixels, this would be amazing
@Mixin(BlockLeaves.class)
public final class BlockLeavesMixin {

	@Shadow protected boolean leavesFancy;

	@Inject(method = "setGraphicsLevel", at = @At(value = "RETURN"))
	private void setValkyrieGraphicsLevel(final CallbackInfo callbackInfo) {
		leavesFancy = ValkyrieConfig.graphics.leaves.fancyLeaves;
	}

	@ModifyExpressionValue(method = "shouldSideBeRendered", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;shouldSideBeRendered(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumFacing;)Z"))
	private boolean doCulling(final boolean isSideVisible, final IBlockState iBlockState, final IBlockAccess iBlockAccess, final BlockPos blockPos, final EnumFacing enumFacing) {
		if (!ValkyrieConfig.graphics.leaves.leavesCulling || !ValkyrieConfig.graphics.leaves.fancyLeaves)
			return isSideVisible;

		final byte depth = ValkyrieConfig.graphics.leaves.leavesCullingDepth;

		// Sampo: Embeddium Legacy meshes chunks on worker threads, so this must not share a static mutable position or
		// read the client world directly. The block access passed in is the snapshot the mesher is working from.
		final BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos(blockPos);

		for (byte i = 1; i <= depth; i++) {
			mutableBlockPos.move(enumFacing);

			if (!(iBlockAccess.getBlockState(mutableBlockPos).getBlock() instanceof BlockLeaves))
				return isSideVisible;
		}

		return false;
	}
}
