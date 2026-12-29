package io.github.steaf23.ancientwarfare.mixin;

import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The forest around a town does not grow into its streets. Saplings still do, that is not world generation. */
@Mixin(TreeFeature.class)
public class TreeFeatureMixin {

	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void ancientwarfare$clearTowns(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos, CallbackInfoReturnable<Boolean> info) {
		if (!(level instanceof ServerLevel) && StructureMap.generatedTownAt(generator, pos.getX(), pos.getZ()) != null) {
			info.setReturnValue(false);
		}
	}
}
