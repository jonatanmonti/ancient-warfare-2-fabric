package io.github.steaf23.ancientwarfare.mixin;

import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.town.Town;
import io.github.steaf23.ancientwarfare.structure.town.TownLibrary;
import io.github.steaf23.ancientwarfare.structure.town.TownTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Towns and many structures are safe from the monsters that appear in the dark. */
@Mixin(SpawnPlacements.class)
public class SpawnPlacementsMixin {

	@Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
	private static void ancientwarfare$protectTowns(EntityType<?> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> info) {
		if (reason == EntitySpawnReason.NATURAL && type.getCategory() == MobCategory.MONSTER && level instanceof ServerLevel serverLevel) {
			StructureMap.Placed structure = StructureMap.get(serverLevel).structureAt(pos);
			StructureHeader header = structure == null || structure.built() || structure.conquered() ? null : StructureLibrary.header(structure.id());
			if (header != null && header.rules().land().peaceful()) {
				info.setReturnValue(false);
				return;
			}
			Town town = StructureMap.get(serverLevel).townAt(pos.getX(), pos.getZ());
			TownTemplate template = town == null ? null : TownLibrary.get(town.id());
			if (template != null && template.selection().peaceful() && town.bounds().isInside(pos)) {
				info.setReturnValue(false);
			}
		}
	}
}
