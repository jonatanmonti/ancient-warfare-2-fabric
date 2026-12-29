package io.github.steaf23.ancientwarfare.mixin;

import io.github.steaf23.ancientwarfare.structure.protection.StructureProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Digging through the walls of a structure that wasn't conquered takes very long. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {

	@Inject(method = "getDestroyProgress", at = @At("RETURN"), cancellable = true)
	private void ancientwarfare$protectStructures(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> info) {
		float speed = StructureProtection.digSpeed(player, level, pos, (BlockState) (Object) this);
		if (speed != 1 && info.getReturnValueF() > 0) {
			info.setReturnValue(info.getReturnValueF() * speed);
		}
	}
}
