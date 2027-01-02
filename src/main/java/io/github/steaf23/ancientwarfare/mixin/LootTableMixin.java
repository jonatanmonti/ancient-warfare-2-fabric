package io.github.steaf23.ancientwarfare.mixin;

import io.github.steaf23.ancientwarfare.structure.loot.RolledLoot;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootTable.class)
public class LootTableMixin implements RolledLoot.Merging {
	@Unique
	private boolean ancientwarfare$merges;

	@Override
	public void ancientwarfare$merge() {
		ancientwarfare$merges = true;
	}

	@Inject(method = "shuffleAndSplitItems", at = @At("HEAD"))
	private void ancientwarfare$mergeFirst(ObjectArrayList<ItemStack> items, int slots, RandomSource random, CallbackInfo info) {
		if (ancientwarfare$merges) {
			RolledLoot.merge(items);
		}
	}
}
